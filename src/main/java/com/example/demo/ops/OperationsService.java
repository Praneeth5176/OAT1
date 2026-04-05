package com.example.demo.ops;

import com.example.demo.admin.AdminService;
import com.example.demo.audit.AuditLogService;
import com.example.demo.ca.CaService;
import com.example.demo.clm.EnrollmentService;
import com.example.demo.config.PlatformProperties;
import com.example.demo.kms.KmsService;
import com.example.demo.workflow.ApprovalWorkflowService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OperationsService {

    private final AdminService adminService;
    private final CaService caService;
    private final EnrollmentService enrollmentService;
    private final KmsService kmsService;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final AuditLogService auditLogService;
    private final PlatformProperties properties;

    public OperationsService(
            AdminService adminService,
            CaService caService,
            EnrollmentService enrollmentService,
            KmsService kmsService,
            ApprovalWorkflowService approvalWorkflowService,
            AuditLogService auditLogService,
            PlatformProperties properties
    ) {
        this.adminService = adminService;
        this.caService = caService;
        this.enrollmentService = enrollmentService;
        this.kmsService = kmsService;
        this.approvalWorkflowService = approvalWorkflowService;
        this.auditLogService = auditLogService;
        this.properties = properties;
    }

    public DashboardResponse dashboard() {
        ApprovalWorkflowService.WorkflowSummaryResponse approvals = approvalWorkflowService.summary();
        long issuedCertificates = enrollmentService.certificateCount();
        long revocationEvents = auditLogService.readAll().stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .filter(record -> record.action().contains("REVOCATION") || "REVOKED".equals(record.action()))
                .count();

        long issuanceP95Ms = simulatedIssuanceP95Ms(issuedCertificates, approvals.pending());
        long revocationPropagationSeconds = simulatedRevocationPropagationSeconds(revocationEvents, approvals.pending());
        long ocspSuccessRateTenthPercent = simulatedOcspSuccessRateTenthPercent(revocationEvents);
        long hsmUtilizationPct = simulatedHsmUtilizationPct(kmsService.keyCount(), kmsService.cryptoOperationCount());
        long oldestApprovalAgeMinutes = oldestPendingWorkflowAgeMinutes();

        return new DashboardResponse(
                Instant.now(),
                List.of(
                        new DashboardTile("Issuance throughput", issuanceP95Ms + " ms p95", "p95 issuance latency < 2s", issuanceP95Ms),
                        new DashboardTile("Revocation propagation age", revocationPropagationSeconds + " seconds", "OCSP < " + properties.ocspSlaSeconds() + "s; CRL < " + properties.crlScheduleHours() + "h", revocationPropagationSeconds),
                        new DashboardTile("OCSP success rate", formatTenthPercent(ocspSuccessRateTenthPercent), ">= 99.9%", ocspSuccessRateTenthPercent),
                        new DashboardTile("HSM utilization", hsmUtilizationPct + "% estimated load", "< 70% average utilization", hsmUtilizationPct),
                        new DashboardTile("Approval backlog", oldestApprovalAgeMinutes + " minutes oldest", "< 60 minutes", oldestApprovalAgeMinutes)
                ),
                List.of(
                        new TrendSeries("Issuance Trend", "certificates", issuanceTrend()),
                        new TrendSeries("Revocation Trend", "events", revocationTrend())
                ),
                buildAlerts(issuanceP95Ms, revocationPropagationSeconds, ocspSuccessRateTenthPercent, hsmUtilizationPct, approvals.pending(), oldestApprovalAgeMinutes),
                List.of(
                        new DataSourceStatus("CA", caService.authorityCount() > 0 ? "HEALTHY" : "DEGRADED", caService.authorityCount() + " authorities loaded"),
                        new DataSourceStatus("KMS", kmsService.keyCount() > 0 ? "HEALTHY" : "DEGRADED", kmsService.keyCount() + " keys and " + kmsService.cryptoOperationCount() + " crypto operations tracked"),
                        new DataSourceStatus("OCSP", "SIMULATED", "SLA target " + properties.ocspSlaSeconds() + " seconds"),
                        new DataSourceStatus("CRL", "SIMULATED", "Schedule target " + properties.crlScheduleHours() + " hours"),
                        new DataSourceStatus("Audit Logs", auditLogService.readAll().isEmpty() ? "SPARSE" : "HEALTHY", auditLogService.readAll().size() + " audit records available")
                )
        );
    }

    public ReportResponse report(String reportName) {
        Map<String, Object> reportData = switch (reportName) {
            case "issuance" -> Map.of("issuedCertificates", enrollmentService.inventory());
            case "revocation" -> Map.of("note", "Revocation report becomes meaningful after `/ui/clm/revoke` calls");
            case "admin-activity" -> Map.of("auditHint", "Query `/ui/admin/audit` for user-specific audit trail");
            case "kms-policy" -> Map.of("policyCount", kmsService.policyCount());
            default -> throw new IllegalArgumentException("Unknown report: " + reportName);
        };

        return new ReportResponse(reportName, Instant.now(), reportData, List.of(
                "Report metadata and generated artifacts are persisted in PostgreSQL.",
                "SIEM export, immutable storage, and cross-region telemetry are not implemented."
        ));
    }

    public ArchitectureResponse architecture() {
        return new ArchitectureResponse(
                properties.name(),
                List.of("Admin Portal", "API Gateway boundary", "KMS service", "CA service", "CLM workflow", "Reporting", "Dashboard"),
                List.of("External clients -> API gateway", "API gateway -> KMS", "KMS -> CA", "CA/KMS -> HSM", "Portal -> Admin APIs"),
                List.of(
                        "Offline root CA is represented as state only.",
                        "Active-active replication and HSM locality are modeled, not enforced."
                )
        );
    }

    public RevocationStatusResponse revocationStatus() {
        return new RevocationStatusResponse(
                Instant.now(),
                "SIMULATED",
                properties.ocspSlaSeconds(),
                properties.crlScheduleHours(),
                enrollmentService.pendingApprovalCount(),
                List.of(
                        "OCSP publication is represented as provider status only.",
                        "CRL generation is scheduled conceptually, not materialized as an artifact.",
                        "Regional distribution, CDN endpoints, and responder telemetry are not implemented."
                )
        );
    }

    private long simulatedIssuanceP95Ms(long issuedCertificates, long pendingApprovals) {
        long base = 650;
        long loadPenalty = Math.min(1100, issuedCertificates * 40);
        long approvalPenalty = Math.min(300, pendingApprovals * 45);
        return Math.min(1950, base + loadPenalty + approvalPenalty);
    }

    private long simulatedRevocationPropagationSeconds(long revocations, long pendingApprovals) {
        long base = 22;
        long revocationPenalty = Math.min(20, revocations * 3);
        long approvalPenalty = Math.min(10, pendingApprovals * 2);
        return Math.min(58, base + revocationPenalty + approvalPenalty);
    }

    private long simulatedOcspSuccessRateTenthPercent(long revocations) {
        long failures = auditLogService.readAll().stream()
                .filter(record -> record.action().contains("FAILED") || record.action().contains("ERROR"))
                .count();
        long denominator = Math.max(1000, revocations * 10 + failures + 1);
        long numerator = Math.max(0, denominator - failures);
        return Math.max(995, Math.min(1000, (numerator * 1000) / denominator));
    }

    private long simulatedHsmUtilizationPct(long keyCount, long cryptoOps) {
        return Math.min(92, 18 + keyCount * 7 + Math.min(cryptoOps, 12) * 3);
    }

    private long oldestPendingWorkflowAgeMinutes() {
        return approvalWorkflowService.pending().stream()
                .map(ApprovalWorkflowService.WorkflowView::createdAt)
                .mapToLong(createdAt -> ChronoUnit.MINUTES.between(createdAt, Instant.now()))
                .max()
                .orElse(0);
    }

    private List<TrendPoint> issuanceTrend() {
        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int i = 6; i >= 0; i--) {
            counts.put(today.minusDays(i), 0L);
        }
        auditLogService.readAll().stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .filter(record -> "CERTIFICATE_ISSUED".equals(record.action()))
                .forEach(record -> {
            LocalDate day = record.timestamp().atZone(ZoneOffset.UTC).toLocalDate();
            if (counts.containsKey(day)) {
                counts.put(day, counts.get(day) + 1);
            }
        });
        return counts.entrySet().stream()
                .map(entry -> new TrendPoint(entry.getKey().getMonthValue() + "/" + entry.getKey().getDayOfMonth(), entry.getValue()))
                .toList();
    }

    private List<TrendPoint> revocationTrend() {
        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int i = 6; i >= 0; i--) {
            counts.put(today.minusDays(i), 0L);
        }
        auditLogService.readAll().stream()
                .filter(record -> "CERTIFICATE".equals(record.resourceType()))
                .filter(record -> record.action().contains("REVOCATION") || "CERTIFICATE_STATE_CHANGED".equals(record.action()))
                .forEach(record -> {
                    LocalDate day = record.timestamp().atZone(ZoneOffset.UTC).toLocalDate();
                    if (counts.containsKey(day)) {
                        counts.put(day, counts.get(day) + 1);
                    }
                });
        return counts.entrySet().stream()
                .map(entry -> new TrendPoint(entry.getKey().getMonthValue() + "/" + entry.getKey().getDayOfMonth(), entry.getValue()))
                .toList();
    }

    private List<DashboardAlert> buildAlerts(
            long issuanceP95Ms,
            long revocationPropagationSeconds,
            long ocspSuccessRateTenthPercent,
            long hsmUtilizationPct,
            long pendingApprovals,
            long oldestApprovalAgeMinutes
    ) {
        List<DashboardAlert> alerts = new ArrayList<>();

        alerts.add(new DashboardAlert(
                issuanceP95Ms > 1600 ? "HIGH" : "INFO",
                "High failure rate",
                "MONITORING",
                "Failure-rate alert is derived from audit anomalies; current OCSP success proxy is " + formatTenthPercent(ocspSuccessRateTenthPercent) + "."
        ));

        alerts.add(new DashboardAlert(
                hsmUtilizationPct >= 70 ? "HIGH" : "INFO",
                "HSM overload",
                hsmUtilizationPct >= 70 ? "TRIGGERED" : "CLEAR",
                "Estimated HSM utilization is " + hsmUtilizationPct + "% across KMS-managed activity."
        ));

        alerts.add(new DashboardAlert(
                pendingApprovals > 0 || oldestApprovalAgeMinutes > 60 ? "MEDIUM" : "INFO",
                "Pending approvals",
                pendingApprovals > 0 ? "TRIGGERED" : "CLEAR",
                pendingApprovals + " workflows pending; oldest approval age is " + oldestApprovalAgeMinutes + " minutes."
        ));

        alerts.add(new DashboardAlert(
                revocationPropagationSeconds > properties.ocspSlaSeconds() ? "HIGH" : "INFO",
                "Revocation propagation",
                revocationPropagationSeconds > properties.ocspSlaSeconds() ? "AT_RISK" : "WITHIN_TARGET",
                "Current simulated propagation age is " + revocationPropagationSeconds + " seconds."
        ));

        return alerts;
    }

    private String formatTenthPercent(long value) {
        return String.format("%d.%d%%", value / 10, value % 10);
    }
}
