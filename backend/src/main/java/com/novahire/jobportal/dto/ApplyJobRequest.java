package com.novahire.jobportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplyJobRequest(
    @NotNull(message = "Job ID is required")
    Long jobId,

    Long resumeId,

    @NotBlank(message = "Resume file name is required")
    String resumeFileName,

    @NotBlank(message = "Cover letter is required")
    @Size(min = 20, max = 2500, message = "Cover letter must be between 20 and 2500 characters")
    String coverLetter,

    String expectedSalary
) {}
