package com.jobfit.job.repository;

import com.jobfit.job.entity.JobPosting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobPostingRepository extends JpaRepository<JobPosting, UUID> {
    Optional<JobPosting> findByDedupHash(String dedupHash);
    
    Page<JobPosting> findByIsActiveTrueOrderByPostedDateDesc(Pageable pageable);

    @Query("SELECT jp FROM JobPosting jp WHERE jp.isActive = true " +
           "AND (:location IS NULL OR LOWER(jp.location) LIKE LOWER(CONCAT('%', :location, '%'))) " +
           "AND (:jobType IS NULL OR jp.jobType = :jobType) " +
           "AND (:keyword IS NULL OR LOWER(jp.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(jp.company) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY jp.postedDate DESC")
    Page<JobPosting> searchJobs(String keyword, String location, String jobType, Pageable pageable);

    @Query("SELECT jp FROM JobPosting jp WHERE jp.isActive = true AND jp.id IN :ids ORDER BY jp.postedDate DESC")
    List<JobPosting> findByIds(List<UUID> ids);
}
