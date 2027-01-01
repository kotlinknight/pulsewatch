package com.pulsewatch.monitor.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "check_results")
public class CheckResult {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitor_id", nullable = false)
    private Monitor monitor;

    @Column(name = "status_up", nullable = false)
    private boolean statusUp;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "latency_ms", nullable = false)
    private int latencyMs;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "checked_at", nullable = false, updatable = false)
    private Instant checkedAt;

    protected CheckResult() {
    }

    public CheckResult(Monitor monitor, boolean statusUp, Integer httpStatus, int latencyMs, String errorMessage, Instant checkedAt) {
        this.id = UUID.randomUUID();
        this.monitor = monitor;
        this.statusUp = statusUp;
        this.httpStatus = httpStatus;
        this.latencyMs = latencyMs;
        this.errorMessage = errorMessage;
        this.checkedAt = checkedAt != null ? checkedAt : Instant.now();
    }

    @PrePersist
    void prePersist() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.checkedAt == null) {
            this.checkedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Monitor getMonitor() {
        return monitor;
    }

    public boolean isStatusUp() {
        return statusUp;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public int getLatencyMs() {
        return latencyMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }
}
