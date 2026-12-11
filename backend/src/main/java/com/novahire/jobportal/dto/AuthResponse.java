package com.novahire.jobportal.dto;

import com.novahire.jobportal.entity.Role;

public record AuthResponse(
    String token,
    String tokenType,
    Long userId,
    String fullName,
    String email,
    Role role
) {}
