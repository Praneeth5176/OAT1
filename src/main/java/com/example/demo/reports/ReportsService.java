package com.example.demo.reports;

import com.example.demo.admin.AdminService;
import com.example.demo.audit.AuditLogService;
import com.example.demo.clm.EnrollmentService;
import com.example.demo.kms.KmsService;
import com.example.demo.shared.IdFactory;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportsService {

    private final EnrollmentService enrollmentService;
    private final AdminService adminService;
    private final KmsService kmsService;
    private final AuditLogService auditLogService;
    private final IdFactory idFactory;
    private final GeneratedReportRepository generatedReportRepository;
    private final ScheduledReportRepository scheduledReportRepository;
    private final ObjectMapper objectMapper;

    public ReportsService(EnrollmentService enrollmentService,
                          AdminService adminService,
                          KmsService kmsService,
                          AuditLogService auditLogService,
                          IdFactory idFactory,
                          GeneratedReportRepository generatedReportRepository,
                          ScheduledReportRepository scheduledReportRepository,
                          ObjectMapper objectMapper) {
        this.enrollmentService = enrollmentService;
        this.adminService = adminService;
        this.kmsService = kmsService;
        this.auditLogService = auditLogService;
        this.idFactory = idFactory;
        this.generatedReportRepository = generatedReportRepository;
        this.scheduledReportRepository = scheduledReportRepository;
        this.objectMapper = objectMapper;
    }

    public ReportRunResponse run(ReportRunRequest request) {
        String reportId = idFactory.next("rpt");
        String exportFormat = normalizeFormat(request.exportFormat());
        ReportFilter filter = ReportFilter.from(request.filters());
        List<Map<String, Object>> rows = buildRows(request.reportType(), filter);
        byte[] content = renderContent(request.reportType(), exportFormat, rows);

        GeneratedReport generatedReport = new GeneratedReport(reportId, request.reportType(), exportFormat, Instant.now(), rows, content);
        generatedReportRepository.save(new GeneratedReportEntity(
                generatedReport.reportId(), generatedReport.reportType(), generatedReport.exportFormat(),
                generatedReport.generatedAt(), writeJson(rows), content
        ));
        auditLogService.append("reports.service", "REPORT_RUN", "REPORT", reportId, request.reportType() + ",format=" + exportFormat);
        return new ReportRunResponse(reportId, request.reportType(), exportFormat, generatedReport.generatedAt(), rows.size(), filter.appliedFilters(), "/ui/reports/" + reportId + "/download");
    }

    public ReportScheduleResponse schedule(ReportScheduleRequest request) {
        String scheduleId = idFactory.next("sched");
        Instant createdAt = Instant.now();
        Instant nextRunAt = createdAt.plusSeconds(resolveCadenceSeconds(request.cadence()));
        ScheduledReport scheduledReport = new ScheduledReport(
                scheduleId, request.scheduleName(), request.reportType(), normalizeFormat(request.exportFormat()),
                ReportFilter.from(request.filters()), request.cadence(), createdAt, nextRunAt
        );
        Map<String, Object> filterPayload = new LinkedHashMap<>();
        filterPayload.put("ca", scheduledReport.filter().ca());
        filterPayload.put("profile", scheduledReport.filter().profile());
        filterPayload.put("tenant", scheduledReport.filter().tenant());
        filterPayload.put("from", scheduledReport.filter().from());
        filterPayload.put("to", scheduledReport.filter().to());
        scheduledReportRepository.save(new ScheduledReportEntity(
                scheduledReport.scheduleId(), scheduledReport.scheduleName(), scheduledReport.reportType(),
                scheduledReport.exportFormat(), writeJson(filterPayload), scheduledReport.cadence(), createdAt, nextRunAt
        ));
        auditLogService.append("reports.service", "REPORT_SCHEDULED", "REPORT_SCHEDULE", scheduleId, request.reportType() + ",cadence=" + request.cadence());
        return new ReportScheduleResponse(scheduleId, request.scheduleName(), request.reportType(), request.cadence(), normalizeFormat(request.exportFormat()), createdAt, nextRunAt);
    }

    public List<GeneratedReportSummaryResponse> generatedReports() {
        return generatedReportRepository.findAll().stream()
                .sorted(Comparator.comparing(GeneratedReportEntity::getGeneratedAt).reversed())
                .map(report -> new GeneratedReportSummaryResponse(
                        report.getReportId(),
                        report.getReportType(),
                        report.getExportFormat(),
                        report.getGeneratedAt(),
                        readRows(report.getRowsJson()).size(),
                        "/ui/reports/" + report.getReportId() + "/download"
                ))
                .toList();
    }

    public List<ScheduledReportSummaryResponse> scheduledReports() {
        return scheduledReportRepository.findAll().stream()
                .sorted(Comparator.comparing(ScheduledReportEntity::getCreatedAt).reversed())
                .map(report -> {
                    ReportFilter filter = readFilter(report.getFilterJson());
                    return new ScheduledReportSummaryResponse(
                            report.getScheduleId(),
                            report.getScheduleName(),
                            report.getReportType(),
                            report.getExportFormat(),
                            report.getCadence(),
                            filter.appliedFilters(),
                            report.getCreatedAt(),
                            report.getNextRunAt()
                    );
                })
                .toList();
    }

    public ReportDownload download(String id) {
        GeneratedReportEntity report = generatedReportRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown report: " + id));
        String extension = "CSV".equals(report.getExportFormat()) ? "csv" : "pdf";
        String contentType = "CSV".equals(report.getExportFormat()) ? "text/csv" : "application/pdf";
        return new ReportDownload(report.getReportType() + "-" + id + "." + extension, contentType, report.getContent());
    }

    private List<Map<String, Object>> buildRows(String reportType, ReportFilter filter) {
        List<Map<String, Object>> rows = switch (normalizeType(reportType)) {
            case "CERTIFICATE_ISSUANCE" -> issuanceRows();
            case "REVOCATION" -> revocationRows();
            case "OCSP_ACTIVITY" -> ocspRows();
            case "CRL_PUBLICATION" -> crlRows();
            case "ADMIN_ACTIVITY" -> adminRows();
            case "KEY_OPERATIONS" -> keyOperationRows();
            default -> throw new IllegalArgumentException("Unsupported report type: " + reportType);
        };
        return rows.stream()
                .filter(filter::matches)
                .sorted(Comparator.comparing(row -> String.valueOf(row.getOrDefault("timestamp", ""))))
                .toList();
    }

    private List<Map<String, Object>> issuanceRows() {
        return enrollmentService.issuanceRows();
    }

    private List<Map<String, Object>> revocationRows() {
        return auditLogService.readAll().stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .filter(record -> record.action().contains("REVOCATION") || "REVOKED".equals(record.action()) || "REVOCATION_COMPLETED".equals(record.action()))
                .map(record -> row("timestamp", record.timestamp(), "certificateSerial", record.resourceId(), "action", record.action(), "details", record.details(), "tenant", "t_oem_a", "ca", "ca_root_offline"))
                .toList();
    }

    private List<Map<String, Object>> ocspRows() {
        return auditLogService.readAll().stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .filter(record -> record.action().contains("REVOCATION") || "CERTIFICATE_STATE_CHANGED".equals(record.action()))
                .map(record -> row("timestamp", record.timestamp(), "certificateSerial", record.resourceId(), "ocspStatus", "UPDATED_IMMEDIATELY", "details", record.details(), "tenant", "t_oem_a", "ca", "ca_root_offline"))
                .toList();
    }

    private List<Map<String, Object>> crlRows() {
        List<Map<String, Object>> rows = auditLogService.readAll().stream()
                .filter(record -> "CRL".equals(record.resourceType()) || record.action().contains("CRL"))
                .map(record -> row("timestamp", record.timestamp(), "publicationType", record.action(), "details", record.details(), "ca", "ca_root_offline"))
                .toList();
        if (rows.isEmpty()) {
            rows = List.of(row("timestamp", Instant.now(), "publicationType", "SCHEDULED_CRL", "details", "Default scheduled CRL publication window", "ca", "ca_root_offline"));
        }
        return rows;
    }

    private List<Map<String, Object>> adminRows() {
        return adminService.adminActivityRows();
    }

    private List<Map<String, Object>> keyOperationRows() {
        return kmsService.operationRows();
    }

    private byte[] renderContent(String reportType, String exportFormat, List<Map<String, Object>> rows) {
        String body = "CSV".equals(exportFormat) ? toCsv(rows) : toPdfLike(reportType, rows);
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private String toCsv(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) {
            return "no_data\n";
        }
        List<String> headers = new ArrayList<>(rows.getFirst().keySet());
        StringBuilder builder = new StringBuilder();
        builder.append(String.join(",", headers)).append('\n');
        for (Map<String, Object> row : rows) {
            List<String> values = headers.stream().map(header -> escapeCsv(String.valueOf(row.getOrDefault(header, "")))).toList();
            builder.append(String.join(",", values)).append('\n');
        }
        return builder.toString();
    }

    private String toPdfLike(String reportType, List<Map<String, Object>> rows) {
        StringBuilder builder = new StringBuilder();
        builder.append("REPORT: ").append(reportType).append('\n');
        builder.append("GENERATED: ").append(Instant.now()).append('\n');
        builder.append("ROWS: ").append(rows.size()).append("\n\n");
        for (Map<String, Object> row : rows) {
            row.forEach((key, value) -> builder.append(key).append(": ").append(value).append('\n'));
            builder.append('\n');
        }
        return builder.toString();
    }

    private String escapeCsv(String value) {
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private String normalizeFormat(String exportFormat) {
        return exportFormat == null || exportFormat.isBlank() ? "CSV" : exportFormat.trim().toUpperCase();
    }

    private String normalizeType(String reportType) {
        return reportType.trim().toUpperCase().replace('-', '_');
    }

    private long resolveCadenceSeconds(String cadence) {
        String normalized = cadence.trim().toUpperCase();
        return switch (normalized) {
            case "DAILY" -> 86_400;
            case "HOURLY" -> 3_600;
            case "WEEKLY" -> 604_800;
            default -> 86_400;
        };
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            row.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return row;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to serialize report state", exception);
        }
    }

    private List<Map<String, Object>> readRows(String rowsJson) {
        try {
            return objectMapper.readValue(rowsJson, new TypeReference<>() { });
        } catch (Exception exception) {
            return Collections.emptyList();
        }
    }

    private ReportFilter readFilter(String filterJson) {
        try {
            Map<String, String> payload = objectMapper.readValue(filterJson, new TypeReference<>() { });
            return ReportFilter.from(new ReportFilterRequest(
                    payload.get("ca"),
                    payload.get("profile"),
                    payload.get("tenant"),
                    payload.get("from"),
                    payload.get("to")
            ));
        } catch (Exception exception) {
            return ReportFilter.from(null);
        }
    }

    private record GeneratedReport(
            String reportId,
            String reportType,
            String exportFormat,
            Instant generatedAt,
            List<Map<String, Object>> rows,
            byte[] content
    ) {
    }

    private record ScheduledReport(
            String scheduleId,
            String scheduleName,
            String reportType,
            String exportFormat,
            ReportFilter filter,
            String cadence,
            Instant createdAt,
            Instant nextRunAt
    ) {
    }

    private record ReportFilter(
            String ca,
            String profile,
            String tenant,
            Instant from,
            Instant to
    ) {
        static ReportFilter from(ReportFilterRequest request) {
            if (request == null) {
                return new ReportFilter(null, null, null, null, null);
            }
            return new ReportFilter(blankToNull(request.ca()), blankToNull(request.profile()), blankToNull(request.tenant()), parseInstant(request.from()), parseInstant(request.to()));
        }

        boolean matches(Map<String, Object> row) {
            if (ca != null && !String.valueOf(row.getOrDefault("ca", "")).contains(ca)) {
                return false;
            }
            if (profile != null && !String.valueOf(row.getOrDefault("profile", "")).contains(profile)) {
                return false;
            }
            if (tenant != null && !String.valueOf(row.getOrDefault("tenant", "")).contains(tenant)) {
                return false;
            }
            Object timestampValue = row.get("timestamp");
            Instant timestamp = timestampValue instanceof Instant instant ? instant : parseInstant(String.valueOf(timestampValue));
            if (from != null && timestamp != null && timestamp.isBefore(from)) {
                return false;
            }
            if (to != null && timestamp != null && timestamp.isAfter(to)) {
                return false;
            }
            return true;
        }

        List<String> appliedFilters() {
            List<String> filters = new ArrayList<>();
            if (ca != null) {
                filters.add("ca=" + ca);
            }
            if (profile != null) {
                filters.add("profile=" + profile);
            }
            if (tenant != null) {
                filters.add("tenant=" + tenant);
            }
            if (from != null) {
                filters.add("from=" + from);
            }
            if (to != null) {
                filters.add("to=" + to);
            }
            return filters;
        }

        private static String blankToNull(String value) {
            return value == null || value.isBlank() ? null : value;
        }

        private static Instant parseInstant(String value) {
            if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
                return null;
            }
            if (value.length() == 10) {
                return LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC);
            }
            return Instant.parse(value);
        }
    }
}
