Portal.requireSession(false);

let workflowRows = [];
let selectedWorkflowId = null;

function renderSummary(data) {
    document.getElementById("approval-summary").innerHTML = [
        ["Total Workflows", data.totalWorkflows],
        ["Pending", data.pending],
        ["Approved", data.approved],
        ["Rejected", data.rejected],
        ["Overdue", data.overdue],
        ["CA", data.caWorkflows],
        ["Certificates", data.certificateWorkflows],
        ["KMS Keys", data.kmsKeyWorkflows],
        ["KMS Policies", data.kmsPolicyWorkflows]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

function resourceLink(row) {
    if (row.resourceType === "CA") return `/ca/`;
    if (row.resourceType === "CERTIFICATE") return `/clm/`;
    if (row.resourceType === "KMS_KEY" || row.resourceType === "KMS_POLICY") return `/kms/`;
    return "/dashboard/";
}

function renderWorkflowDetail(row) {
    selectedWorkflowId = row?.workflowId || null;
    Portal.renderKeyValue("workflow-detail", [
        { label: "Workflow ID", value: row?.workflowId },
        { label: "Resource Type", value: row?.resourceType },
        { label: "Resource ID", value: row?.resourceId },
        { label: "Operation", value: row?.operation },
        { label: "Status", value: row?.status ? Portal.badge(row.status) : "-" },
        { label: "Required Approvals", value: row?.requiredApprovals },
        { label: "Received", value: row?.approvalsReceived },
        { label: "Created", value: row?.createdAt || "-" },
        { label: "SLA", value: row?.slaAt || "-" },
        { label: "Completed", value: row?.completedAt || "-" },
        { label: "Rejected By", value: row?.rejectedBy || "-" },
        { label: "Rejection Reason", value: row?.rejectionReason || "-" }
    ]);

    document.getElementById("workflow-links").innerHTML = row ? `
        <a class="secondary" href="${resourceLink(row)}">Open Related Module</a>
        <a class="secondary" href="/reports/">Open Reports</a>
    ` : "";

    document.getElementById("workflow-progress").innerHTML = row ? [
        ["Approval Progress", `${row.approvalsReceived}/${row.requiredApprovals}`],
        ["Allowed Roles", row.approverRoles.join(", ")],
        ["SLA State", row.status === "PENDING" && row.slaAt && new Date(row.slaAt) < new Date() ? "Overdue" : "Within SLA"],
        ["Final State", row.status]
    ].map(([label, value]) => `
        <div class="signal-row">
            <strong>${label}</strong>
            <span>${value}</span>
        </div>
    `).join("") : '<div class="empty">Select a workflow to inspect approval state.</div>';

    if (row?.workflowId) {
        document.querySelector('#approve-form input[name="workflowId"]').value = row.workflowId;
        document.querySelector('#reject-form input[name="workflowId"]').value = row.workflowId;
    }
}

function renderWorkflowTable(rows) {
    Portal.renderTable("workflow-table", [
        { label: "Workflow", key: "workflowId" },
        { label: "Resource", render: row => `${row.resourceType}<div class="muted compact">${row.resourceId}</div>` },
        { label: "Operation", key: "operation" },
        { label: "Progress", render: row => `${row.approvalsReceived}/${row.requiredApprovals}` },
        { label: "Roles", render: row => row.approverRoles.map(role => `<span class="role-pill">${role}</span>`).join(" ") },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "SLA", render: row => row.status === "PENDING" && row.slaAt && new Date(row.slaAt) < new Date() ? Portal.badge("OVERDUE") : (row.slaAt || "-") },
        { label: "Inspect", render: row => `<button class="secondary" data-workflow="${row.workflowId}">Inspect</button>` }
    ], rows, "No workflows match the current filters.");

    document.querySelectorAll("[data-workflow]").forEach(button => {
        button.addEventListener("click", () => {
            inspectWorkflow(button.dataset.workflow)
                .then(() => Portal.toast(`Loaded ${button.dataset.workflow}`, "info"))
                .catch(error => Portal.toast(error.message, "error"));
        });
    });
}

function renderApprovalActors(row) {
    Portal.renderTable("approval-actors-table", [
        { label: "Approver", key: "approver" },
        { label: "Role", key: "role" },
        { label: "Approved At", key: "approvedAt" },
        { label: "Comment", render: item => item.comment || "-" }
    ], row?.approvals || [], "No approvals recorded for this workflow.");
}

function renderHistory(rows) {
    const sortedRows = [...rows].sort((left, right) => new Date(right.timestamp || 0) - new Date(left.timestamp || 0));
    Portal.renderTable("approval-history-table", [
        { label: "Time", key: "timestamp" },
        { label: "Actor", key: "actor" },
        { label: "Action", key: "action" },
        { label: "Resource", render: item => `${item.resourceType}<div class="muted compact">${item.resourceId}</div>` },
        { label: "Details", key: "details" }
    ], sortedRows, "No audit history for the selected resource.");
}

async function inspectWorkflow(workflowId) {
    const workflow = await Portal.api(`/ui/approval-workflows/${workflowId}`);
    const history = workflow.resourceId
        ? await Portal.api(`/ui/admin/audit-chain?resourceId=${encodeURIComponent(workflow.resourceId)}`)
        : [];
    renderWorkflowDetail(workflow);
    renderApprovalActors(workflow);
    renderHistory(history);
}

async function loadSummary() {
    renderSummary(await Portal.api("/ui/approval-workflows/summary"));
}

async function loadWorkflows() {
    const status = document.getElementById("status-filter").value;
    const resourceType = document.getElementById("resource-filter").value;
    const params = new URLSearchParams();
    if (status) params.set("status", status);
    if (resourceType) params.set("resourceType", resourceType);
    workflowRows = await Portal.api(`/ui/approval-workflows${params.toString() ? `?${params}` : ""}`);
    applyWorkflowFilter();

    if (selectedWorkflowId && workflowRows.some(row => row.workflowId === selectedWorkflowId)) {
        await inspectWorkflow(selectedWorkflowId);
    } else if (workflowRows[0]) {
        await inspectWorkflow(workflowRows[0].workflowId);
    } else {
        renderWorkflowDetail(null);
        renderApprovalActors(null);
        renderHistory([]);
    }
}

function applyWorkflowFilter() {
    const query = document.getElementById("workflow-filter").value.toLowerCase();
    renderWorkflowTable(workflowRows.filter(row =>
        [row.workflowId, row.resourceId, row.resourceType, row.operation, row.status].some(value =>
            String(value || "").toLowerCase().includes(query)
        )
    ));
}

document.getElementById("approve-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api(`/ui/approval-workflows/${form.get("workflowId")}/approve`, {
            method: "POST",
            body: JSON.stringify({
                approver: form.get("approver"),
                role: form.get("role"),
                comment: form.get("comment")
            })
        });
        Portal.setCode("decision-output", result);
        Portal.toast("Workflow approved", "success");
        await Promise.all([loadSummary(), loadWorkflows()]);
        await inspectWorkflow(result.workflowId);
    } catch (error) {
        Portal.setCode("decision-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("reject-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api(`/ui/approval-workflows/${form.get("workflowId")}/reject`, {
            method: "POST",
            body: JSON.stringify({
                approver: form.get("approver"),
                role: form.get("role"),
                reason: form.get("reason"),
                comment: form.get("comment")
            })
        });
        Portal.setCode("decision-output", result);
        Portal.toast("Workflow rejected", "success");
        await Promise.all([loadSummary(), loadWorkflows()]);
        await inspectWorkflow(result.workflowId);
    } catch (error) {
        Portal.setCode("decision-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("status-filter").addEventListener("change", () => loadWorkflows().catch(error => Portal.toast(error.message, "error")));
document.getElementById("resource-filter").addEventListener("change", () => loadWorkflows().catch(error => Portal.toast(error.message, "error")));
document.getElementById("workflow-filter").addEventListener("input", applyWorkflowFilter);
document.getElementById("refresh-workflows").addEventListener("click", () => Promise.all([loadSummary(), loadWorkflows()]).catch(error => Portal.toast(error.message, "error")));

Promise.all([loadSummary(), loadWorkflows()])
    .catch(error => Portal.toast(error.message, "error"));
