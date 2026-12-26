package com.pulsewatch.auth.web.dto;

import java.util.List;

public record UserProfileResponse(UserSummary user, List<WorkspaceSummary> workspaces) {
}
