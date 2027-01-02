package com.pulsewatch.monitor.security;

import com.pulsewatch.monitor.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkspaceAccessResolverTest {

    private final WorkspaceAccessResolver resolver = new WorkspaceAccessResolver();

    @Test
    void defaultsToFirstWorkspaceWhenHeaderNotProvided() {
        UUID userId = UUID.randomUUID();
        UUID wsId = UUID.randomUUID();
        Jwt jwt = jwtWithWorkspaces(userId, List.of(
                Map.of("id", wsId.toString(), "slug", "acme", "name", "Acme", "role", "OWNER")
        ));

        WorkspaceContext ctx = resolver.resolveWriteAccess(jwt, null);

        assertThat(ctx.userId()).isEqualTo(userId);
        assertThat(ctx.workspaceId()).isEqualTo(wsId);
        assertThat(ctx.workspaceSlug()).isEqualTo("acme");
        assertThat(ctx.role()).isEqualTo(WorkspaceRole.OWNER);
    }

    @Test
    void allowsViewerToReadButBlocksWrite() {
        UUID userId = UUID.randomUUID();
        UUID wsId = UUID.randomUUID();
        Jwt jwt = jwtWithWorkspaces(userId, List.of(
                Map.of("id", wsId.toString(), "slug", "acme", "name", "Acme", "role", "VIEWER")
        ));

        WorkspaceContext readCtx = resolver.resolveReadAccess(jwt, wsId);
        assertThat(readCtx.role()).isEqualTo(WorkspaceRole.VIEWER);

        assertThatThrownBy(() -> resolver.resolveWriteAccess(jwt, wsId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("read-only");
    }

    @Test
    void blocksAccessToWorkspaceNotInToken() {
        UUID userId = UUID.randomUUID();
        UUID ownWsId = UUID.randomUUID();
        UUID otherWsId = UUID.randomUUID();
        Jwt jwt = jwtWithWorkspaces(userId, List.of(
                Map.of("id", ownWsId.toString(), "slug", "mine", "name", "Mine", "role", "OWNER")
        ));

        assertThatThrownBy(() -> resolver.resolveReadAccess(jwt, otherWsId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining(otherWsId.toString());
    }

    private static Jwt jwtWithWorkspaces(UUID userId, List<Map<String, String>> workspaces) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(userId.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .claim("iss", "pulsewatch-auth")
                .claim("workspaces", workspaces)
                .build();
    }
}
