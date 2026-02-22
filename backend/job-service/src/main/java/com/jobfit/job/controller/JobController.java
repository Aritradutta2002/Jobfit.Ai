package com.jobfit.job.controller;

import com.jobfit.job.entity.JobPosting;
import com.jobfit.job.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<?> listJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String jobType) {
        Page<JobPosting> jobs;
        boolean hasFilters = (keyword != null && !keyword.isBlank())
                || (location != null && !location.isBlank())
                || (jobType != null && !jobType.isBlank());
        if (hasFilters) {
            jobs = jobService.searchJobs(keyword, location, jobType, page, size);
        } else {
            jobs = jobService.getAllJobs(page, size);
        }
        return ResponseEntity.ok(Map.of(
                "content", jobs.getContent(),
                "totalElements", jobs.getTotalElements(),
                "totalPages", jobs.getTotalPages(),
                "currentPage", jobs.getNumber(),
                "size", jobs.getSize()
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getJob(@PathVariable UUID id) {
        return jobService.getJobById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/apply")
    public ResponseEntity<?> applyToJob(@PathVariable UUID id,
                                         @RequestHeader("X-User-Id") String userId) {
        return jobService.getJobById(id)
                .map(job -> ResponseEntity.ok(Map.of(
                        "success", true,
                        "redirectUrl", job.getApplyUrl(),
                        "jobId", id.toString()
                )))
                .orElse(ResponseEntity.notFound().build());
    }
}
