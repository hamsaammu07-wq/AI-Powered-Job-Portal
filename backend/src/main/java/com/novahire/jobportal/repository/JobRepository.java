package com.novahire.jobportal.repository;

import com.novahire.jobportal.entity.Job;
import com.novahire.jobportal.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
        String title,
        String companyName,
        String location
    );

    List<Job> findByStatusAndApprovalStatusNotOrderByPostedAtDesc(
        JobStatus status,
        String excludedApprovalStatus
    );

    List<Job> findAllByOrderByPostedAtDesc();

    List<Job> findByRecruiterIdOrderByPostedAtDesc(Long recruiterId);

    @Query("""
        SELECT DISTINCT j FROM Job j
        LEFT JOIN j.skills s
        WHERE j.status = com.novahire.jobportal.entity.JobStatus.ACTIVE
          AND j.approvalStatus <> 'FLAGGED'
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(j.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(j.category) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(j.summary) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(s) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:location IS NULL OR :location = '' OR
               LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
          AND (:category IS NULL OR :category = '' OR
               LOWER(j.category) = LOWER(:category))
          AND (:company IS NULL OR :company = '' OR
               LOWER(j.companyName) LIKE LOWER(CONCAT('%', :company, '%')))
          AND (:experienceLevel IS NULL OR :experienceLevel = '' OR
               LOWER(j.experienceLevel) LIKE LOWER(CONCAT('%', :experienceLevel, '%')))
          AND (:workMode IS NULL OR :workMode = '' OR
               LOWER(j.workMode) = LOWER(:workMode))
          AND (:jobType IS NULL OR :jobType = '' OR
               LOWER(j.jobType) = LOWER(:jobType))
          AND (:minSalary IS NULL OR COALESCE(j.salaryMax, 0) >= :minSalary)
          AND (:maxSalary IS NULL OR COALESCE(j.salaryMin, 0) <= :maxSalary)
        ORDER BY j.postedAt DESC
        """)
    List<Job> searchActiveJobs(
        @Param("keyword") String keyword,
        @Param("location") String location,
        @Param("category") String category,
        @Param("company") String company,
        @Param("experienceLevel") String experienceLevel,
        @Param("workMode") String workMode,
        @Param("jobType") String jobType,
        @Param("minSalary") Integer minSalary,
        @Param("maxSalary") Integer maxSalary
    );
}
