package com.example.demo.ops;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class OperationsController {

    private final OperationsService operationsService;

    public OperationsController(OperationsService operationsService) {
        this.operationsService = operationsService;
    }

    @GetMapping("/ui/dashboard")
    public DashboardResponse dashboard() {
        return operationsService.dashboard();
    }

    @GetMapping("/ui/reports/{reportName}")
    public ReportResponse report(@PathVariable String reportName) {
        return operationsService.report(reportName);
    }

    @GetMapping("/ui/architecture")
    public ArchitectureResponse architecture() {
        return operationsService.architecture();
    }

    @GetMapping("/ui/revocation/status")
    public RevocationStatusResponse revocationStatus() {
        return operationsService.revocationStatus();
    }
}

record DashboardResponse(
        Instant generatedAt,
        List<DashboardTile> tiles,
        List<TrendSeries> trends,
        List<DashboardAlert> alerts,
        List<DataSourceStatus> dataSources
) {
}

record DashboardTile(String title, String currentState, String target, long value) {
}

record TrendSeries(String title, String unit, List<TrendPoint> points) {
}

record TrendPoint(String label, long value) {
}

record DashboardAlert(String severity, String title, String status, String detail) {
}

record DataSourceStatus(String source, String status, String detail) {
}

record ReportResponse(String reportName, Instant generatedAt, Map<String, Object> data, List<String> limitations) {
}

record ArchitectureResponse(String project, List<String> modules, List<String> trustBoundaries, List<String> gaps) {
}

record RevocationStatusResponse(
        Instant generatedAt,
        String mode,
        int ocspSlaSeconds,
        int crlScheduleHours,
        long pendingApprovalCount,
        List<String> limitations
) {
}
