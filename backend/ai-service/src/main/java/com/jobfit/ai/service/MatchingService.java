package com.jobfit.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

/**
 * Computes resume-to-job match scores and stores them in the DB.
 * Handles improvement suggestion retrieval and re-scoring for editor.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MatchingService {

    private final GeminiService geminiService;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    private static final double SCORE_THRESHOLD = 75.0;

    /** Compute matches for a resume against all active jobs */
    public void computeMatchesForResume(String resumeId, String userId, String resumeText) {
        log.info("Computing job matches for resume {}", resumeId);
        try {
            // Get all active jobs (paginated)
            List<Map<String, Object>> jobs = jdbcTemplate.queryForList(
                    "SELECT id, title, company, description, required_skills " +
                    "FROM job_postings WHERE is_active = true ORDER BY posted_date DESC LIMIT 100");

            int matched = 0;
            for (Map<String, Object> job : jobs) {
                try {
                    String jobId = job.get("id").toString();
                    String title = (String) job.get("title");
                    String desc  = (String) job.get("description");
                    List<String> skills = getSkillsFromArray(job.get("required_skills"));

                    Map<String, Object> score = geminiService.calculateMatchScore(
                            resumeText, title, desc, skills);

                    double total = toDouble(score.get("total_score"));
                    if (total >= SCORE_THRESHOLD) {
                        upsertMatch(resumeId, jobId, score);
                        matched++;
                    }
                } catch (Exception e) {
                    log.warn("Failed to score job {}: {}", job.get("id"), e.getMessage());
                }
            }
            log.info("Resume {} matched {} jobs (>={}%)", resumeId, matched, SCORE_THRESHOLD);

            // Update resume processing status
            jdbcTemplate.update(
                    "UPDATE resumes SET processing_status = 'matched', updated_at = NOW() WHERE id = ?::uuid",
                    resumeId);
        } catch (Exception e) {
            log.error("Computing matches failed for resume {}: {}", resumeId, e.getMessage(), e);
        }
    }

    /** Get all matches >= 75% for a user's active resume */
    public Map<String, Object> getMatchesForUser(UUID userId, int page, int size) {
        String sql = """
            SELECT jp.id, jp.title, jp.company, jp.location, jp.job_type, jp.apply_url,
                   jp.posted_date, jp.required_skills, rjm.total_score, rjm.skills_score,
                   rjm.semantic_score, rjm.experience_score, rjm.skill_gaps
            FROM resume_job_matches rjm
            JOIN job_postings jp ON jp.id = rjm.job_id
            JOIN resumes r ON r.id = rjm.resume_id
            WHERE r.user_id = ?::uuid AND r.is_active = true AND rjm.total_score >= ?
            ORDER BY rjm.total_score DESC, jp.posted_date DESC
            LIMIT ? OFFSET ?
            """;
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
                sql, userId.toString(), SCORE_THRESHOLD, size, page * size);

        String countSql = """
            SELECT COUNT(*) FROM resume_job_matches rjm
            JOIN resumes r ON r.id = rjm.resume_id
            WHERE r.user_id = ?::uuid AND r.is_active = true AND rjm.total_score >= ?
            """;
        Long total = jdbcTemplate.queryForObject(countSql, Long.class, userId.toString(), SCORE_THRESHOLD);

        return Map.of("content", results, "totalElements", total != null ? total : 0,
                      "page", page, "size", size);
    }

    /** Get improvement suggestions for a resume + job combo */
    public Map<String, Object> getImprovementSuggestions(UUID resumeId, UUID jobId, UUID userId) {
        // Get resume text
        String resumeText = jdbcTemplate.queryForObject(
                "SELECT original_text FROM resumes WHERE id = ?::uuid AND user_id = ?::uuid",
                String.class, resumeId.toString(), userId.toString());

        // Get job info
        Map<String, Object> job = jdbcTemplate.queryForMap(
                "SELECT title, description FROM job_postings WHERE id = ?::uuid",
                jobId.toString());

        return geminiService.generateImprovementSuggestions(
                resumeText != null ? resumeText : "",
                (String) job.get("title"),
                (String) job.get("description"));
    }

    /** Re-score edited resume text vs a job */
    public Map<String, Object> rescoreResume(String editedText, UUID jobId) {
        Map<String, Object> job = jdbcTemplate.queryForMap(
                "SELECT title, description, required_skills FROM job_postings WHERE id = ?::uuid",
                jobId.toString());
        List<String> skills = getSkillsFromArray(job.get("required_skills"));
        return geminiService.calculateMatchScore(
                editedText, (String) job.get("title"), (String) job.get("description"), skills);
    }

    // ─── Internal helpers ────────────────────────────────────────────────────

    private void upsertMatch(String resumeId, String jobId, Map<String, Object> score) {
        jdbcTemplate.update("""
            INSERT INTO resume_job_matches
              (resume_id, job_id, total_score, skills_score, semantic_score,
               experience_score, title_score, education_score, skill_gaps, matched_at)
            VALUES (?::uuid, ?::uuid, ?, ?, ?, ?, ?, ?, ARRAY[]::TEXT[], NOW())
            ON CONFLICT (resume_id, job_id) DO UPDATE SET
              total_score = EXCLUDED.total_score,
              skills_score = EXCLUDED.skills_score,
              semantic_score = EXCLUDED.semantic_score,
              experience_score = EXCLUDED.experience_score,
              matched_at = NOW()
            """,
                resumeId, jobId,
                toDouble(score.get("total_score")),
                toDouble(score.get("skills_score")),
                toDouble(score.get("semantic_score")),
                toDouble(score.get("experience_score")),
                toDouble(score.get("title_score")),
                toDouble(score.get("education_score")));
    }

    @SuppressWarnings("unchecked")
    private List<String> getSkillsFromArray(Object skillsObj) {
        if (skillsObj instanceof List<?>) return (List<String>) skillsObj;
        if (skillsObj instanceof String s && !s.isBlank()) {
            s = s.replaceAll("[{}\"\\[\\]]", "");
            return Arrays.stream(s.split(",")).map(String::trim)
                    .filter(t -> !t.isBlank()).toList();
        }
        return List.of();
    }

    private double toDouble(Object val) {
        if (val instanceof Number n) return n.doubleValue();
        if (val instanceof String s) {
            try { return Double.parseDouble(s); } catch (NumberFormatException ignored) {}
        }
        return 0.0;
    }
}
