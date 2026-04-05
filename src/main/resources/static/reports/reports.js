Portal.requireSession(false);

function renderSummary({ dashboard, approvals, revocation, generated, schedules }) {
    document.getElementById("report-summary").innerHTML = [
        ["Dashboard Tiles", dashboard.tiles.length],
        ["Pending Approvals", approvals.pending],
        ["Generated Reports", generated.length],
        ["Scheduled Reports", schedules.length],
        ["Revocation Pending", revocation.pendingApprovalCount],
        ["OCSP SLA", `${revocation.ocspSlaSeconds}s`],
        ["CRL Schedule", `${revocation.crlScheduleHours}h`]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

function renderDashboard(dashboard) {
    document.getElementById("dashboard-tiles").innerHTML = dashboard.tiles.map(tile => `
        <div class="bar-row">
            <div class="bar-head">
                <strong>${tile.title}</strong>
                <span>${tile.value}</span>
            </div>
            <div class="muted compact">${tile.currentState}</div>
            <div class="muted compact">Target: ${tile.target}</div>
        </div>
    `).join("");
}

function renderApprovalSignals(summary) {
    document.getElementById("approval-signals").innerHTML = [
        ["Pending", summary.pending],
        ["Approved", summary.approved],
        ["Rejected", summary.rejected],
        ["Overdue", summary.overdue],
        ["CA Workflows", summary.caWorkflows],
        ["Certificate Workflows", summary.certificateWorkflows],
        ["KMS Key Workflows", summary.kmsKeyWorkflows],
        ["KMS Policy Workflows", summary.kmsPolicyWorkflows]
    ].map(([label, value]) => `
        <div class="signal-row">
            <strong>${label}</strong>
            <span>${value}</span>
        </div>
    `).join("");
}

function renderRevocation(data) {
    Portal.renderKeyValue("revocation-panel", [
        { label: "Generated", value: data.generatedAt },
        { label: "Mode", value: Portal.badge(data.mode) },
        { label: "OCSP SLA", value: `${data.ocspSlaSeconds} seconds` },
        { label: "CRL Schedule", value: `${data.crlScheduleHours} hours` },
        { label: "Pending Approval Count", value: data.pendingApprovalCount },
        { label: "Limitations", value: data.limitations.join(" | ") }
    ]);
}

function renderArchitecture(data) {
    document.getElementById("architecture-panel").innerHTML = `
        <div class="signal-row"><strong>Project</strong><span>${data.project}</span></div>
        <div class="signal-row"><strong>Modules</strong><span>${data.modules.join(", ")}</span></div>
        <div class="signal-row"><strong>Trust Boundaries</strong><span>${data.trustBoundaries.join(" | ")}</span></div>
        <div class="signal-row"><strong>Known Gaps</strong><span>${data.gaps.join(" | ")}</span></div>
    `;
}

function renderGaps(rows) {
    document.getElementById("gap-list").innerHTML = rows.map(item => `
        <article class="mini-card">
            <p class="muted">${item}</p>
        </article>
    `).join("");
}

function renderWorkflowSnapshot(rows) {
    Portal.renderTable("workflow-report-table", [
        { label: "Workflow", key: "workflowId" },
        { label: "Resource", render: row => `${row.resourceType}<div class="muted compact">${row.resourceId}</div>` },
        { label: "Operation", key: "operation" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Progress", render: row => `${row.approvalsReceived}/${row.requiredApprovals}` },
        { label: "SLA", render: row => row.slaAt || "-" }
    ], rows, "No pending workflows.");
}

function renderGeneratedReports(rows) {
    Portal.renderTable("generated-report-table", [
        { label: "Report ID", key: "reportId" },
        { label: "Type", key: "reportType" },
        { label: "Format", render: row => Portal.badge(row.exportFormat) },
        { label: "Generated", key: "generatedAt" },
        { label: "Rows", key: "rowCount" },
        { label: "Download", render: row => `<a class="secondary" href="${row.downloadPath}">Download</a>` }
    ], rows, "No reports have been generated yet.");
}

function renderScheduledReports(rows) {
    Portal.renderTable("scheduled-report-table", [
        { label: "Schedule ID", key: "scheduleId" },
        { label: "Name", key: "scheduleName" },
        { label: "Type", key: "reportType" },
        { label: "Format", render: row => Portal.badge(row.exportFormat) },
        { label: "Cadence", render: row => Portal.badge(row.cadence) },
        { label: "Filters", render: row => row.appliedFilters.length ? row.appliedFilters.join(", ") : "None" },
        { label: "Next Run", key: "nextRunAt" }
    ], rows, "No report schedules have been configured.");
}

function filtersPayload(form) {
    return {
        ca: form.get("ca") || null,
        profile: form.get("profile") || null,
        tenant: form.get("tenant") || null,
        from: form.get("from") || null,
        to: form.get("to") || null
    };
}

async function loadDashboard() {
    return Portal.api("/ui/dashboard");
}

async function loadApprovalSummary() {
    return Portal.api("/ui/approval-workflows/summary");
}

async function loadRevocation() {
    return Portal.api("/ui/revocation/status");
}

async function loadArchitecture() {
    return Portal.api("/ui/architecture");
}

async function loadGaps() {
    return Portal.api("/ui/implementation-gaps");
}

async function loadWorkflowSnapshot() {
    return Portal.api("/ui/approval-workflows/pending");
}

async function loadGeneratedReports() {
    const rows = await Portal.api("/ui/reports/generated");
    renderGeneratedReports(rows);
    return rows;
}

async function loadScheduledReports() {
    const rows = await Portal.api("/ui/reports/schedules");
    renderScheduledReports(rows);
    return rows;
}

async function refreshAll() {
    const [dashboard, approvals, revocation, architecture, gaps, workflows, generated, schedules] = await Promise.all([
        loadDashboard(),
        loadApprovalSummary(),
        loadRevocation(),
        loadArchitecture(),
        loadGaps(),
        loadWorkflowSnapshot(),
        loadGeneratedReports(),
        loadScheduledReports()
    ]);

    renderSummary({ dashboard, approvals, revocation, generated, schedules });
    renderDashboard(dashboard);
    renderApprovalSignals(approvals);
    renderRevocation(revocation);
    renderArchitecture(architecture);
    renderGaps(gaps);
    renderWorkflowSnapshot(workflows);
}

document.getElementById("report-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api("/ui/reports/run", {
            method: "POST",
            body: JSON.stringify({
                reportType: form.get("reportType"),
                exportFormat: form.get("exportFormat"),
                filters: filtersPayload(form)
            })
        });
        Portal.setCode("report-output", result);
        Portal.toast("Report generated", "success");
        await Promise.all([refreshAll(), loadGeneratedReports()]);
    } catch (error) {
        Portal.setCode("report-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("schedule-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api("/ui/reports/schedule", {
            method: "POST",
            body: JSON.stringify({
                scheduleName: form.get("scheduleName"),
                reportType: form.get("reportType"),
                exportFormat: form.get("exportFormat"),
                cadence: form.get("cadence"),
                filters: filtersPayload(form)
            })
        });
        Portal.setCode("schedule-output", result);
        Portal.toast("Report scheduled", "success");
        await Promise.all([refreshAll(), loadScheduledReports()]);
    } catch (error) {
        Portal.setCode("schedule-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("refresh-dashboard").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-approvals").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-revocation").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-architecture").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-gaps").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-workflow-report").addEventListener("click", () => refreshAll().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-generated").addEventListener("click", () => loadGeneratedReports().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-schedules").addEventListener("click", () => loadScheduledReports().catch(error => Portal.toast(error.message, "error")));

refreshAll().catch(error => Portal.toast(error.message, "error"));
