package com.novahire.jobportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ResumeRequest(
    @NotBlank(message = "File name is required")
    @Size(max = 260, message = "File name must be at most 260 characters")
    String fileName,

    String contentType,
    Long fileSizeBytes,

    @NotBlank(message = "Extracted resume text is required")
    @Size(max = 8000, message = "Extracted text must be at most 8000 characters")
    String extractedText,

    List<String> parsedSkills,
    Integer aiScore
) {}
