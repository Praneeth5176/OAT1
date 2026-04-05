package com.example.demo.reports;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "scheduled_reports")
public class ScheduledReportEntity {

    @Id
    @Column(name = "schedule_id", nullable = false, length = 64)
    private String scheduleId;

    @Column(name = "schedule_name", nullable = false, length = 255)
    private String scheduleName;

    @Column(name = "report_type", nullable = false, length = 128)
    private String reportType;

    @Column(name = "export_format", nullable = false, length = 16)
    private String exportFormat;

    @Column(name = "filter_json", nullable = false, length = 4096)
    private String filterJson;

    @Column(name = "cadence", nullable = false, length = 32)
    private String cadence;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "next_run_at", nullable = false)
    private Instant nextRunAt;

    protected ScheduledReportEntity() {
    }

    public ScheduledReportEntity(String scheduleId, String scheduleName, String reportType, String exportFormat, String filterJson, String cadence, Instant createdAt, Instant nextRunAt) {
        this.scheduleId = scheduleId;
        this.scheduleName = scheduleName;
        this.reportType = reportType;
        this.exportFormat = exportFormat;
        this.filterJson = filterJson;
        this.cadence = cadence;
        this.createdAt = createdAt;
        this.nextRunAt = nextRunAt;
    }

    public String getScheduleId() { return scheduleId; }
    public String getScheduleName() { return scheduleName; }
    public String getReportType() { return reportType; }
    public String getExportFormat() { return exportFormat; }
    public String getFilterJson() { return filterJson; }
    public String getCadence() { return cadence; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getNextRunAt() { return nextRunAt; }
}
