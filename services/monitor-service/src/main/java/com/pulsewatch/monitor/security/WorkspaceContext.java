package com.pulsewatch.monitor.security;

import java.util.UUID;

public record WorkspaceContext(
        UUID userId,
        UUID workspaceId,
        String workspaceSlug,
        WorkspaceRole role
) {
}
