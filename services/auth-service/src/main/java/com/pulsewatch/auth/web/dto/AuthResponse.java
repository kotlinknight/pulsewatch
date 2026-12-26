package com.pulsewatch.auth.web.dto;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserSummary user,
        List<WorkspaceSummary> workspaces
) {
}
