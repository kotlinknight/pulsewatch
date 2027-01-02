package com.pulsewatch.monitor.security;

public enum WorkspaceRole {
    OWNER,
    ADMIN,
    VIEWER;

    public boolean canWrite() {
        return this == OWNER || this == ADMIN;
    }
}
