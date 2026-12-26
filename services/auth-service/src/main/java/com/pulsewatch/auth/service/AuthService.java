package com.pulsewatch.auth.service;

import com.pulsewatch.auth.domain.RefreshToken;
import com.pulsewatch.auth.domain.User;
import com.pulsewatch.auth.domain.Workspace;
import com.pulsewatch.auth.domain.WorkspaceMember;
import com.pulsewatch.auth.domain.WorkspaceRole;
import com.pulsewatch.auth.exception.ConflictException;
import com.pulsewatch.auth.exception.UnauthorizedException;
import com.pulsewatch.auth.repository.RefreshTokenRepository;
import com.pulsewatch.auth.repository.UserRepository;
import com.pulsewatch.auth.repository.WorkspaceMemberRepository;
import com.pulsewatch.auth.repository.WorkspaceRepository;
import com.pulsewatch.auth.web.dto.AuthResponse;
import com.pulsewatch.auth.web.dto.LoginRequest;
import com.pulsewatch.auth.web.dto.RefreshRequest;
import com.pulsewatch.auth.web.dto.RegisterRequest;
import com.pulsewatch.auth.web.dto.UserProfileResponse;
import com.pulsewatch.auth.web.dto.UserSummary;
import com.pulsewatch.auth.web.dto.WorkspaceSummary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(
            UserRepository userRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        String fullName = request.fullName().trim();
        String workspaceName = (request.workspaceName() == null || request.workspaceName().isBlank())
                ? fullName + "'s Workspace"
                : request.workspaceName().trim();

        String slug = resolveWorkspaceSlug(request.workspaceSlug(), workspaceName);

        User user = userRepository.save(new User(email, passwordEncoder.encode(request.password()), fullName));
        Workspace workspace = workspaceRepository.save(new Workspace(workspaceName, slug));
        WorkspaceMember membership = workspaceMemberRepository.save(
                new WorkspaceMember(workspace, user, WorkspaceRole.OWNER)
        );

        return issueAuthResponse(user, List.of(membership));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        List<WorkspaceMember> memberships = workspaceMemberRepository.findAllWithWorkspaceByUserId(user.getId());
        return issueAuthResponse(user, memberships);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String tokenHash = tokenService.hashRefreshToken(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHashWithUser(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired refresh token"));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        existing.revoke();
        User user = existing.getUser();
        List<WorkspaceMember> memberships = workspaceMemberRepository.findAllWithWorkspaceByUserId(user.getId());
        return issueAuthResponse(user, memberships);
    }

    @Transactional
    public void logout(RefreshRequest request) {
        String tokenHash = tokenService.hashRefreshToken(request.refreshToken());
        refreshTokenRepository.findByTokenHashWithUser(tokenHash)
                .ifPresent(token -> {
                    if (!token.isRevoked()) {
                        token.revoke();
                    }
                });
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        List<WorkspaceSummary> workspaces = workspaceMemberRepository.findAllWithWorkspaceByUserId(userId)
                .stream()
                .map(WorkspaceSummary::from)
                .toList();
        return new UserProfileResponse(UserSummary.from(user), workspaces);
    }

    private AuthResponse issueAuthResponse(User user, List<WorkspaceMember> memberships) {
        TokenService.IssuedAccessToken accessToken = tokenService.issueAccessToken(user, memberships);
        String rawRefreshToken = tokenService.generateRawRefreshToken();
        String refreshHash = tokenService.hashRefreshToken(rawRefreshToken);
        refreshTokenRepository.save(new RefreshToken(user, refreshHash, tokenService.computeRefreshTokenExpiry()));

        List<WorkspaceSummary> workspaceSummaries = memberships.stream()
                .map(WorkspaceSummary::from)
                .toList();

        return new AuthResponse(
                accessToken.token(),
                rawRefreshToken,
                "Bearer",
                accessToken.expiresInSeconds(),
                UserSummary.from(user),
                workspaceSummaries
        );
    }

    private String resolveWorkspaceSlug(String explicitSlug, String workspaceName) {
        if (explicitSlug != null && !explicitSlug.isBlank()) {
            String slug = explicitSlug.trim().toLowerCase(Locale.ROOT);
            if (slug.length() < 3) {
                throw new IllegalArgumentException("Workspace slug must be at least 3 characters");
            }
            if (workspaceRepository.existsBySlug(slug)) {
                throw new ConflictException("Workspace slug is already taken");
            }
            return slug;
        }
        return SlugGenerator.generateUniqueSlug(workspaceName, workspaceRepository::existsBySlug);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
