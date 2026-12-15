package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponse getDeveloperById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skill must not be blank");
        }
        return developerRepository.findBySkillName(skill.trim()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest r) {
        String email = clean("email", r.email()).toLowerCase();
        String phone = clean("phoneNumber", r.phoneNumber());

        if (developerRepository.existsByEmail(email)) {
            throw conflict("A developer with this email already exists");
        }
        if (developerRepository.existsByPhoneNumber(phone)) {
            throw conflict("A developer with this phone number already exists");
        }

        Developer d = new Developer();
        fill(d, r.name(), email, phone, r.bio(), r.city(), r.yearsOfExperience(),
                r.githubUrl(), r.linkedInUrl(), r.skills());
        return toResponse(developerRepository.saveAndFlush(d));
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, ReplaceDeveloperRequest r) {
        Developer d = findOrThrow(id);
        String email = clean("email", r.email()).toLowerCase();
        String phone = clean("phoneNumber", r.phoneNumber());

        if (developerRepository.existsByEmailAndIdNot(email, id)) {
            throw conflict("Another developer already uses this email");
        }
        if (developerRepository.existsByPhoneNumberAndIdNot(phone, id)) {
            throw conflict("Another developer already uses this phone number");
        }

        fill(d, r.name(), email, phone, r.bio(), r.city(), r.yearsOfExperience(),
                r.githubUrl(), r.linkedInUrl(), r.skills());
        d.setUpdatedAt(LocalDateTime.now());
        return toResponse(developerRepository.saveAndFlush(d));
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest r) {
        Developer d = findOrThrow(id);

        if (r.name() != null) {
            d.setName(clean("name", r.name()));
        }
        if (r.email() != null) {
            String email = clean("email", r.email()).toLowerCase();
            if (!email.equals(d.getEmail()) && developerRepository.existsByEmailAndIdNot(email, id)) {
                throw conflict("Another developer already uses this email");
            }
            d.setEmail(email);
        }
        if (r.phoneNumber() != null) {
            String phone = clean("phoneNumber", r.phoneNumber());
            if (!phone.equals(d.getPhoneNumber()) && developerRepository.existsByPhoneNumberAndIdNot(phone, id)) {
                throw conflict("Another developer already uses this phone number");
            }
            d.setPhoneNumber(phone);
        }
        if (r.bio() != null) {
            d.setBio(clean("bio", r.bio()));
        }
        if (r.city() != null) {
            d.setCity(r.city());
        }
        if (r.yearsOfExperience() != null) {
            d.setYearsOfExperience(r.yearsOfExperience());
        }
        if (r.githubUrl() != null) {
            d.setGithubInURL(r.githubUrl());
        }
        if (r.linkedInUrl() != null) {
            d.setLinkedInURL(r.linkedInUrl());
        }
        if (r.skills() != null) {
            replaceSkills(d, resolveSkills(r.skills()));
        }

        d.setUpdatedAt(LocalDateTime.now());
        return toResponse(developerRepository.saveAndFlush(d));
    }

    // ───────────── helpers ─────────────

    private Developer findOrThrow(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Developer not found with id " + id));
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

    private void fill(Developer d, String name, String email, String phone, String bio, String city,
                      Double years, String github, String linkedIn, List<String> skills) {
        d.setName(clean("name", name));
        d.setEmail(email);
        d.setPhoneNumber(phone);
        d.setBio(clean("bio", bio));
        d.setCity(city);
        d.setYearsOfExperience(years);
        d.setGithubInURL(github);
        d.setLinkedInURL(linkedIn);
        replaceSkills(d, resolveSkills(skills));
    }

    private void replaceSkills(Developer d, List<Skill> skills) {
        d.getSkills().clear();
        d.getSkills().addAll(skills);
    }

    // Finds each skill by name (case-insensitive) or creates it if it doesn't exist yet
    private List<Skill> resolveSkills(List<String> names) {
        List<Skill> result = new ArrayList<>();
        if (names == null) {
            return result;
        }
        Set<String> seen = new HashSet<>();
        for (String raw : names) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String name = raw.trim();
            if (!seen.add(name.toLowerCase())) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name)));
            result.add(skill);
        }
        return result;
    }

    private DeveloperResponse toResponse(Developer d) {
        List<String> skills = d.getSkills().stream().map(Skill::getName).toList();
        return new DeveloperResponse(
                d.getId(), d.getName(), d.getEmail(), d.getPhoneNumber(), d.getBio(), d.getCity(),
                d.getYearsOfExperience(), d.getGithubInURL(), d.getLinkedInURL(),
                skills, d.getCreatedAt(), d.getUpdatedAt());
    }
}