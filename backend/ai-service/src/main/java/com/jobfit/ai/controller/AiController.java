package com.jobfit.ai.controller;

import com.jobfit.ai.service.GeminiService;
import com.jobfit.ai.service.MatchingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final GeminiService geminiService;
    private final MatchingService matchingService;

    /** Get improvement suggestions for a specific resume + job */
    @GetMapping("/improvement/{resumeId}/{jobId}")
    public ResponseEntity<?> getImprovementSuggestions(
            @PathVariable UUID resumeId,
            @PathVariable UUID jobId,
            @RequestHeader("X-User-Id") String userId) {
        try {
            Map<String, Object> result = matchingService.getImprovementSuggestions(
                    resumeId, jobId, UUID.fromString(userId));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /** Re-score an edited resume text against a job */
    @PostMapping("/rescore")
    public ResponseEntity<?> rescoreResume(@RequestBody Map<String, String> body,
                                            @RequestHeader("X-User-Id") String userId) {
        String resumeText = body.get("resumeText");
        String jobId      = body.get("jobId");
        if (resumeText == null || jobId == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "resumeText and jobId are required"));
        }
        try {
            Map<String, Object> score = matchingService.rescoreResume(
                    resumeText, UUID.fromString(jobId));
            return ResponseEntity.ok(score);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /** Get all job matches (>=75%) for the authenticated user's active resume */
    @GetMapping("/matches")
    public ResponseEntity<?> getMatches(@RequestHeader("X-User-Id") String userId,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        try {
            var matches = matchingService.getMatchesForUser(UUID.fromString(userId), page, size);
            return ResponseEntity.ok(matches);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
