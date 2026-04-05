CREATE TABLE generated_reports (
    report_id VARCHAR(64) PRIMARY KEY,
    report_type VARCHAR(128) NOT NULL,
    export_format VARCHAR(16) NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL,
    rows_json VARCHAR(32768) NOT NULL,
    content BYTEA NOT NULL
);

CREATE TABLE scheduled_reports (
    schedule_id VARCHAR(64) PRIMARY KEY,
    schedule_name VARCHAR(255) NOT NULL,
    report_type VARCHAR(128) NOT NULL,
    export_format VARCHAR(16) NOT NULL,
    filter_json VARCHAR(4096) NOT NULL,
    cadence VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    next_run_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_generated_reports_type ON generated_reports (report_type, generated_at);
CREATE INDEX idx_scheduled_reports_next_run ON scheduled_reports (next_run_at);
