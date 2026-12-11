package com.novahire.jobportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecruiterProfileRequest(
    @NotBlank(message = "Company name is required")
    @Size(max = 160, message = "Company name must be at most 160 characters")
    String companyName,

    @Size(max = 250, message = "Website URL must be at most 250 characters")
    String companyWebsite,

    @Size(max = 120, message = "Designation must be at most 120 characters")
    String designation,

    @Size(max = 120, message = "Location must be at most 120 characters")
    String location,

    @Size(max = 1200, message = "About company must be at most 1200 characters")
    String aboutCompany
) {}
