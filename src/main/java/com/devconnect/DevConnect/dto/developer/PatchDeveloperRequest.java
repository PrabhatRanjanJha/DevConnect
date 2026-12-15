package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;

import java.util.List;

public record PatchDeveloperRequest(
        @Size(min = 2, max = 100) String name,
        @Email @Size(max = 100) String email,
        @Size(max = 20) String phoneNumber,
        @Size(max = 1000) String bio,
        @Size(max = 100) String city,
        @PositiveOrZero Double yearsOfExperience,
        @Size(max = 255) String githubUrl,
        @Size(max = 255) String linkedInUrl,
        List<@NotBlank String> skills
) {}