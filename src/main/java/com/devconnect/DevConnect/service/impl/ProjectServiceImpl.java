package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.DeveloperSummary;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {
        return toResponse(findOrThrow(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skill must not be blank");
        }
        return projectRepository.findBySkill(skill.trim()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found with id " + developerId);
        }
        return projectRepository.findByDeveloperId(developerId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest r) {
        Developer owner = findDeveloper(r.ownerId());
        String title = clean("title", r.title());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId(title, owner.getId())) {
            throw conflict("This owner already has a project with this title");
        }

        Project p = new Project();
        p.setProjectTitle(title);
        p.setProjectDescription(clean("description", r.description()));
        p.setGitHubUrl(r.githubUrl());
        p.setProjectOwner(owner);
        replaceSkills(p, r.skills());
        syncMembers(p, owner.getId(), r.memberIds());

        return toResponse(projectRepository.saveAndFlush(p));
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, ReplaceProjectRequest r) {
        Project p = findOrThrow(projectId);
        Developer owner = findDeveloper(r.ownerId());
        String title = clean("title", r.title());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                title, owner.getId(), projectId)) {
            throw conflict("This owner already has another project with this title");
        }

        p.setProjectTitle(title);
        p.setProjectDescription(clean("description", r.description()));
        p.setGitHubUrl(r.githubUrl());
        p.setProjectOwner(owner);
        replaceSkills(p, r.skills());
        syncMembers(p, owner.getId(), r.memberIds());

        return toResponse(projectRepository.saveAndFlush(p));
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest r) {
        Project p = findOrThrow(projectId);

        Developer owner = p.getProjectOwner();
        if (r.ownerId() != null) {
            owner = findDeveloper(r.ownerId());
        }
        String title = (r.title() != null) ? clean("title", r.title()) : p.getProjectTitle();

        boolean titleOrOwnerChanged = !title.equalsIgnoreCase(p.getProjectTitle())
                || !owner.getId().equals(p.getProjectOwner().getId());
        if (titleOrOwnerChanged && projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                title, owner.getId(), projectId)) {
            throw conflict("This owner already has another project with this title");
        }

        p.setProjectTitle(title);
        p.setProjectOwner(owner);
        if (r.description() != null) {
            p.setProjectDescription(clean("description", r.description()));
        }
        if (r.githubUrl() != null) {
            p.setGitHubUrl(r.githubUrl());
        }
        if (r.skills() != null) {
            replaceSkills(p, r.skills());
        }
        if (r.memberIds() != null || r.ownerId() != null) {
            // keep current members when only the owner changes
            List<Long> ids = (r.memberIds() != null)
                    ? r.memberIds()
                    : p.getMembers().stream().map(m -> m.getDeveloper().getId()).toList();
            syncMembers(p, owner.getId(), ids);
        }

        return toResponse(projectRepository.saveAndFlush(p));
    }

    // ───────────── helpers ─────────────

    private Project findOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Project not found with id " + projectId));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Developer not found with id " + developerId));
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private String clean(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must not be blank");
        }
        return value.trim();
    }

    private void replaceSkills(Project p, List<String> skills) {
        List<String> cleaned = new ArrayList<>();
        if (skills != null) {
            Set<String> seen = new HashSet<>();
            for (String raw : skills) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                String s = raw.trim();
                if (seen.add(s.toLowerCase())) {
                    cleaned.add(s);
                }
            }
        }
        p.getSkills().clear();
        p.getSkills().addAll(cleaned);
    }

    // Makes the project's members match memberIds. The owner is never added as a member.
    // Existing members keep their role; new members get the MEMBER role.
    private void syncMembers(Project p, Long ownerId, List<Long> memberIds) {
        Set<Long> wanted = new LinkedHashSet<>();
        if (memberIds != null) {
            for (Long id : memberIds) {
                if (id != null && !id.equals(ownerId)) {
                    wanted.add(id);
                }
            }
        }

        p.getMembers().removeIf(m -> !wanted.contains(m.getDeveloper().getId()));

        Set<Long> existing = p.getMembers().stream()
                .map(m -> m.getDeveloper().getId())
                .collect(Collectors.toSet());

        for (Long id : wanted) {
            if (!existing.contains(id)) {
                ProjectMember member = new ProjectMember();
                member.setDeveloper(findDeveloper(id));
                member.setProject(p);
                member.setRole(ProjectMemberRole.MEMBER);
                p.getMembers().add(member);
            }
        }
    }

    private ProjectResponse toResponse(Project p) {
        Developer owner = p.getProjectOwner();
        return new ProjectResponse(
                p.getProjectId(),
                p.getProjectTitle(),
                p.getProjectDescription(),
                p.getGitHubUrl(),
                new ArrayList<>(p.getSkills()),
                new DeveloperSummary(owner.getId(), owner.getName()),
                p.getMembers().stream().map(m -> m.getDeveloper().getId()).toList(),
                p.getProjectCreatedAt());
    }
}