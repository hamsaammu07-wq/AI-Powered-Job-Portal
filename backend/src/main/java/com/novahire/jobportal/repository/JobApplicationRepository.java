package com.novahire.jobportal.repository;

import com.novahire.jobportal.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByJobIdAndApplicantId(Long jobId, Long applicantId);
    List<JobApplication> findByApplicantIdOrderByAppliedAtDesc(Long applicantId);
    List<JobApplication> findByJobRecruiterIdOrderByAppliedAtDesc(Long recruiterId);
    void deleteByJobId(Long jobId);
}
