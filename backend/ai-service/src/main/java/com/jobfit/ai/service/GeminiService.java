package com.jobfit.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.*;

/**
 * Gemini Free Tier AI Service
 * - Uses gemini-1.5-flash (free, generous limits)
 * - Resume parsing: extracts skills, experience, education
 * - Job matching: multi-dimensional scoring (>=75% threshold)
 * - Improvement suggestions: skill gaps, before/after scores
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.model:gemini-1.5-flash}")
    private String model;

    @Value("${gemini.api-url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String apiUrl;

    // ─── Resume Parsing ───────────────────────────────────────────────────────

    public Map<String, Object> parseResume(String resumeText) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key not configured - using keyword extraction fallback");
            return keywordExtractionFallback(resumeText);
        }
        String prompt = """
            You are an expert resume parser. Parse the following resume and return a JSON object with exactly this structure:
            {
              "skills": ["skill1", "skill2"],
              "experience": [{"role": "...", "company": "...", "years": 0}],
              "education": [{"degree": "...", "field": "...", "institution": "..."}],
              "certifications": ["cert1"],
              "summary": "brief summary",
              "total_years_exp": 0,
              "education_level": "bachelor|master|phd|associate|high_school|other"
            }
            Return ONLY valid JSON, no markdown, no explanation.
            
            Resume:
            """ + truncate(resumeText, 8000);
        try {
            String response = callGemini(prompt);
            String cleaned = extractJsonFromResponse(response);
            JsonNode parsed = objectMapper.readTree(cleaned);
            return objectMapper.convertValue(parsed, Map.class);
        } catch (Exception e) {
            log.error("Gemini resume parsing failed: {}", e.getMessage());
            return keywordExtractionFallback(resumeText);
        }
    }

    // ─── Job-Resume Matching & Scoring ────────────────────────────────────────

    public Map<String, Object> calculateMatchScore(String resumeText, String jobTitle,
                                                    String jobDescription, List<String> requiredSkills) {
        if (apiKey == null || apiKey.isBlank()) {
            return keywordMatchingFallback(resumeText, requiredSkills);
        }
        String prompt = """
            You are an expert job-resume matcher. Score the resume against this job strictly as JSON:
            {
              "total_score": 0.0,
              "skills_score": 0.0,
              "semantic_score": 0.0,
              "experience_score": 0.0,
              "title_score": 0.0,
              "education_score": 0.0,
              "skill_gaps": ["missing skill 1", "missing skill 2"],
              "matched_skills": ["matched skill 1"]
            }
            All scores are 0-100. Return ONLY JSON.
            
            Scoring weights: Skills=35%%, Semantic=25%%, Experience=20%%, Title=10%%, Education=10%%
            total_score = (skills_score*0.35 + semantic_score*0.25 + experience_score*0.20 + title_score*0.10 + education_score*0.10)
            
            Job Title: %s
            Required Skills: %s
            Job Description: %s
            
            Resume:
            %s
            """.formatted(jobTitle, String.join(", ", requiredSkills),
                truncate(jobDescription, 2000), truncate(resumeText, 4000));
        try {
            String response = callGemini(prompt);
            String cleaned = extractJsonFromResponse(response);
            JsonNode parsed = objectMapper.readTree(cleaned);
            return objectMapper.convertValue(parsed, Map.class);
        } catch (Exception e) {
            log.error("Gemini scoring failed: {}", e.getMessage());
            return keywordMatchingFallback(resumeText, requiredSkills);
        }
    }

    // ─── AI Improvement Suggestions ───────────────────────────────────────────

    public Map<String, Object> generateImprovementSuggestions(String resumeText,
                                                                 String jobTitle, String jobDescription) {
        if (apiKey == null || apiKey.isBlank()) {
            return Map.of("error", "AI key not configured",
                    "skill_gaps", List.of(),
                    "sections_to_improve", List.of("Add more quantifiable achievements"),
                    "suggested_keywords", List.of(),
                    "current_score", 60.0,
                    "projected_score", 75.0);
        }
        String prompt = """
            You are an expert resume coach. Analyze this resume for the given job and return JSON:
            {
              "skill_gaps": ["missing skill 1"],
              "sections_to_improve": ["Section X: Add quantifiable achievements like..."],
              "suggested_keywords": ["keyword1", "keyword2"],
              "current_score": 65.0,
              "projected_score": 82.0,
              "overall_feedback": "brief overall feedback"
            }
            Return ONLY JSON, no markdown.
            
            Target Job: %s
            Job Description: %s
            
            Resume:
            %s
            """.formatted(jobTitle, truncate(jobDescription, 2000), truncate(resumeText, 4000));
        try {
            String response = callGemini(prompt);
            String cleaned = extractJsonFromResponse(response);
            JsonNode parsed = objectMapper.readTree(cleaned);
            return objectMapper.convertValue(parsed, Map.class);
        } catch (Exception e) {
            log.error("Gemini improvement suggestions failed: {}", e.getMessage());
            return Map.of("error", "AI analysis temporarily unavailable");
        }
    }

    // ─── HTTP call to Gemini REST API ─────────────────────────────────────────

    private String callGemini(String prompt) {
        String url = apiUrl + "/" + model + ":generateContent?key=" + apiKey;
        Map<String, Object> body = Map.of("contents", List.of(
                Map.of("parts", List.of(Map.of("text", prompt)))
        ));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new RuntimeException("Gemini API call failed: " + response.getStatusCode());
        }
        try {
            JsonNode root = objectMapper.readTree(response.getBody());
            return root.at("/candidates/0/content/parts/0/text").asText();
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Gemini response: " + e.getMessage());
        }
    }

    private String extractJsonFromResponse(String text) {
        // Strip markdown code blocks if present
        text = text.trim();
        if (text.startsWith("```json")) text = text.substring(7);
        else if (text.startsWith("```")) text = text.substring(3);
        if (text.endsWith("```")) text = text.substring(0, text.length() - 3);
        return text.trim();
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() > maxLen ? text.substring(0, maxLen) : text;
    }

    // ─── Fallbacks (no API key needed) ───────────────────────────────────────

    private Map<String, Object> keywordExtractionFallback(String resumeText) {
        String lower = resumeText.toLowerCase();
        List<String> techSkills = new ArrayList<>();
        for (String keyword : List.of("java","python","javascript","typescript","react","node","spring","sql",
                "docker","kubernetes","git","aws","azure","gcp","html","css","mongodb","redis",
                "kafka","microservices","rest","api","machine learning","tensorflow","pytorch")) {
            if (lower.contains(keyword)) techSkills.add(keyword);
        }
        return Map.of("skills", techSkills, "experience", List.of(),
                "education", List.of(), "total_years_exp", 0,
                "education_level", "other", "summary", "", "certifications", List.of());
    }

    private Map<String, Object> keywordMatchingFallback(String resumeText, List<String> requiredSkills) {
        String lower = resumeText.toLowerCase();
        long matched = requiredSkills.stream()
                .filter(s -> lower.contains(s.toLowerCase())).count();
        double skillsScore = requiredSkills.isEmpty() ? 50 :
                (double) matched / requiredSkills.size() * 100;
        double totalScore = skillsScore * 0.35 + 50 * 0.65;
        List<String> gaps = requiredSkills.stream()
                .filter(s -> !lower.contains(s.toLowerCase())).toList();
        return Map.of("total_score", Math.round(totalScore * 10.0) / 10.0,
                "skills_score", Math.round(skillsScore * 10.0) / 10.0,
                "semantic_score", 50.0, "experience_score", 50.0,
                "title_score", 50.0, "education_score", 50.0,
                "skill_gaps", gaps, "matched_skills",
                requiredSkills.stream().filter(s -> lower.contains(s.toLowerCase())).toList());
    }
}
