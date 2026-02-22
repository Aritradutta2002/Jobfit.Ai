package com.jobfit.resume.repository;

import com.jobfit.resume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResumeRepository extends JpaRepository<Resume, UUID> {
    Optional<Resume> findByUserIdAndIsActiveTrue(UUID userId);
    List<Resume> findByUserIdOrderByVersionDesc(UUID userId);

    @Modifying
    @Query("UPDATE Resume r SET r.isActive = false WHERE r.userId = :userId AND r.isActive = true")
    void deactivateAllForUser(UUID userId);
}
