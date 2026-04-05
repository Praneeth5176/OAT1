Portal.requireSession(false);

let requestRows = [];
let inventoryRows = [];
let selectedRequestId = null;
let selectedCertificateSerial = null;

function parseJson(value, message) {
    try {
        return JSON.parse(value);
    } catch {
        throw new Error(message);
    }
}

function renderSummary(data) {
    document.getElementById("clm-summary").innerHTML = [
        ["Requests", data.totalRequests],
        ["Pending Approvals", data.pendingRequests],
        ["Issued Requests", data.issuedRequests],
        ["Certificates", data.totalCertificates],
        ["Active Certificates", data.activeCertificates],
        ["Revoked Certificates", data.revokedCertificates],
        ["Non-Active States", data.nonActiveCertificates]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

function renderRequestDetail(row) {
    selectedRequestId = row?.requestId || null;
    Portal.renderKeyValue("request-detail", [
        { label: "Request ID", value: row?.requestId },
        { label: "Device ID", value: row?.deviceId },
        { label: "Profile", value: row?.profileId },
        { label: "Requester", value: row?.requester },
        { label: "State", value: row?.state ? Portal.badge(row.state) : "-" },
        { label: "Certificate Serial", value: row?.certificateSerial || "Not issued yet" },
        { label: "Created", value: row?.createdAt }
    ]);

    if (row?.requestId) {
        document.querySelector('#request-lookup-form input[name="requestId"]').value = row.requestId;
        document.querySelector('#approve-form input[name="requestId"]').value = row.requestId;
    }
    if (row?.certificateSerial) {
        document.querySelector('#lifecycle-form input[name="certificateSerial"]').value = row.certificateSerial;
    }
}

function renderCertificateDetail(row) {
    selectedCertificateSerial = row?.certificateSerial || null;
    Portal.renderKeyValue("certificate-detail", [
        { label: "Certificate Serial", value: row?.certificateSerial },
        { label: "Device ID", value: row?.deviceId },
        { label: "Request ID", value: row?.requestId || "-" },
        { label: "Status", value: row?.status ? Portal.badge(row.status) : "-" },
        { label: "Issued At", value: row?.issuedAt },
        { label: "Expires At", value: row?.expiresAt },
        { label: "Last Operation", value: row?.lastOperation || "-" },
        { label: "Last Operation At", value: row?.lastOperationAt || "-" }
    ]);

    if (row?.certificateSerial) {
        document.querySelector('#lifecycle-form input[name="certificateSerial"]').value = row.certificateSerial;
    }
}

function renderRequestTable(rows) {
    Portal.renderTable("request-table", [
        { label: "Request ID", key: "requestId" },
        { label: "Device", key: "deviceId" },
        { label: "Profile", key: "profileId" },
        { label: "Requester", key: "requester" },
        { label: "State", render: row => Portal.badge(row.state) },
        { label: "Certificate", render: row => row.certificateSerial || "-" },
        { label: "Inspect", render: row => `<button class="secondary" data-request="${row.requestId}">Inspect</button>` }
    ], rows, "No enrollment requests yet.");

    document.querySelectorAll("[data-request]").forEach(button => {
        button.addEventListener("click", async () => {
            try {
                const detail = await Portal.api(`/ui/enroll/requests/${button.dataset.request}`);
                renderRequestDetail(detail);
                if (detail.certificateSerial) {
                    await inspectCertificate(detail.certificateSerial);
                }
                Portal.toast(`Loaded ${detail.requestId}`, "info");
            } catch (error) {
                Portal.toast(error.message, "error");
            }
        });
    });
}

function renderInventory(rows) {
    Portal.renderTable("inventory-table", [
        { label: "Certificate Serial", key: "certificateSerial" },
        { label: "Request ID", key: "requestId" },
        { label: "Device", key: "deviceId" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Issued", key: "issuedAt" },
        { label: "Expires", key: "expiresAt" },
        { label: "Inspect", render: row => `<button class="secondary" data-certificate="${row.certificateSerial}">Inspect</button>` }
    ], rows, "No certificates have been issued yet.");

    document.querySelectorAll("[data-certificate]").forEach(button => {
        button.addEventListener("click", () => {
            inspectCertificate(button.dataset.certificate)
                .then(() => Portal.toast(`Loaded ${button.dataset.certificate}`, "info"))
                .catch(error => Portal.toast(error.message, "error"));
        });
    });
}

function renderCertificateHistory(rows) {
    Portal.renderTable("certificate-history-table", [
        { label: "Time", key: "timestamp" },
        { label: "Actor", key: "actor" },
        { label: "Action", key: "action" },
        { label: "Details", key: "details" }
    ], rows, "No certificate activity recorded yet.");
}

function renderRevocationPanel(data) {
    Portal.renderKeyValue("revocation-panel", [
        { label: "Mode", value: data.mode },
        { label: "OCSP SLA", value: `${data.ocspSlaSeconds} seconds` },
        { label: "CRL Schedule", value: `${data.crlScheduleHours} hours` },
        { label: "Pending Approvals", value: data.pendingApprovalCount },
        { label: "Limitations", value: data.limitations.join(" | ") }
    ]);
}

async function loadSummary() {
    renderSummary(await Portal.api("/ui/clm/summary"));
}

async function loadRequests() {
    requestRows = await Portal.api("/ui/enroll/requests");
    renderRequestTable(requestRows);
    if (selectedRequestId && requestRows.some(row => row.requestId === selectedRequestId)) {
        const detail = await Portal.api(`/ui/enroll/requests/${selectedRequestId}`);
        renderRequestDetail(detail);
    } else if (requestRows[0]) {
        renderRequestDetail(requestRows[0]);
    } else {
        renderRequestDetail(null);
    }
}

async function loadInventory() {
    inventoryRows = await Portal.api("/ui/clm/inventory");
    renderInventory(inventoryRows);
    if (selectedCertificateSerial && inventoryRows.some(row => row.certificateSerial === selectedCertificateSerial)) {
        await inspectCertificate(selectedCertificateSerial);
    } else if (inventoryRows[0]) {
        await inspectCertificate(inventoryRows[0].certificateSerial);
    } else {
        renderCertificateDetail(null);
        renderCertificateHistory([]);
    }
}

async function loadRevocationStatus() {
    const status = await Portal.api("/ui/revocation/status");
    renderRevocationPanel(status);
}

async function inspectCertificate(serial) {
    const [detail, history] = await Promise.all([
        Portal.api(`/ui/clm/certificates/${serial}`),
        Portal.api(`/ui/clm/certificates/${serial}/history`)
    ]);
    renderCertificateDetail(detail);
    renderCertificateHistory(history);
}

function syncLifecycleForm() {
    const operation = document.querySelector('#lifecycle-form select[name="operation"]').value;
    const reasonLabel = document.getElementById("reason-label");
    const commentLabel = document.getElementById("comment-label");
    const reasonInput = document.querySelector('#lifecycle-form input[name="reason"]');

    const needsReason = operation === "revoke" || operation === "suspend" || operation === "activate";
    reasonLabel.classList.toggle("hide", !needsReason);
    commentLabel.classList.toggle("hide", !needsReason);
    reasonInput.required = needsReason;
}

document.getElementById("issue-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api("/ui/enroll/issue", {
            method: "POST",
            body: JSON.stringify({
                deviceId: form.get("deviceId"),
                profileId: form.get("profileId"),
                csrPem: form.get("csrPem"),
                proof: parseJson(form.get("proof"), "Proof JSON is invalid"),
                requester: form.get("requester"),
                approvalRequired: form.get("approvalRequired") === "on"
            })
        });
        Portal.setCode("issue-output", result);
        Portal.toast("Enrollment request created", "success");
        await Promise.all([loadSummary(), loadRequests()]);
    } catch (error) {
        Portal.setCode("issue-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("request-lookup-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const detail = await Portal.api(`/ui/enroll/requests/${form.get("requestId")}`);
        renderRequestDetail(detail);
        if (detail.certificateSerial) {
            await inspectCertificate(detail.certificateSerial);
        }
        Portal.setCode("request-output", detail);
    } catch (error) {
        Portal.setCode("request-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("approve-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);

    try {
        const result = await Portal.api(`/ui/enroll/requests/${form.get("requestId")}/approve`, {
            method: "POST"
        });
        Portal.setCode("request-output", result);
        Portal.toast("Request approved and certificate issued", "success");
        await Promise.all([loadSummary(), loadRequests(), loadInventory()]);
        await inspectCertificate(result.certificateSerial);
    } catch (error) {
        Portal.setCode("request-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("lifecycle-form").addEventListener("submit", async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const operation = form.get("operation");

    const payload = operation === "renew" || operation === "rekey"
        ? {
            certificateSerial: form.get("certificateSerial"),
            requestedBy: form.get("requestedBy")
        }
        : {
            certificateSerial: form.get("certificateSerial"),
            reason: form.get("reason"),
            requestedBy: form.get("requestedBy"),
            comment: form.get("comment")
        };

    try {
        const result = await Portal.api(`/ui/clm/${operation}`, {
            method: "POST",
            body: JSON.stringify(payload)
        });
        Portal.setCode("lifecycle-output", result);
        Portal.toast(`Lifecycle action ${operation} submitted`, "success");
        await Promise.all([loadSummary(), loadInventory(), loadRevocationStatus()]);
        await inspectCertificate(form.get("certificateSerial"));
    } catch (error) {
        Portal.setCode("lifecycle-output", error.message);
        Portal.toast(error.message, "error");
    }
});

document.getElementById("request-filter").addEventListener("input", event => {
    const query = event.target.value.toLowerCase();
    const filtered = requestRows.filter(row =>
        [row.requestId, row.deviceId, row.profileId, row.requester, row.state, row.certificateSerial].some(value => String(value || "").toLowerCase().includes(query))
    );
    renderRequestTable(filtered);
});

document.getElementById("inventory-filter").addEventListener("input", event => {
    const query = event.target.value.toLowerCase();
    const filtered = inventoryRows.filter(row =>
        [row.certificateSerial, row.requestId, row.deviceId, row.status].some(value => String(value || "").toLowerCase().includes(query))
    );
    renderInventory(filtered);
});

document.getElementById("refresh-requests").addEventListener("click", () => Promise.all([loadSummary(), loadRequests()]).catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-inventory").addEventListener("click", () => Promise.all([loadSummary(), loadInventory()]).catch(error => Portal.toast(error.message, "error")));
document.getElementById("refresh-revocation").addEventListener("click", () => loadRevocationStatus().catch(error => Portal.toast(error.message, "error")));
document.querySelector('#lifecycle-form select[name="operation"]').addEventListener("change", syncLifecycleForm);

syncLifecycleForm();
Promise.all([loadSummary(), loadRequests(), loadInventory(), loadRevocationStatus()]).catch(error => Portal.toast(error.message, "error"));
