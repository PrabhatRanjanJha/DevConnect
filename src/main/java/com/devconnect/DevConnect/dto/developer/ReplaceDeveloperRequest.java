package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;

import java.util.List;

public record ReplaceDeveloperRequest(
        @NotBlank(message = "Name is required") @Size(min = 2, max = 100) String name,
        @NotBlank(message = "Email is required") @Email @Size(max = 100) String email,
        @NotBlank(message = "Phone number is required") @Size(max = 20) String phoneNumber,
        @NotBlank(message = "Bio is required") @Size(max = 1000) String bio,
        @Size(max = 100) String city,
        @NotNull(message = "Years of experience is required") @PositiveOrZero Double yearsOfExperience,
        @Size(max = 255) String githubUrl,
        @Size(max = 255) String linkedInUrl,
        List<@NotBlank String> skills
) {}