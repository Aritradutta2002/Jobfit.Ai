package com.jobfit.job.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "job_postings")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class JobPosting {

    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    private UUID id;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "source_platform")
    @Builder.Default
    private String sourcePlatform = "themuse";

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String company;

    private String location;

    @Column(name = "job_type")
    private String jobType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "required_skills", columnDefinition = "TEXT[]")
    private List<String> requiredSkills;

    @Column(name = "experience_min")
    @Builder.Default
    private Integer experienceMin = 0;

    @Column(name = "salary_min")
    private Integer salaryMin;

    @Column(name = "salary_max")
    private Integer salaryMax;

    @Builder.Default
    private String currency = "USD";

    @Column(name = "apply_url", length = 1000)
    private String applyUrl;

    @Column(name = "posted_date")
    private Instant postedDate;

    @Column(name = "expires_date")
    private Instant expiresDate;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "dedup_hash", unique = true, length = 64)
    private String dedupHash;

    @Column(name = "created_at")
    @Builder.Default
    private Instant createdAt = Instant.now();
}
