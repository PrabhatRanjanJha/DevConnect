package com.devconnect.DevConnect.dto.project;

import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        Long projectId,
        String title,
        String description,
        String githubUrl,
        List<String> skills,
        DeveloperSummary owner,
        List<Long> memberIds,
        LocalDateTime createdAt
) {}