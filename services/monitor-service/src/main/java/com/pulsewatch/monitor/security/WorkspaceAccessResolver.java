package com.pulsewatch.monitor.security;

import com.pulsewatch.monitor.exception.ForbiddenException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Extracts and validates the caller's workspace membership and role directly from the
 * verified RS256 JWT issued by auth-service (zero network hop per request).
 */
@Component
public class WorkspaceAccessResolver {

    public WorkspaceContext resolveReadAccess(Jwt jwt, UUID requestedWorkspaceId) {
        UUID userId = parseUserId(jwt);
        List<WorkspaceContext> workspaces = extractWorkspaces(jwt, userId);

        if (workspaces.isEmpty()) {
            throw new ForbiddenException("Token does not contain any workspace memberships");
        }

        if (requestedWorkspaceId == null) {
            return workspaces.getFirst();
        }

        return workspaces.stream()
                .filter(w -> w.workspaceId().equals(requestedWorkspaceId))
                .findFirst()
                .orElseThrow(() -> new ForbiddenException("You do not have access to workspace " + requestedWorkspaceId));
    }

    public WorkspaceContext resolveWriteAccess(Jwt jwt, UUID requestedWorkspaceId) {
        WorkspaceContext context = resolveReadAccess(jwt, requestedWorkspaceId);
        if (!context.role().canWrite()) {
            throw new ForbiddenException("Workspace role " + context.role() + " is read-only");
        }
        return context;
    }

    private static UUID parseUserId(Jwt jwt) {
        String sub = jwt.getSubject();
        if (sub == null || sub.isBlank()) {
            throw new ForbiddenException("Token is missing subject claim");
        }
        try {
            return UUID.fromString(sub);
        } catch (IllegalArgumentException e) {
            throw new ForbiddenException("Token subject is not a valid UUID");
        }
    }

    private static List<WorkspaceContext> extractWorkspaces(Jwt jwt, UUID userId) {
        Object rawClaim = jwt.getClaim("workspaces");
        if (!(rawClaim instanceof List<?> rawList)) {
            return List.of();
        }

        return rawList.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .map(entry -> toWorkspaceContext(userId, entry))
                .toList();
    }

    private static WorkspaceContext toWorkspaceContext(UUID userId, Map<?, ?> entry) {
        Object idVal = entry.get("id");
        Object slugVal = entry.get("slug");
        Object roleVal = entry.get("role");
        if (idVal == null || slugVal == null || roleVal == null) {
            throw new ForbiddenException("Malformed workspace claim in token");
        }
        try {
            return new WorkspaceContext(
                    userId,
                    UUID.fromString(idVal.toString()),
                    slugVal.toString(),
                    WorkspaceRole.valueOf(roleVal.toString())
            );
        } catch (IllegalArgumentException e) {
            throw new ForbiddenException("Invalid workspace claim values in token");
        }
    }
}
