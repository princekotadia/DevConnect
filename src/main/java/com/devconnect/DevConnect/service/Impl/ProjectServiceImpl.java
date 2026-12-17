package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            DeveloperRepository developerRepository,
            SkillRepository skillRepository) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        List<Project> projects = projectRepository.findAll();
        List<ProjectResponseDTO> result = new ArrayList<>();
        for (Project project : projects) {
            result.add(ProjectResponseDTO.from(project));
        }
        return result;
    }

    @Override
    public ProjectResponseDTO getProjectById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        return ProjectResponseDTO.from(project);
    }

    @Override
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        List<Project> projects = projectRepository.findProjectsBySkill(skill);
        List<ProjectResponseDTO> result = new ArrayList<>();
        for (Project project : projects) {
            result.add(ProjectResponseDTO.from(project));
        }
        return result;
    }

    @Override
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "id", developerId);
        }
        List<Project> projects = projectRepository.findProjectsByDeveloperId(developerId);
        List<ProjectResponseDTO> result = new ArrayList<>();
        for (Project project : projects) {
            result.add(ProjectResponseDTO.from(project));
        }
        return result;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        if (request.getOwnerId() == null) {
            throw new ResourceNotFoundException("Developer", "id", null);
        }
        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", request.getOwnerId()));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId(
                request.getProjectTitle(), owner.getDeveloperId())) {
            return null;
        }

        Project project = new Project();
        project.setProjectTitle(request.getProjectTitle());
        project.setDescription(request.getDescription());
        project.setGithubUrl(request.getGithubUrl());
        project.setOwner(owner);
        project.setTechStack(resolveTechStack(request.getTechStackIds()));
        project.setMembers(buildMembers(project, owner, request.getMemberIds()));

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO request) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));

        if (request.getOwnerId() == null) {
            throw new ResourceNotFoundException("Developer", "id", null);
        }
        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", request.getOwnerId()));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                request.getProjectTitle(), owner.getDeveloperId(), id)) {
            return null;
        }

        existing.setProjectTitle(request.getProjectTitle());
        existing.setDescription(request.getDescription());
        existing.setGithubUrl(request.getGithubUrl());
        existing.setOwner(owner);
        existing.setTechStack(resolveTechStack(request.getTechStackIds()));

        List<ProjectMember> newMembers = buildMembers(existing, owner, request.getMemberIds());
        existing.setMembers(new ArrayList<>());
        projectMemberRepository.deleteByProjectId(id);
        projectMemberRepository.flush();
        existing.setMembers(newMembers);

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));

        String newTitle = request.getProjectTitle() != null
                ? request.getProjectTitle()
                : existing.getProjectTitle();

        Developer newOwner = existing.getOwner();
        if (request.getOwnerId() != null) {
            newOwner = developerRepository.findById(request.getOwnerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", request.getOwnerId()));
        }

        if ((request.getProjectTitle() != null || request.getOwnerId() != null)
                && projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                newTitle, newOwner.getDeveloperId(), id)) {
            return null;
        }

        if (request.getProjectTitle() != null) {
            existing.setProjectTitle(request.getProjectTitle());
        }
        if (request.getDescription() != null) {
            existing.setDescription(request.getDescription());
        }
        if (request.getGithubUrl() != null) {
            existing.setGithubUrl(request.getGithubUrl());
        }
        if (request.getOwnerId() != null) {
            existing.setOwner(newOwner);
        }
        if (request.getTechStackIds() != null) {
            existing.setTechStack(resolveTechStack(request.getTechStackIds()));
        }
        if (request.getMemberIds() != null) {
            List<ProjectMember> newMembers = buildMembers(existing, newOwner, request.getMemberIds());
            existing.setMembers(new ArrayList<>());
            projectMemberRepository.deleteByProjectId(id);
            projectMemberRepository.flush();
            existing.setMembers(newMembers);
        }

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    private List<Skill> resolveTechStack(List<Long> skillIds) {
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

    private List<ProjectMember> buildMembers(Project project, Developer owner, List<Long> memberIds) {
        List<ProjectMember> members = new ArrayList<>();
        Set<Long> addedIds = new LinkedHashSet<>();

        members.add(new ProjectMember(owner, project, ProjectMemberRole.OWNER));
        addedIds.add(owner.getDeveloperId());

        if (memberIds != null) {
            for (Long memberId : memberIds) {
                if (memberId != null && addedIds.add(memberId)) {
                    Developer dev = developerRepository.findById(memberId)
                            .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", memberId));
                    members.add(new ProjectMember(dev, project, ProjectMemberRole.CONTRIBUTOR));
                }
            }
        }
        return members;
    }
}
