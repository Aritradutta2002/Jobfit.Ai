package com.jobfit.resume.controller;

import com.jobfit.resume.entity.Resume;
import com.jobfit.resume.service.ResumeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                     @RequestHeader("X-User-Id") String userId) {
        try {
            Resume resume = resumeService.uploadResume(UUID.fromString(userId), file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "resumeId", resume.getId().toString(),
                    "status", resume.getProcessingStatus(),
                    "fileName", resume.getFileName()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Upload failed for user {}: {}", userId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    @GetMapping("/active")
    public ResponseEntity<?> getActiveResume(@RequestHeader("X-User-Id") String userId) {
        return resumeService.getActiveResume(UUID.fromString(userId))
                .map(r -> ResponseEntity.ok(toDto(r)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getResume(@PathVariable UUID id,
                                        @RequestHeader("X-User-Id") String userId) {
        return resumeService.getResumeById(id)
                .filter(r -> r.getUserId().equals(UUID.fromString(userId)))
                .map(r -> ResponseEntity.ok(toDto(r)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/versions")
    public ResponseEntity<List<Map<String, Object>>> getVersions(
            @RequestHeader("X-User-Id") String userId) {
        List<Map<String, Object>> versions = resumeService
                .getResumeVersions(UUID.fromString(userId))
                .stream().map(this::toDto).toList();
        return ResponseEntity.ok(versions);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateResume(@PathVariable UUID id,
                                           @RequestHeader("X-User-Id") String userId,
                                           @RequestBody Map<String, String> body) {
        try {
            Resume updated = resumeService.updateResumeContent(
                    id, UUID.fromString(userId), body.get("content"));
            return ResponseEntity.ok(toDto(updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<?> getDownloadUrl(@PathVariable UUID id,
                                             @RequestHeader("X-User-Id") String userId) {
        return resumeService.getResumeById(id)
                .filter(r -> r.getUserId().equals(UUID.fromString(userId)))
                .map(r -> {
                    try {
                        String url = resumeService.generatePresignedUrl(r.getFileUrl());
                        return ResponseEntity.ok(Map.of("downloadUrl", url));
                    } catch (Exception e) {
                        return ResponseEntity.internalServerError()
                                .body(Map.of("error", "Could not generate download URL"));
                    }
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private Map<String, Object> toDto(Resume r) {
        return Map.of(
                "id", r.getId().toString(),
                "userId", r.getUserId().toString(),
                "version", r.getVersion(),
                "isActive", r.getIsActive(),
                "fileName", r.getFileName() != null ? r.getFileName() : "",
                "processingStatus", r.getProcessingStatus(),
                "experienceYears", r.getExperienceYears() != null ? r.getExperienceYears() : 0,
                "educationLevel", r.getEducationLevel() != null ? r.getEducationLevel() : "",
                "createdAt", r.getCreatedAt().toString()
        );
    }
}
