package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    public List<DeveloperResponseDTO> getAllDevelopers() {
        List<Developer> developers = developerRepository.findAll();
        List<DeveloperResponseDTO> result = new ArrayList<>();
        for (Developer developer : developers) {
            result.add(DeveloperResponseDTO.from(developer));
        }
        return result;
    }

    @Override
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        List<Developer> developers = developerRepository.getDeveloperBySkill(skill);
        List<DeveloperResponseDTO> result = new ArrayList<>();
        for (Developer developer : developers) {
            result.add(DeveloperResponseDTO.from(developer));
        }
        return result;
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request) {
        if (developerRepository.existsByEmailOrPhoneNumber(request.getEmail(), request.getPhoneNumber())) {
            return null;
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(request.getName());
        newDeveloper.setEmail(request.getEmail());
        newDeveloper.setPhoneNumber(request.getPhoneNumber());
        newDeveloper.setBio(request.getBio());
        newDeveloper.setLinkedInURL(request.getLinkedInUrl());
        newDeveloper.setGitHubURL(request.getGithubUrl());
        newDeveloper.setYearsOfExperience(request.getYearsOfExperience());
        newDeveloper.setSkills(resolveSkills(request.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));

        if (developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(request.getEmail(), developerId)
                || developerRepository.existsByPhoneNumberAndDeveloperIdNot(request.getPhoneNumber(), developerId)) {
            return null;
        }

        existing.setName(request.getName());
        existing.setEmail(request.getEmail());
        existing.setPhoneNumber(request.getPhoneNumber());
        existing.setBio(request.getBio());
        existing.setGitHubURL(request.getGithubUrl());
        existing.setLinkedInURL(request.getLinkedInUrl());
        existing.setYearsOfExperience(request.getYearsOfExperience());
        existing.setSkills(resolveSkills(request.getSkillIds()));
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO request) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));

        if (request.getEmail() != null
                && developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(request.getEmail(), developerId)) {
            return null;
        }
        if (request.getPhoneNumber() != null
                && developerRepository.existsByPhoneNumberAndDeveloperIdNot(request.getPhoneNumber(), developerId)) {
            return null;
        }

        if (request.getName() != null) {
            existing.setName(request.getName());
        }
        if (request.getEmail() != null) {
            existing.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null) {
            existing.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getBio() != null) {
            existing.setBio(request.getBio());
        }
        if (request.getGithubUrl() != null) {
            existing.setGitHubURL(request.getGithubUrl());
        }
        if (request.getLinkedInUrl() != null) {
            existing.setLinkedInURL(request.getLinkedInUrl());
        }
        if (request.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getSkillIds() != null) {
            existing.setSkills(resolveSkills(request.getSkillIds()));
        }
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        List<Skill> skills = new ArrayList<>();
        for (Long skillId : uniqueIds) {
            if (skillId == null) {
                continue;
            }
            Skill skill = skillRepository.findById(skillId)
                    .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", skillId));
            skills.add(skill);
        }
        return skills;
    }
}
