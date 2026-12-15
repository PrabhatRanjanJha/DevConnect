package com.devconnect.DevConnect.dto.developer;

import java.time.LocalDateTime;
import java.util.List;

public record DeveloperResponse(
        Long id,
        String name,
        String email,
        String phoneNumber,
        String bio,
        String city,
        Double yearsOfExperience,
        String githubUrl,
        String linkedInUrl,
        List<String> skills,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}