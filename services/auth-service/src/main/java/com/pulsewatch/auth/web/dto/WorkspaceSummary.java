package com.pulsewatch.auth.web.dto;

import com.pulsewatch.auth.domain.WorkspaceMember;
import com.pulsewatch.auth.domain.WorkspaceRole;

import java.util.UUID;

public record WorkspaceSummary(UUID id, String name, String slug, WorkspaceRole role) {

    public static WorkspaceSummary from(WorkspaceMember member) {
        return new WorkspaceSummary(
                member.getWorkspace().getId(),
                member.getWorkspace().getName(),
                member.getWorkspace().getSlug(),
                member.getRole()
        );
    }
}
