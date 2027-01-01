CREATE TABLE monitors (
    id                   UUID          PRIMARY KEY,
    workspace_id         UUID          NOT NULL,
    workspace_slug       VARCHAR(64)   NOT NULL,
    name                 VARCHAR(120)  NOT NULL,
    url                  VARCHAR(2048) NOT NULL,
    http_method          VARCHAR(10)   NOT NULL DEFAULT 'GET' CHECK (http_method IN ('GET', 'HEAD', 'POST')),
    interval_seconds     INTEGER       NOT NULL DEFAULT 60 CHECK (interval_seconds >= 15 AND interval_seconds <= 3600),
    timeout_ms           INTEGER       NOT NULL DEFAULT 5000 CHECK (timeout_ms >= 500 AND timeout_ms <= 30000),
    expected_status      INTEGER       NOT NULL DEFAULT 200 CHECK (expected_status >= 100 AND expected_status <= 599),
    failure_threshold    INTEGER       NOT NULL DEFAULT 3 CHECK (failure_threshold >= 1 AND failure_threshold <= 10),
    current_status       VARCHAR(16)   NOT NULL DEFAULT 'PENDING' CHECK (current_status IN ('PENDING', 'UP', 'DOWN')),
    consecutive_failures INTEGER       NOT NULL DEFAULT 0 CHECK (consecutive_failures >= 0),
    enabled              BOOLEAN       NOT NULL DEFAULT TRUE,
    next_check_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    last_checked_at      TIMESTAMPTZ,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_monitors_workspace_id ON monitors(workspace_id);
CREATE INDEX idx_monitors_due_checks   ON monitors(next_check_at) WHERE enabled = TRUE;

CREATE TABLE check_results (
    id            UUID         PRIMARY KEY,
    monitor_id    UUID         NOT NULL REFERENCES monitors(id) ON DELETE CASCADE,
    status_up     BOOLEAN      NOT NULL,
    http_status   INTEGER,
    latency_ms    INTEGER      NOT NULL CHECK (latency_ms >= 0),
    error_message VARCHAR(500),
    checked_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_check_results_monitor_checked ON check_results(monitor_id, checked_at DESC);
