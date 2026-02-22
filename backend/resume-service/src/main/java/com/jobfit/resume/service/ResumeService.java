package com.jobfit.resume.service;

import com.jobfit.resume.entity.Resume;
import com.jobfit.resume.repository.ResumeRepository;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final MinioClient minioClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${minio.bucket-name}")
    private String bucketName;

    // Accepted MIME types for resume files
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.oasis.opendocument.text",
            "text/plain",
            "application/rtf",
            "text/rtf"
    );

    @Transactional
    public Resume uploadResume(UUID userId, MultipartFile file) throws Exception {
        // 1. Validate file type
        String contentType = detectMimeType(file);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException(
                "Unsupported file type: " + contentType +
                ". Please upload PDF, DOCX, DOC, ODT, TXT, or RTF.");
        }

        // 2. Validate file size (10MB max)
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("File too large. Max 10MB allowed.");
        }

        // 3. Send WebSocket progress: Uploading
        sendProgress(userId, "UPLOADING", "Uploading your resume...", 10);

        // 4. Upload to MinIO
        String objectKey = "resumes/" + userId + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();
        ensureBucketExists();
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectKey)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(contentType)
                .build());

        // 5. Progress: Extracting text
        sendProgress(userId, "EXTRACTING", "Extracting resume text...", 30);

        // 6. Extract text with Apache Tika (supports ALL formats)
        String extractedText = extractTextWithTika(file);

        // 7. Deactivate previous active resume
        resumeRepository.deactivateAllForUser(userId);

        // 8. Get next version number
        List<Resume> previous = resumeRepository.findByUserIdOrderByVersionDesc(userId);
        int nextVersion = previous.isEmpty() ? 1 : previous.get(0).getVersion() + 1;

        // 9. Save resume record
        Resume resume = Resume.builder()
                .userId(userId)
                .version(nextVersion)
                .isActive(true)
                .fileName(file.getOriginalFilename())
                .fileUrl(objectKey)
                .originalText(extractedText)
                .processingStatus("extracting")
                .build();
        resume = resumeRepository.save(resume);

        // 10. Progress: AI Parsing
        sendProgress(userId, "PARSING", "AI is parsing your resume...", 60);

        // 11. Publish event to Kafka for async AI processing
        Map<String, Object> event = new HashMap<>();
        event.put("resumeId", resume.getId().toString());
        event.put("userId", userId.toString());
        event.put("extractedText", extractedText);
        event.put("timestamp", Instant.now().toString());
        kafkaTemplate.send("resume.uploaded", userId.toString(), event);

        log.info("Resume uploaded for user {} - resumeId: {}", userId, resume.getId());
        return resume;
    }

    public Optional<Resume> getActiveResume(UUID userId) {
        return resumeRepository.findByUserIdAndIsActiveTrue(userId);
    }

    public List<Resume> getResumeVersions(UUID userId) {
        return resumeRepository.findByUserIdOrderByVersionDesc(userId);
    }

    public Optional<Resume> getResumeById(UUID resumeId) {
        return resumeRepository.findById(resumeId);
    }

    @Transactional
    public Resume updateResumeContent(UUID resumeId, UUID userId, String updatedText) {
        Resume resume = resumeRepository.findById(resumeId)
                .filter(r -> r.getUserId().equals(userId))
                .orElseThrow(() -> new RuntimeException("Resume not found or unauthorized"));
        resume.setOriginalText(updatedText);
        resume.setUpdatedAt(Instant.now());
        resume.setProcessingStatus("editing");
        Resume saved = resumeRepository.save(resume);
        // Trigger re-scoring via Kafka
        kafkaTemplate.send("resume.edited", userId.toString(),
                Map.of("resumeId", resumeId.toString(), "userId", userId.toString(),
                        "updatedText", updatedText));
        return saved;
    }

    public String generatePresignedUrl(String objectKey) throws Exception {
        return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(bucketName)
                .object(objectKey)
                .method(Method.GET)
                .expiry(15, TimeUnit.MINUTES)
                .build());
    }

    // ─── Private Helpers ────────────────────────────────────────────────────────

    private String extractTextWithTika(MultipartFile file) throws Exception {
        AutoDetectParser parser = new AutoDetectParser();
        BodyContentHandler handler = new BodyContentHandler(10 * 1024 * 1024); // 10MB text buffer
        Metadata metadata = new Metadata();
        metadata.set(Metadata.CONTENT_TYPE, file.getContentType());
        ParseContext context = new ParseContext();
        try (InputStream stream = file.getInputStream()) {
            parser.parse(stream, handler, metadata, context);
        }
        return handler.toString().trim();
    }

    private String detectMimeType(MultipartFile file) throws Exception {
        Tika tika = new Tika();
        try (InputStream stream = file.getInputStream()) {
            return tika.detect(stream, file.getOriginalFilename());
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
    }

    private void sendProgress(UUID userId, String status, String message, int percent) {
        try {
            messagingTemplate.convertAndSend(
                    "/topic/resume-progress/" + userId,
                    Map.of("status", status, "message", message, "percent", percent));
        } catch (Exception e) {
            log.warn("WebSocket progress send failed: {}", e.getMessage());
        }
    }
}
