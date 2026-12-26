package com.pulsewatch.auth.web.dto;

import java.util.List;

public record WorkspaceCreatedResponse(
        WorkspaceSummary workspace,
        List<WorkspaceSummary> workspaces,
        String accessToken,
        long expiresInSeconds
) {
}
