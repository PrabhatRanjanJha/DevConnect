package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PatchProjectRequest(
        @Size(min = 2, max = 255) String title,
        @Size(max = 255) String description,
        @Positive Long ownerId,
        @Size(max = 255) String githubUrl,
        List<@NotBlank String> skills,
        List<@NotNull Long> memberIds
) {}