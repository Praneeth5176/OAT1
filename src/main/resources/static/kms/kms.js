Portal.requireSession(false);

let keyRows = [];
let policyRows = [];
let operationRows = [];
let workflowRows = [];
let selectedKeyId = null;

function parseJson(value, message, fallback) {
    if (!value || !String(value).trim()) return fallback;
    try {
        return JSON.parse(value);
    } catch {
        throw new Error(message);
    }
}

function csv(value) {
    return String(value || "").split(",").map(item => item.trim()).filter(Boolean);
}

function renderSummary(data) {
    document.getElementById("kms-summary").innerHTML = [
        ["Total Keys", data.totalKeys],
        ["Active Keys", data.activeKeys],
        ["Disabled Keys", data.disabledKeys],
        ["Delete Scheduled", data.deletionScheduledKeys],
        ["Pending Approvals", data.pendingApprovalActions],
        ["Active Policies", data.activePolicies],
        ["Draft Policies", data.draftPolicies],
        ["Crypto Ops", data.cryptoOperations],
        ["Exportable Keys", data.exportableKeys],
        ["Stale Keys", data.staleKeys]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

function renderKeyDetail(row) {
    selectedKeyId = row?.keyId || null;
    Portal.renderKeyValue("key-detail", [
        { label: "Key ID", value: row?.keyId },
        { label: "Alias", value: row?.alias },
        { label: "Tenant", value: row?.tenant },
        { label: "Owner App", value: row?.ownerApp },
        { label: "Environment", value: row?.environment },
        { label: "Region", value: row?.region },
        { label: "Algorithm", value: row?.algorithm },
        { label: "Purpose", value: row?.purpose },
        { label: "Version", value: row?.version },
        { label: "Status", value: row?.status ? Portal.badge(row.status) : "-" },
        { label: "Protection", value: row?.protection },
        { label: "Policy", value: row?.policyId || "Unbound" },
        { label: "Policy Status", value: row?.policyStatus ? Portal.badge(row.policyStatus) : "-" },
        { label: "Workflow", value: row?.workflowId || "None" },
        { label: "Rotation Due", value: row?.rotationDueAt || "-" },
        { label: "Deletion At", value: row?.deletionScheduledAt || "-" },
        { label: "Last Used", value: row?.lastUsedAt || "-" },
        { label: "Last Operation", value: row?.lastOperation || "-" }
    ]);

    document.getElementById("key-tags").innerHTML = Object.entries(row?.tags || {}).length
        ? Object.entries(row.tags).map(([key, value]) => `<span class="role-pill">${key}:${value}</span>`).join("")
        : '<span class="muted">No tags recorded for this key.</span>';

    const riskItems = [
        ["Exportability", row?.exportable ? "Exportable" : "Non-exportable"],
        ["Lifecycle", row?.deletionScheduledAt ? "Pending delete window" : "Live inventory entry"],
        ["Workflow", row?.workflowId ? "Sensitive change pending" : "No approval backlog"],
        ["Usage", row?.lastUsedAt ? "Recently referenced" : "No recent operation observed"]
    ];
    document.getElementById("key-signals").innerHTML = riskItems.map(([label, value]) => `
        <div class="signal-row">
            <strong>${label}</strong>
            <span>${value}</span>
        </div>
    `).join("");

    if (row?.keyId) {
        document.querySelector('#binding-form input[name="keyId"]').value = row.keyId;
        document.querySelector('#lifecycle-form input[name="keyId"]').value = row.keyId;
        document.querySelector('#crypto-form input[name="keyId"]').value = row.keyId;
    }
}

function renderKeys(rows) {
    Portal.renderTable("key-table", [
        { label: "Key ID", key: "keyId" },
        { label: "Alias", key: "alias" },
        { label: "Purpose", key: "purpose" },
        { label: "Algorithm", key: "algorithm" },
        { label: "Owner", key: "ownerApp" },
        { label: "Env", key: "environment" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Policy", render: row => row.policyId || "-" },
        { label: "Inspect", render: row => `<button class="secondary" data-key="${row.keyId}">Inspect</button>` }
    ], rows, "No KMS keys found.");

    document.querySelectorAll("[data-key]").forEach(button => {
        button.addEventListener("click", () => {
            inspectKey(button.dataset.key)
                .then(() => Portal.toast(`Loaded ${button.dataset.key}`, "info"))
                .catch(error => Portal.toast(error.message, "error"));
        });
    });
}

function renderPolicies(rows) {
    Portal.renderTable("policy-table", [
        { label: "Policy ID", key: "policyId" },
        { label: "Tenant", key: "tenant" },
        { label: "Version", key: "version" },
        { label: "Environment", key: "environment" },
        { label: "Owner App", key: "ownerApp" },
        { label: "Roles", render: row => row.allowedRoles.map(role => `<span class="role-pill">${role}</span>`).join(" ") },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Action", render: row => row.status === "ACTIVE" ? "Active" : `<button class="secondary" data-policy="${row.policyId}">Activate</button>` }
    ], rows, "No policies defined.");

    document.querySelectorAll("[data-policy]").forEach(button => {
        button.addEventListener("click", async () => {
            try {
                const result = await Portal.api(`/ui/kms/policies/${button.dataset.policy}/activate?approver=sec.ops`, { method: "POST" });
                Portal.setCode("policy-output", result);
                Portal.toast("Policy activated", "success");
                document.querySelector('#policy-activate-form input[name="policyId"]').value = button.dataset.policy;
                await Promise.all([loadSummary(), loadPolicies(), loadKeys()]);
            } catch (error) {
                Portal.setCode("policy-output", error.message);
                Portal.toast(error.message, "error");
            }
        });
    });
}

function renderOperations(rows) {
    Portal.renderTable("operation-table", [
        { label: "Op ID", key: "operationId" },
        { label: "Key", render: row => `${row.alias}<div class="muted compact">${row.keyId}</div>` },
        { label: "Operation", render: row => Portal.badge(row.operation) },
        { label: "Requester", key: "requester" },
        { label: "Client", key: "clientApp" },
        { label: "Policy", key: "policyDecision" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Result", key: "resultSummary" }
    ], rows, "No crypto operations recorded.");
}

function renderWorkflows(rows) {
    Portal.renderTable("workflow-table", [
        { label: "Workflow", key: "workflowId" },
        { label: "Resource", render: row => `${row.resourceType}<div class="muted compact">${row.resourceId}</div>` },
        { label: "Operation", key: "operation" },
        { label: "Required", key: "requiredApprovals" },
        { label: "Approved", render: row => row.approvals.length },
        { label: "Roles", render: row => row.approverRoles.map(role => `<span class="role-pill">${role}</span>`).join(" ") },
        { label: "Status", render: row => Portal.badge(row.status) }
    ], rows, "No pending KMS workflows.");
}

function renderHistory(rows) {
    Portal.renderTable("history-table", [
        { label: "Time", key: "timestamp" },
        { label: "Actor", key: "actor" },
        { label: "Action", key: "action" },
        { label: "Details", key: "details" },
        { label: "Hash", render: row => `${row.eventHash.substring(0, 12)}...` }
    ], rows, "No audit history for the selected key.");
}

function renderAlerts(rows) {
    const node = document.getElementById("alerts-list");
    node.innerHTML = rows.map(row => `
        <article class="mini-card">
            <div class="panel-header">
                <div>
                    <p class="eyebrow">${row.severity}</p>
                    <h3>${row.title}</h3>
                </div>
                ${Portal.badge(row.severity)}
            </div>
            <p class="muted">${row.detail}</p>
            <div class="signal-row">
                <strong>Resource</strong>
                <span>${row.resourceId}</span>
            </div>
            <div class="signal-row">
                <strong>Action</strong>
                <span>${row.recommendedAction}</span>
            </div>
        </article>
    `).join("");
}

async function inspectKey(keyId) {
    const [detail, history] = await Promise.all([
        Portal.api(`/ui/kms/keys/${keyId}`),
        Portal.api(`/ui/kms/keys/${keyId}/history`)
    ]);
    renderKeyDetail(detail);
    renderHistory(history);
}

async function loadSummary() {
    renderSummary(await Portal.api("/ui/kms/summary"));
}

async function loadKeys() {
    keyRows = await Portal.api("/ui/kms/keys");
    renderKeys(keyRows);
    if (selectedKeyId && keyRows.some(row => row.keyId === selectedKeyId)) {
        await inspectKey(selectedKeyId);
    } else if (keyRows[0]) {
        await inspectKey(keyRows[0].keyId);
    } else {
        renderKeyDetail(null);
        renderHistory([]);
    }
}

async function loadPolicies() {
    policyRows = await Portal.api("/ui/kms/policies");
    renderPolicies(policyRows);
}

async function loadOperations() {
    operationRows = await Portal.api("/ui/kms/operations");
    renderOperations(operationRows);
}

async function loadWorkflows() {
    workflowRows = await Portal.api("/ui/kms/workflows/pending");
    renderWorkflows(workflowRows);
}

async function loadAlerts() {
    renderAlerts(await Portal.api("/ui/kms/alerts"));
}

document.getElementById("key-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api("/ui/kms/keys/generate", {
            method: "POST",
            body: JSON.stringify({
                tenant: form.get("tenant"),
                alias: form.get("alias"),
                algorithm: form.get("algorithm"),
                exportable: form.get("exportable") === "true",
                purpose: form.get("purpose"),
                ownerApp: form.get("ownerApp"),
                environment: form.get("environment"),
                region: form.get("region"),
                policyId: form.get("policyId") || null,
                tags: parseJson(form.get("tags"), "Tags JSON is invalid", {})
            })
        });
        Portal.setCode("key-output", result);
        Portal.toast("Key generated", "success");
        await Promise.all([loadSummary(), loadKeys(), loadAlerts()]);
        await inspectKey(result.keyId);
    } catch (error) {
        Portal.setCode("key-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("policy-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api("/ui/kms/policies", {
            method: "POST",
            body: JSON.stringify({
                tenant: form.get("tenant"),
                versionNote: form.get("versionNote"),
                rules: parseJson(form.get("rules"), "Rules JSON is invalid", []),
                rateLimits: parseJson(form.get("rateLimits"), "Rate limits JSON is invalid", {}),
                allowedRoles: csv(form.get("allowedRoles")),
                environment: form.get("environment"),
                ownerApp: form.get("ownerApp")
            })
        });
        Portal.setCode("policy-output", result);
        Portal.toast("Policy saved", "success");
        document.querySelector('#policy-activate-form input[name="policyId"]').value = result.policyId;
        await Promise.all([loadSummary(), loadPolicies()]);
    } catch (error) {
        Portal.setCode("policy-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("policy-activate-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api(`/ui/kms/policies/${form.get("policyId")}/activate?approver=${encodeURIComponent(form.get("approver"))}`, {
            method: "POST"
        });
        Portal.setCode("policy-output", result);
        Portal.toast("Policy activated", "success");
        await Promise.all([loadSummary(), loadPolicies(), loadKeys(), loadAlerts()]);
    } catch (error) {
        Portal.setCode("policy-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("binding-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api(`/ui/kms/keys/${form.get("keyId")}/policy`, {
            method: "PUT",
            body: JSON.stringify({
                policyId: form.get("policyId"),
                requestedBy: form.get("requestedBy")
            })
        });
        Portal.setCode("lifecycle-output", result);
        Portal.toast("Policy bound to key", "success");
        await Promise.all([loadKeys(), loadPolicies()]);
        await inspectKey(result.keyId);
    } catch (error) {
        Portal.setCode("lifecycle-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("lifecycle-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const keyId = form.get("keyId");
    const action = form.get("action");

    try {
        const result = await Portal.api(`/ui/kms/keys/${keyId}/${action}`, {
            method: "POST",
            body: JSON.stringify({
                requestedBy: form.get("requestedBy"),
                reason: form.get("reason"),
                comment: form.get("comment")
            })
        });
        Portal.setCode("lifecycle-output", result);
        Portal.toast(`KMS ${action} submitted`, "success");
        await Promise.all([loadSummary(), loadKeys(), loadWorkflows(), loadAlerts()]);
        await inspectKey(keyId);
    } catch (error) {
        Portal.setCode("lifecycle-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("crypto-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const keyId = form.get("keyId");

    try {
        const result = await Portal.api("/ui/kms/crypto", {
            method: "POST",
            body: JSON.stringify({
                keyId,
                operation: form.get("operation"),
                payload: form.get("payload"),
                requester: form.get("requester"),
                clientApp: form.get("clientApp"),
                context: parseJson(form.get("context"), "Context JSON is invalid", {})
            })
        });
        Portal.setCode("crypto-output", result);
        Portal.toast("Crypto operation completed", "success");
        await Promise.all([loadSummary(), loadOperations(), loadAlerts()]);
        await inspectKey(keyId);
    } catch (error) {
        Portal.setCode("crypto-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("key-filter").addEventListener("input", event => {
    const query = event.target.value.toLowerCase();
    renderKeys(keyRows.filter(row =>
        [row.keyId, row.alias, row.ownerApp, row.purpose, row.status, row.policyId].some(value =>
            String(value || "").toLowerCase().includes(query)
        )
    ));
});

document.getElementById("refresh-keys").addEventListener("click", () => loadKeys().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-policies").addEventListener("click", () => loadPolicies().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-operations").addEventListener("click", () => loadOperations().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-workflows").addEventListener("click", () => loadWorkflows().catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-alerts").addEventListener("click", () => loadAlerts().catch(error => Portal.toast(error.message, "error")));

Promise.all([loadSummary(), loadKeys(), loadPolicies(), loadOperations(), loadWorkflows(), loadAlerts()])
    .catch(error => Portal.toast(error.message, "error"));
