package com.jobfit.job.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobfit.job.entity.JobPosting;
import com.jobfit.job.repository.JobPostingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

    private final JobPostingRepository jobPostingRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${the-muse.api-url}")
    private String theMuseApiUrl;

    @Value("${the-muse.page-size:20}")
    private int pageSize;

    // ─── The Muse API Sync ────────────────────────────────────────────────────

    @Scheduled(fixedRateString = "${the-muse.sync-interval-ms:1800000}", initialDelay = 5000)
    @Transactional
    public void syncJobsFromTheMuse() {
        log.info("Starting The Muse job sync...");
        int totalSynced = 0;
        try {
            // Fetch multiple pages of jobs from The Muse API (free, no key required)
            for (int page = 0; page <= 10; page++) {
                String url = theMuseApiUrl + "?page=" + page + "&descending=true";
                String response = restTemplate.getForObject(url, String.class);
                if (response == null) break;

                JsonNode root = objectMapper.readTree(response);
                JsonNode results = root.get("results");
                if (results == null || !results.isArray() || results.isEmpty()) break;

                int saved = processJobPage(results);
                totalSynced += saved;
                log.info("Synced page {} - {} new jobs", page, saved);

                // Don't hammer the API
                Thread.sleep(1000);
            }
            log.info("The Muse sync complete. Total new jobs: {}", totalSynced);
            kafkaTemplate.send("jobs.updated", "sync-complete",
                    Map.of("totalSynced", totalSynced, "timestamp", Instant.now().toString()));
        } catch (Exception e) {
            log.error("The Muse sync failed: {}", e.getMessage(), e);
        }
    }

    private int processJobPage(JsonNode results) {
        int saved = 0;
        for (JsonNode item : results) {
            try {
                JobPosting job = mapMuseJobToEntity(item);
                if (job == null) continue;
                // Deduplication: only save if hash is new
                if (jobPostingRepository.findByDedupHash(job.getDedupHash()).isEmpty()) {
                    jobPostingRepository.save(job);
                    saved++;
                }
            } catch (Exception e) {
                log.warn("Failed to process job item: {}", e.getMessage());
            }
        }
        return saved;
    }

    private JobPosting mapMuseJobToEntity(JsonNode item) {
        String id = item.path("id").asText("");
        String title = item.path("name").asText("").trim();
        String company = item.path("company").path("name").asText("").trim();
        if (title.isEmpty() || company.isEmpty()) return null;

        // Parse location
        StringBuilder locationBuilder = new StringBuilder();
        JsonNode locations = item.path("locations");
        if (locations.isArray() && !locations.isEmpty()) {
            locationBuilder.append(locations.get(0).path("name").asText("Remote"));
        } else {
            locationBuilder.append("Remote");
        }

        // Parse job type from levels
        String level = "";
        JsonNode levels = item.path("levels");
        if (levels.isArray() && !levels.isEmpty()) {
            level = levels.get(0).path("name").asText("").trim();
        }

        // Parse categories as skills
        List<String> skills = new ArrayList<>();
        JsonNode categories = item.path("categories");
        if (categories.isArray()) {
            for (JsonNode cat : categories) {
                String catName = cat.path("name").asText("").trim();
                if (!catName.isEmpty()) skills.add(catName);
            }
        }

        String applyUrl = item.path("refs").path("landing_page").asText("");
        if (applyUrl.isEmpty()) applyUrl = "https://www.themuse.com/jobs/" + id;

        String contents = cleanHtml(item.path("contents").asText(""));
        String dedupHash = generateHash(company + "|" + title + "|" + locationBuilder);

        return JobPosting.builder()
                .externalId(id)
                .sourcePlatform("themuse")
                .title(title)
                .company(company)
                .location(locationBuilder.toString())
                .jobType(level.isEmpty() ? "full-time" : level.toLowerCase().replace(" ", "-"))
                .description(contents)
                .requiredSkills(skills)
                .applyUrl(applyUrl)
                .postedDate(Instant.now())
                .isActive(true)
                .dedupHash(dedupHash)
                .build();
    }

    // ─── Search & Get ─────────────────────────────────────────────────────────

    public Page<JobPosting> searchJobs(String keyword, String location,
                                        String jobType, int page, int size) {
        return jobPostingRepository.searchJobs(
                keyword, location, jobType, PageRequest.of(page, size));
    }

    public Page<JobPosting> getAllJobs(int page, int size) {
        return jobPostingRepository.findByIsActiveTrueOrderByPostedDateDesc(
                PageRequest.of(page, size));
    }

    public Optional<JobPosting> getJobById(UUID id) {
        return jobPostingRepository.findById(id).filter(JobPosting::getIsActive);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private static String generateHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString().substring(0, 64);
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "").substring(0, 64);
        }
    }

    private static String cleanHtml(String html) {
        return html.replaceAll("<[^>]*>", " ")
                   .replaceAll("&amp;", "&")
                   .replaceAll("&lt;", "<")
                   .replaceAll("&gt;", ">")
                   .replaceAll("&nbsp;", " ")
                   .replaceAll("\\s{2,}", " ")
                   .trim();
    }
}
