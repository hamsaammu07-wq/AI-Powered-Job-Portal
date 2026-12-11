package com.novahire.jobportal.dto;

import com.novahire.jobportal.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationStatusRequest(
    @NotNull(message = "New application status is required")
    ApplicationStatus status
) {}
