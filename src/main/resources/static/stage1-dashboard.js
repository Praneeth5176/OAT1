Portal.requireSession(true);

const ROUTES = [
    { title: "Admin", href: "/admin/", note: "Users, tenants, and audit controls", roles: ["PKI_ADMIN", "SECURITY_OFFICER"] },
    { title: "CA & Profiles", href: "/ca/", note: "Authorities, chains, and certificate profiles" },
    { title: "Enrollment & CLM", href: "/clm/", note: "Requests, issuance, renewal, revocation" },
    { title: "KMS", href: "/kms/", note: "Policies, keys, and crypto operations" },
    { title: "Approvals", href: "/approvals/", note: "Pending dual-control workflows" },
    { title: "Reports", href: "/reports/", note: "Generated exports and schedules" }
];

const EMPTY_ADMIN = {
    totalUsers: 0,
    activeUsers: 0,
    totalTenants: 0,
    auditEvents: 0,
    auditChainEvents: 0,
    privilegedUsers: 0,
    mfaRequiredUsers: 0,
    disabledUsers: 0
};

const EMPTY_CLM = {
    totalRequests: 0,
    pendingRequests: 0,
    issuedRequests: 0,
    totalCertificates: 0,
    activeCertificates: 0,
    revokedCertificates: 0,
    nonActiveCertificates: 0
};

const EMPTY_KMS = {
    totalKeys: 0,
    activeKeys: 0,
    disabledKeys: 0,
    deletionScheduledKeys: 0,
    pendingApprovalActions: 0,
    activePolicies: 0,
    draftPolicies: 0,
    cryptoOperations: 0,
    exportableKeys: 0,
    staleKeys: 0
};

const EMPTY_APPROVALS = {
    totalWorkflows: 0,
    pending: 0,
    approved: 0,
    rejected: 0,
    overdue: 0,
    caWorkflows: 0,
    certificateWorkflows: 0,
    kmsKeyWorkflows: 0,
    kmsPolicyWorkflows: 0,
    bulkOperationWorkflows: 0
};

function formatCount(value) {
    return new Intl.NumberFormat().format(value || 0);
}

function formatDate(value, fallback = "Not available yet") {
    return value ? new Date(value).toLocaleString() : fallback;
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

async function fetchJson(path, fallback) {
    try {
        return await Portal.api(path);
    } catch (error) {
        console.error(`Dashboard request failed for ${path}`, error);
        return fallback;
    }
}

function renderSummaryCards(cards) {
    const target = document.getElementById("summary-cards");
    if (!target) return;
    target.innerHTML = cards.map(card => `
        <article class="stat-card">
            <p class="eyebrow">${escapeHtml(card.label)}</p>
            <h3>${escapeHtml(card.value)}</h3>
            <p class="muted compact">${escapeHtml(card.note)}</p>
        </article>
    `).join("");
}

function renderRows(targetId, rows, emptyText = "No data available.") {
    const target = document.getElementById(targetId);
    if (!target) return;
    if (!rows || rows.length === 0) {
        target.innerHTML = `<div class="empty">${escapeHtml(emptyText)}</div>`;
        return;
    }
    target.innerHTML = rows.map(row => `
        <div class="signal-row">
            <div>
                <strong>${escapeHtml(row.label)}</strong>
                <div class="muted compact">${escapeHtml(row.note || "")}</div>
            </div>
            <div>${typeof row.value === "string" && row.value.startsWith("<span") ? row.value : escapeHtml(row.value)}</div>
        </div>
    `).join("");
}

function renderActivity(records) {
    const target = document.getElementById("recent-activity");
    if (!target) return;
    if (!records || records.length === 0) {
        target.innerHTML = '<div class="empty">No recent activity recorded.</div>';
        return;
    }
    target.innerHTML = records.map(record => `
        <article class="mini-card">
            <div class="panel-header">
                <div>
                    <p class="eyebrow">${escapeHtml(record.resourceType || "Audit")}</p>
                    <h3>${escapeHtml(record.action || "Event")}</h3>
                </div>
                ${Portal.badge(record.resourceType || "EVENT")}
            </div>
            <p class="muted compact">${escapeHtml(record.actor || "SYSTEM")} · ${escapeHtml(record.resourceId || "no resource id")}</p>
            <p class="compact">${escapeHtml(record.details || "No additional details")}</p>
            <p class="muted compact">${escapeHtml(formatDate(record.timestamp))}</p>
        </article>
    `).join("");
}

function renderQuickLinks() {
    const target = document.getElementById("quick-links");
    if (!target) return;
    const visibleRoutes = ROUTES.filter(route => !route.roles || Portal.hasRole(route.roles));
    target.innerHTML = visibleRoutes.map(route => `
        <article class="mini-card">
            <p class="eyebrow">${escapeHtml(route.title)}</p>
            <h3>${escapeHtml(route.note)}</h3>
            <a class="secondary" href="${route.href}">Open module</a>
        </article>
    `).join("");
}

function buildSummaryCards(admin, clm, kms, approvals, generatedReports, scheduledReports) {
    return [
        {
            label: "Platform Counts",
            value: `${formatCount(admin.totalUsers)} users / ${formatCount(admin.totalTenants)} tenants`,
            note: `${formatCount(admin.activeUsers)} active users and ${formatCount(admin.privilegedUsers)} privileged accounts`
        },
        {
            label: "Pending Approvals",
            value: formatCount(approvals.pending),
            note: `${formatCount(approvals.overdue)} overdue workflows awaiting action`
        },
        {
            label: "Issued Certificates",
            value: formatCount(clm.totalCertificates),
            note: `${formatCount(clm.activeCertificates)} active and ${formatCount(clm.revokedCertificates)} revoked`
        },
        {
            label: "Keys and Policies",
            value: `${formatCount(kms.totalKeys)} keys / ${formatCount(kms.activePolicies)} active policies`,
            note: `${formatCount(kms.pendingApprovalActions)} sensitive KMS actions still pending`
        },
        {
            label: "Recent Activity",
            value: formatCount(admin.auditChainEvents),
            note: `${formatCount(admin.auditEvents)} admin audit entries chained in the ledger`
        },
        {
            label: "Report Status",
            value: `${formatCount(generatedReports.length)} generated / ${formatCount(scheduledReports.length)} scheduled`,
            note: "Exports and schedules available from the reporting module"
        }
    ];
}

function buildSystemSnapshot(admin, clm, kms, approvals, generatedReports, scheduledReports) {
    return [
        { label: "Users", value: `${formatCount(admin.activeUsers)} active of ${formatCount(admin.totalUsers)}` },
        { label: "Tenants", value: formatCount(admin.totalTenants) },
        { label: "MFA Coverage", value: `${formatCount(admin.mfaRequiredUsers)} enforced` },
        { label: "Privileged Accounts", value: formatCount(admin.privilegedUsers) },
        { label: "Approval Queue", value: `${formatCount(approvals.pending)} pending / ${formatCount(approvals.overdue)} overdue` },
        { label: "Certificates", value: `${formatCount(clm.activeCertificates)} active / ${formatCount(clm.totalCertificates)} total` },
        { label: "KMS", value: `${formatCount(kms.activeKeys)} active keys / ${formatCount(kms.activePolicies)} active policies` },
        { label: "Reports", value: `${formatCount(generatedReports.length)} generated / ${formatCount(scheduledReports.length)} scheduled` }
    ];
}

function buildApprovalRows(approvals) {
    return [
        { label: "Pending workflows", value: Portal.badge(`${approvals.pending} pending`), note: "Current approval queue needing attention" },
        { label: "Overdue workflows", value: formatCount(approvals.overdue), note: "Pending items already past SLA" },
        { label: "Certificate approvals", value: formatCount(approvals.certificateWorkflows), note: "Issuance, revocation, renewal, or rekey flows" },
        { label: "KMS approvals", value: formatCount(approvals.kmsKeyWorkflows + approvals.kmsPolicyWorkflows), note: "Combined key and policy change workflows" },
        { label: "CA and bulk approvals", value: formatCount(approvals.caWorkflows + approvals.bulkOperationWorkflows), note: "Authority and bulk operation workflows" }
    ];
}

function buildCertificateRows(clm) {
    return [
        { label: "Enrollment requests", value: formatCount(clm.totalRequests), note: `${formatCount(clm.pendingRequests)} requests still waiting` },
        { label: "Issued requests", value: formatCount(clm.issuedRequests), note: "Requests that produced certificates" },
        { label: "Active certificates", value: Portal.badge(`${clm.activeCertificates} active`), note: "Certificates currently in service" },
        { label: "Non-active certificates", value: formatCount(clm.nonActiveCertificates), note: `${formatCount(clm.revokedCertificates)} of them are revoked` }
    ];
}

function buildKmsRows(kms) {
    return [
        { label: "Total keys", value: formatCount(kms.totalKeys), note: `${formatCount(kms.activeKeys)} active and ${formatCount(kms.disabledKeys)} disabled` },
        { label: "Policy coverage", value: `${formatCount(kms.activePolicies)} active / ${formatCount(kms.draftPolicies)} draft`, note: "Current KMS policy footprint" },
        { label: "Crypto operations", value: formatCount(kms.cryptoOperations), note: `${formatCount(kms.exportableKeys)} exportable keys and ${formatCount(kms.staleKeys)} stale keys` },
        { label: "Deletion scheduled", value: formatCount(kms.deletionScheduledKeys), note: "Keys queued for controlled removal" }
    ];
}

function buildReportRows(generatedReports, scheduledReports) {
    const latestGenerated = generatedReports
        .slice()
        .sort((left, right) => new Date(right.generatedAt || 0) - new Date(left.generatedAt || 0))[0];
    const nextScheduled = scheduledReports
        .slice()
        .sort((left, right) => new Date(left.nextRunAt || Number.MAX_SAFE_INTEGER) - new Date(right.nextRunAt || Number.MAX_SAFE_INTEGER))[0];

    return [
        { label: "Generated reports", value: formatCount(generatedReports.length), note: "Exports available for download" },
        { label: "Scheduled reports", value: formatCount(scheduledReports.length), note: "Recurring report definitions saved" },
        { label: "Latest generated", value: latestGenerated?.reportType || "-", note: formatDate(latestGenerated?.generatedAt) },
        { label: "Next scheduled run", value: nextScheduled?.scheduleName || "-", note: formatDate(nextScheduled?.nextRunAt) }
    ];
}

function buildWorkloadRows(clm, kms, approvals, generatedReports, scheduledReports) {
    return [
        { label: "Certificate operations", value: formatCount(clm.totalRequests + clm.totalCertificates), note: "Requests and issued certificate inventory combined" },
        { label: "Approval-controlled work", value: formatCount(approvals.totalWorkflows), note: `${formatCount(approvals.approved)} approved and ${formatCount(approvals.rejected)} rejected so far` },
        { label: "KMS change surface", value: formatCount(kms.totalKeys + kms.activePolicies + kms.draftPolicies), note: "Keys plus policy set under management" },
        { label: "Reporting activity", value: formatCount(generatedReports.length + scheduledReports.length), note: "Saved exports and schedules across the portal" }
    ];
}

async function loadDashboard() {
    const [
        admin,
        clm,
        kms,
        approvals,
        generatedReports,
        scheduledReports,
        auditChain
    ] = await Promise.all([
        fetchJson("/ui/admin/summary", EMPTY_ADMIN),
        fetchJson("/ui/clm/summary", EMPTY_CLM),
        fetchJson("/ui/kms/summary", EMPTY_KMS),
        fetchJson("/ui/approval-workflows/summary", EMPTY_APPROVALS),
        fetchJson("/ui/reports/generated", []),
        fetchJson("/ui/reports/schedules", []),
        fetchJson("/ui/admin/audit-chain", [])
    ]);

    renderSummaryCards(buildSummaryCards(admin, clm, kms, approvals, generatedReports, scheduledReports));
    Portal.renderKeyValue("system-snapshot", buildSystemSnapshot(admin, clm, kms, approvals, generatedReports, scheduledReports));
    renderActivity(auditChain.slice().reverse().slice(0, 6));
    renderRows("approval-summary", buildApprovalRows(approvals), "No workflow summary available.");
    renderRows("certificate-summary", buildCertificateRows(clm), "No certificate data available.");
    renderRows("kms-summary", buildKmsRows(kms), "No KMS data available.");
    renderRows("workload-summary", buildWorkloadRows(clm, kms, approvals, generatedReports, scheduledReports), "No workload data available.");
    renderRows("report-summary", buildReportRows(generatedReports, scheduledReports), "No report data available.");
    renderQuickLinks();
}

document.getElementById("refresh-dashboard").addEventListener("click", () => {
    loadDashboard()
        .then(() => Portal.toast("Dashboard refreshed", "success"))
        .catch(error => Portal.toast(error.message, "error"));
});

loadDashboard().catch(error => Portal.toast(error.message, "error"));
