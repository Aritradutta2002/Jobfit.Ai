package com.jobfit.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Kafka consumer that drives the full AI resume-processing pipeline:
 * resume.uploaded → AI parsing → resume.parsed (triggers job matching)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeProcessingConsumer {

    private final GeminiService geminiService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final MatchingService matchingService;

    @SuppressWarnings("unchecked")
    @KafkaListener(topics = "resume.uploaded", groupId = "ai-service-group")
    @Transactional
    public void processUploadedResume(ConsumerRecord<String, Object> record) {
        log.info("AI processing resume upload event for key: {}", record.key());
        try {
            Map<String, Object> event = (Map<String, Object>) record.value();
            String resumeId = (String) event.get("resumeId");
            String userId   = (String) event.get("userId");
            String text     = (String) event.get("extractedText");

            if (text == null || text.isBlank()) {
                log.warn("Empty text for resumeId {}, skipping AI parse", resumeId);
                return;
            }

            // 1. Parse resume via Gemini
            Map<String, Object> parsed = geminiService.parseResume(text);
            log.info("Resume {} parsed. Skills: {}", resumeId, parsed.get("skills"));

            // 2. Publish resume.parsed event (triggers job matching)
            kafkaTemplate.send("resume.parsed", userId, Map.of(
                    "resumeId", resumeId,
                    "userId", userId,
                    "parsedData", objectMapper.writeValueAsString(parsed),
                    "resumeText", text,
                    "timestamp", Instant.now().toString()
            ));
        } catch (Exception e) {
            log.error("Failed to process resume upload event: {}", e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    @KafkaListener(topics = "resume.parsed", groupId = "ai-matching-group")
    public void triggerJobMatching(ConsumerRecord<String, Object> record) {
        log.info("Triggering job matching for key: {}", record.key());
        try {
            Map<String, Object> event = (Map<String, Object>) record.value();
            String resumeId  = (String) event.get("resumeId");
            String userId    = (String) event.get("userId");
            String resumeText = (String) event.get("resumeText");
            matchingService.computeMatchesForResume(resumeId, userId, resumeText);
        } catch (Exception e) {
            log.error("Job matching failed: {}", e.getMessage(), e);
        }
    }
}
