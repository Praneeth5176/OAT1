package com.example.demo.reports;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "generated_reports")
public class GeneratedReportEntity {

    @Id
    @Column(name = "report_id", nullable = false, length = 64)
    private String reportId;

    @Column(name = "report_type", nullable = false, length = 128)
    private String reportType;

    @Column(name = "export_format", nullable = false, length = 16)
    private String exportFormat;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    @Column(name = "rows_json", nullable = false, length = 32768)
    private String rowsJson;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "content", nullable = false, length = 1048576)
    private byte[] content;

    protected GeneratedReportEntity() {
    }

    public GeneratedReportEntity(String reportId, String reportType, String exportFormat, Instant generatedAt, String rowsJson, byte[] content) {
        this.reportId = reportId;
        this.reportType = reportType;
        this.exportFormat = exportFormat;
        this.generatedAt = generatedAt;
        this.rowsJson = rowsJson;
        this.content = content;
    }

    public String getReportId() { return reportId; }
    public String getReportType() { return reportType; }
    public String getExportFormat() { return exportFormat; }
    public Instant getGeneratedAt() { return generatedAt; }
    public String getRowsJson() { return rowsJson; }
    public byte[] getContent() { return content; }
}
