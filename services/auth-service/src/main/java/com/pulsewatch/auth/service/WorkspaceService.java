package com.pulsewatch.auth.service;

import com.pulsewatch.auth.domain.User;
import com.pulsewatch.auth.domain.Workspace;
import com.pulsewatch.auth.domain.WorkspaceMember;
import com.pulsewatch.auth.domain.WorkspaceRole;
import com.pulsewatch.auth.exception.ConflictException;
import com.pulsewatch.auth.exception.UnauthorizedException;
import com.pulsewatch.auth.repository.UserRepository;
import com.pulsewatch.auth.repository.WorkspaceMemberRepository;
import com.pulsewatch.auth.repository.WorkspaceRepository;
import com.pulsewatch.auth.web.dto.CreateWorkspaceRequest;
import com.pulsewatch.auth.web.dto.WorkspaceCreatedResponse;
import com.pulsewatch.auth.web.dto.WorkspaceSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class WorkspaceService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final TokenService tokenService;

    public WorkspaceService(
            UserRepository userRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            TokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public WorkspaceCreatedResponse createWorkspace(UUID userId, CreateWorkspaceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        String name = request.name().trim();
        String slug;
        if (request.slug() != null && !request.slug().isBlank()) {
            slug = request.slug().trim().toLowerCase(Locale.ROOT);
            if (slug.length() < 3) {
                throw new IllegalArgumentException("Workspace slug must be at least 3 characters");
            }
            if (workspaceRepository.existsBySlug(slug)) {
                throw new ConflictException("Workspace slug is already taken");
            }
        } else {
            slug = SlugGenerator.generateUniqueSlug(name, workspaceRepository::existsBySlug);
        }

        Workspace workspace = workspaceRepository.save(new Workspace(name, slug));
        WorkspaceMember createdMember = workspaceMemberRepository.save(
                new WorkspaceMember(workspace, user, WorkspaceRole.OWNER)
        );

        List<WorkspaceMember> allMemberships = workspaceMemberRepository.findAllWithWorkspaceByUserId(userId);
        TokenService.IssuedAccessToken accessToken = tokenService.issueAccessToken(user, allMemberships);

        return new WorkspaceCreatedResponse(
                WorkspaceSummary.from(createdMember),
                allMemberships.stream().map(WorkspaceSummary::from).toList(),
                accessToken.token(),
                accessToken.expiresInSeconds()
        );
    }
}
