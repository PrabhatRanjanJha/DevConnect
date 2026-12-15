package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReplaceProjectRequest(
        @NotBlank(message = "Title is required") @Size(min = 2, max = 255) String title,
        @NotBlank(message = "Description is required") @Size(max = 255) String description,
        @NotNull(message = "Owner id is required") @Positive Long ownerId,
        @Size(max = 255) String githubUrl,
        List<@NotBlank String> skills,
        List<@NotNull Long> memberIds
) {}