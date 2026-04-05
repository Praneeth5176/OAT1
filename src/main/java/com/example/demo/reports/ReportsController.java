package com.example.demo.reports;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/ui/reports")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @PostMapping("/run")
    public ReportRunResponse run(@Valid @RequestBody ReportRunRequest request) {
        return reportsService.run(request);
    }

    @PostMapping("/schedule")
    public ReportScheduleResponse schedule(@Valid @RequestBody ReportScheduleRequest request) {
        return reportsService.schedule(request);
    }

    @GetMapping("/generated")
    public List<GeneratedReportSummaryResponse> generated() {
        return reportsService.generatedReports();
    }

    @GetMapping("/schedules")
    public List<ScheduledReportSummaryResponse> schedules() {
        return reportsService.scheduledReports();
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable String id) {
        ReportDownload download = reportsService.download(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(download.filename(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(download.contentType()))
                .body(download.content());
    }
}

record ReportRunRequest(
        @NotBlank String reportType,
        ReportFilterRequest filters,
        String exportFormat
) {
}

record ReportScheduleRequest(
        @NotBlank String reportType,
        ReportFilterRequest filters,
        String exportFormat,
        @NotBlank String scheduleName,
        @NotBlank String cadence
) {
}

record ReportFilterRequest(
        String ca,
        String profile,
        String tenant,
        String from,
        String to
) {
}

record ReportRunResponse(
        String reportId,
        String reportType,
        String exportFormat,
        Instant generatedAt,
        int rowCount,
        List<String> appliedFilters,
        String downloadPath
) {
}

record ReportScheduleResponse(
        String scheduleId,
        String scheduleName,
        String reportType,
        String cadence,
        String exportFormat,
        Instant createdAt,
        Instant nextRunAt
) {
}

record GeneratedReportSummaryResponse(
        String reportId,
        String reportType,
        String exportFormat,
        Instant generatedAt,
        int rowCount,
        String downloadPath
) {
}

record ScheduledReportSummaryResponse(
        String scheduleId,
        String scheduleName,
        String reportType,
        String exportFormat,
        String cadence,
        List<String> appliedFilters,
        Instant createdAt,
        Instant nextRunAt
) {
}

record ReportDownload(
        String filename,
        String contentType,
        byte[] content
) {
}
