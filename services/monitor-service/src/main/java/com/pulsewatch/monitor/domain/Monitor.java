package com.pulsewatch.monitor.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "monitors")
public class Monitor {

    @Id
    private UUID id;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "workspace_slug", nullable = false, length = 64)
    private String workspaceSlug;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "http_method", nullable = false, length = 10)
    private HttpMethodType httpMethod;

    @Column(name = "interval_seconds", nullable = false)
    private int intervalSeconds;

    @Column(name = "timeout_ms", nullable = false)
    private int timeoutMs;

    @Column(name = "expected_status", nullable = false)
    private int expectedStatus;

    @Column(name = "failure_threshold", nullable = false)
    private int failureThreshold;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false, length = 16)
    private MonitorStatus currentStatus;

    @Column(name = "consecutive_failures", nullable = false)
    private int consecutiveFailures;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "next_check_at", nullable = false)
    private Instant nextCheckAt;

    @Column(name = "last_checked_at")
    private Instant lastCheckedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Monitor() {
    }

    public Monitor(
            UUID workspaceId,
            String workspaceSlug,
            String name,
            String url,
            HttpMethodType httpMethod,
            int intervalSeconds,
            int timeoutMs,
            int expectedStatus,
            int failureThreshold
    ) {
        Instant now = Instant.now();
        this.id = UUID.randomUUID();
        this.workspaceId = workspaceId;
        this.workspaceSlug = workspaceSlug;
        this.name = name;
        this.url = url;
        this.httpMethod = httpMethod;
        this.intervalSeconds = intervalSeconds;
        this.timeoutMs = timeoutMs;
        this.expectedStatus = expectedStatus;
        this.failureThreshold = failureThreshold;
        this.currentStatus = MonitorStatus.PENDING;
        this.consecutiveFailures = 0;
        this.enabled = true;
        this.nextCheckAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.nextCheckAt == null) {
            this.nextCheckAt = now;
        }
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateConfiguration(
            String name,
            String url,
            HttpMethodType httpMethod,
            int intervalSeconds,
            int timeoutMs,
            int expectedStatus,
            int failureThreshold
    ) {
        this.name = name;
        this.url = url;
        this.httpMethod = httpMethod;
        this.intervalSeconds = intervalSeconds;
        this.timeoutMs = timeoutMs;
        this.expectedStatus = expectedStatus;
        this.failureThreshold = failureThreshold;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public String getWorkspaceSlug() {
        return workspaceSlug;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public HttpMethodType getHttpMethod() {
        return httpMethod;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public int getExpectedStatus() {
        return expectedStatus;
    }

    public int getFailureThreshold() {
        return failureThreshold;
    }

    public MonitorStatus getCurrentStatus() {
        return currentStatus;
    }

    public void setCurrentStatus(MonitorStatus currentStatus) {
        this.currentStatus = currentStatus;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures;
    }

    public void setConsecutiveFailures(int consecutiveFailures) {
        this.consecutiveFailures = consecutiveFailures;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Instant getNextCheckAt() {
        return nextCheckAt;
    }

    public void setNextCheckAt(Instant nextCheckAt) {
        this.nextCheckAt = nextCheckAt;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }

    public void setLastCheckedAt(Instant lastCheckedAt) {
        this.lastCheckedAt = lastCheckedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
