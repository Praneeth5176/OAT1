Portal.requireSession(false);

let caRows = [];
let profileRows = [];
let selectedCaId = null;
const DEFAULT_ROOT_CA_ID = "ca_root_offline";
const DEFAULT_ROOT_CA_LABEL = "Offline Root CA";

const PROFILE_PRESETS = {
    OTA_CLIENT: {
        name: "OTA-Client-P256",
        usage: "CLIENT",
        keyAlgorithm: "ECDSA_P256",
        validityDays: 730,
        eku: ["1.3.6.1.5.5.7.3.2"],
        extensions: {
            eku: ["1.3.6.1.5.5.7.3.2"],
            basicConstraints: "CA:false",
            keyUsage: ["digitalSignature", "keyAgreement"],
            crlDp: "https://pki.oem-a.example/crl/client.crl",
            ocsp: "https://pki.oem-a.example/ocsp"
        }
    },
    OTA_SERVER: {
        name: "OTA-Server-RSA3072",
        usage: "SERVER",
        keyAlgorithm: "RSA_3072",
        validityDays: 397,
        eku: ["1.3.6.1.5.5.7.3.1"],
        extensions: {
            eku: ["1.3.6.1.5.5.7.3.1"],
            basicConstraints: "CA:false",
            keyUsage: ["digitalSignature", "keyEncipherment"],
            crlDp: "https://pki.oem-a.example/crl/server.crl",
            ocsp: "https://pki.oem-a.example/ocsp"
        }
    },
    DEVICE_IDENTITY: {
        name: "Device-Identity-P256",
        usage: "CLIENT",
        keyAlgorithm: "ECDSA_P256",
        validityDays: 1095,
        eku: ["1.3.6.1.5.5.7.3.2"],
        extensions: {
            eku: ["1.3.6.1.5.5.7.3.2"],
            basicConstraints: "CA:false",
            keyUsage: ["digitalSignature"],
            crlDp: "https://pki.oem-a.example/crl/device.crl",
            ocsp: "https://pki.oem-a.example/ocsp",
            subjectAltName: ["hardwareModuleName", "serialNumber"]
        }
    }
};

function parseJson(value, message) {
    try {
        return JSON.parse(value);
    } catch {
        throw new Error(message);
    }
}

function rootAuthorityRows() {
    return caRows.filter(row => row.type === "ROOT");
}

function syncParentCaOptions(preferredParentCaId = null) {
    const select = document.querySelector('#subca-form select[name="parentCaId"]');
    if (!select) {
        return;
    }

    const roots = rootAuthorityRows();
    const availableOptions = roots.length > 0
        ? roots.map(row => ({ value: row.caId, label: `${row.name} (${row.caId})` }))
        : [{ value: DEFAULT_ROOT_CA_ID, label: `${DEFAULT_ROOT_CA_LABEL} (${DEFAULT_ROOT_CA_ID})` }];
    const selectableIds = availableOptions.map(option => option.value);
    const nextValue = preferredParentCaId && selectableIds.includes(preferredParentCaId)
        ? preferredParentCaId
        : (select.value && selectableIds.includes(select.value) ? select.value : availableOptions[0].value);

    select.innerHTML = availableOptions
        .map(option => `<option value="${option.value}">${option.label}</option>`)
        .join("");
    select.value = nextValue;
    select.disabled = false;
}

function fillCaDetail(ca) {
    selectedCaId = ca?.caId || null;
    Portal.renderKeyValue("ca-detail", [
        { label: "CA ID", value: ca?.caId },
        { label: "Type", value: ca?.type },
        { label: "Name", value: ca?.name },
        { label: "Region", value: ca?.region },
        { label: "Parent", value: ca?.parentCaId || "Root" },
        { label: "Hierarchy", value: ca?.hierarchyPath || "-" },
        { label: "Status", value: ca?.status ? Portal.badge(ca.status) : "-" },
        { label: "Chain Status", value: ca?.chainStatus ? Portal.badge(ca.chainStatus) : "-" },
        { label: "Workflow ID", value: ca?.workflowId || "None" },
        { label: "Workflow Status", value: ca?.workflowStatus ? Portal.badge(ca.workflowStatus) : "None" },
        { label: "Approvals", value: ca?.approvalsRequired ? `${ca.approvalsReceived}/${ca.approvalsRequired}` : "-" },
        { label: "HSM Label", value: ca?.hsmKeyLabel },
        { label: "CSR", value: ca?.csrPem ? "Prepared" : "Not yet available" },
        { label: "Last Action", value: ca?.lastAction || "-" },
        { label: "Last Action Time", value: ca?.lastActionAt || "-" }
    ]);

    const subject = document.getElementById("ca-subject-dn");
    subject.innerHTML = Object.entries(ca?.subjectDN || {}).length
        ? Object.entries(ca.subjectDN).map(([key, value]) => `<span class="role-pill">${key}=${value}</span>`).join("")
        : '<span class="muted">Subject DN not recorded.</span>';

    Portal.renderKeyValue("ca-workflow", [
        { label: "Current Workflow", value: ca?.workflowId || "No approval workflow linked" },
        { label: "Workflow State", value: ca?.workflowStatus || "NONE" },
        { label: "Approval Progress", value: ca?.approvalsRequired ? `${ca.approvalsReceived} of ${ca.approvalsRequired}` : "Not applicable" }
    ]);

    if (ca?.caId) {
        document.querySelector('#ca-action-form input[name="caId"]').value = ca.caId;
        if (ca.type === "ROOT") {
            syncParentCaOptions(ca.caId);
        }
    }
}

function renderSummary(data) {
    document.getElementById("ca-summary").innerHTML = [
        ["Total Authorities", data.totalAuthorities],
        ["Offline Roots", data.offlineRoots],
        ["Issuing / Intermediate", data.issuingAuthorities],
        ["Pending Approvals", data.pendingApprovalAuthorities],
        ["Published Chains", data.publishedChains],
        ["Unpublished Chains", data.unpublishedChains],
        ["Key Rotation Pending", data.keyRotationPending]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

function renderCaTable(rows) {
    Portal.renderTable("ca-table", [
        { label: "CA ID", key: "caId" },
        { label: "Name", key: "name" },
        { label: "Type", key: "type" },
        { label: "Hierarchy", render: row => `${row.hierarchyPath}<div class="muted compact">${row.parentCaId || "ROOT"}</div>` },
        { label: "Region", key: "region" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Chain", render: row => Portal.badge(row.chainStatus) },
        { label: "Workflow", render: row => row.workflowId ? `${Portal.badge(row.workflowStatus)} <div class="muted compact">${row.approvalsReceived}/${row.approvalsRequired} approvals</div>` : "-" },
        { label: "Inspect", render: row => `<button class="secondary" data-ca="${row.caId}">Inspect</button>` }
    ], rows, "No certificate authorities found.");

    document.querySelectorAll("[data-ca]").forEach(button => {
        button.addEventListener("click", async () => {
            try {
                await inspectCa(button.dataset.ca);
                Portal.toast(`Loaded ${button.dataset.ca}`, "info");
            } catch (error) {
                Portal.toast(error.message, "error");
            }
        });
    });
}

function renderProfileTable(rows) {
    Portal.renderTable("profile-table", [
        { label: "Profile ID", key: "profileId" },
        { label: "Name", key: "name" },
        { label: "Usage", key: "usage" },
        { label: "Algorithm", key: "keyAlgorithm" },
        { label: "Validity", render: row => `${row.validityDays} days` },
        { label: "Version", render: row => `v${row.version}` },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Validation", render: row => row.validationRules.slice(0, 2).map(rule => `<div class="muted compact">${rule}</div>`).join("") },
        { label: "Action", render: row => row.status === "PUBLISHED"
            ? `<button class="secondary" data-unpublish="${row.profileId}">Unpublish</button>`
            : `<button class="secondary" data-publish="${row.profileId}">Publish</button>` }
    ], rows, "No profiles available.");

    document.querySelectorAll("[data-publish]").forEach(button => {
        button.addEventListener("click", () => updateProfileState(button.dataset.publish, "publish"));
    });
    document.querySelectorAll("[data-unpublish]").forEach(button => {
        button.addEventListener("click", () => updateProfileState(button.dataset.unpublish, "unpublish"));
    });
}

async function updateProfileState(profileId, action) {
    try {
        const result = await Portal.api(`/ui/profiles/${profileId}/${action}`, { method: "POST" });
        Portal.setCode("profile-output", result);
        Portal.toast(`Profile ${action}ed`, "success");
        await loadProfiles();
    } catch (error) {
        Portal.setCode("profile-output", error.message);
        Portal.toast(error.message, "error");
    }
}

function renderHistory(rows) {
    Portal.renderTable("ca-history-table", [
        { label: "Time", key: "timestamp" },
        { label: "Actor", key: "actor" },
        { label: "Action", key: "action" },
        { label: "Details", key: "details" }
    ], rows, "No CA activity recorded for the selected authority.");
}

async function inspectCa(caId) {
    const [detail, history] = await Promise.all([
        Portal.api(`/ui/ca/${caId}`),
        Portal.api(`/ui/ca/${caId}/history`)
    ]);
    fillCaDetail(detail);
    renderHistory(history);
}

async function loadSummary() {
    renderSummary(await Portal.api("/ui/ca/summary"));
}

async function loadCas() {
    caRows = await Portal.api("/ui/ca/list");
    syncParentCaOptions(selectedCaId);
    renderCaTable(caRows);
    if (selectedCaId && caRows.some(row => row.caId === selectedCaId)) {
        await inspectCa(selectedCaId);
    } else if (caRows[0]) {
        await inspectCa(caRows[0].caId);
    } else {
        fillCaDetail(null);
        renderHistory([]);
    }
}

async function loadProfiles() {
    profileRows = await Portal.api("/ui/profiles");
    renderProfileTable(profileRows);
}

function applyPreset() {
    const presetKey = document.getElementById("profile-preset").value;
    if (!presetKey || !PROFILE_PRESETS[presetKey]) {
        Portal.toast("Select a preset first", "info");
        return;
    }
    const preset = PROFILE_PRESETS[presetKey];
    const form = document.getElementById("profile-form");
    form.elements.name.value = preset.name;
    form.elements.usage.value = preset.usage;
    form.elements.keyAlgorithm.value = preset.keyAlgorithm;
    form.elements.validityDays.value = preset.validityDays;
    form.elements.eku.value = preset.eku.join(",");
    form.elements.extensions.value = JSON.stringify(preset.extensions, null, 2);
    Portal.toast(`${preset.name} preset applied`, "success");
}

const rootCaForm = document.getElementById("rootca-form");
if (rootCaForm) {
    rootCaForm.addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);

        try {
            const result = await Portal.api("/ui/ca/root/create", {
                method: "POST",
                body: JSON.stringify({
                    name: form.get("name"),
                    region: form.get("region"),
                    hsmKeyLabel: form.get("hsmKeyLabel"),
                    ceremonyOwner: form.get("ceremonyOwner"),
                    subjectDN: parseJson(form.get("subjectDN"), "Subject DN JSON is invalid")
                })
            });
            Portal.setCode("rootca-output", result);
            Portal.toast("Root CA workflow created", "success");
            await Promise.all([loadSummary(), loadCas()]);
        } catch (error) {
            Portal.setCode("rootca-output", error.message);
            Portal.toast(error.message, "error");
        }
    });
}

const subCaForm = document.getElementById("subca-form");
if (subCaForm) {
    subCaForm.addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        const parentCaId = String(form.get("parentCaId") || "").trim();

        if (!parentCaId) {
            const message = "Select a parent root CA before creating a sub-CA";
            Portal.setCode("subca-output", message);
            Portal.toast(message, "error");
            return;
        }

        try {
            const result = await Portal.api("/ui/ca/subca/create", {
                method: "POST",
                body: JSON.stringify({
                    type: form.get("type"),
                    name: form.get("name"),
                    parentCaId,
                    region: form.get("region"),
                    hsmKeyLabel: form.get("hsmKeyLabel"),
                    subjectDN: parseJson(form.get("subjectDN"), "Subject DN JSON is invalid")
                })
            });
            Portal.setCode("subca-output", result);
            Portal.toast("Sub-CA workflow created", "success");
            await Promise.all([loadSummary(), loadCas()]);
        } catch (error) {
            Portal.setCode("subca-output", error.message);
            Portal.toast(error.message, "error");
        }
    });
}

const caActionForm = document.getElementById("ca-action-form");
if (caActionForm) {
    caActionForm.addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);

        try {
            const result = await Portal.api(`/ui/ca/${form.get("caId")}/${form.get("action")}`, {
                method: "POST"
            });
            Portal.setCode("ca-action-output", result);
            Portal.toast("CA action submitted", "success");
            await Promise.all([loadSummary(), loadCas()]);
            await inspectCa(form.get("caId"));
        } catch (error) {
            Portal.setCode("ca-action-output", error.message);
            Portal.toast(error.message, "error");
        }
    });
}

const profileForm = document.getElementById("profile-form");
if (profileForm) {
    profileForm.addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);

        try {
            const result = await Portal.api("/ui/profiles", {
                method: "POST",
                body: JSON.stringify({
                    profileId: form.get("profileId") || null,
                    name: form.get("name"),
                    usage: form.get("usage"),
                    keyAlgorithm: form.get("keyAlgorithm"),
                    validityDays: Number(form.get("validityDays")),
                    eku: String(form.get("eku")).split(",").map(value => value.trim()).filter(Boolean),
                    extensions: parseJson(form.get("extensions"), "Extensions JSON is invalid")
                })
            });
            Portal.setCode("profile-output", result);
            Portal.toast("Profile saved", "success");
            document.querySelector('#profile-form input[name="profileId"]').value = result.profileId;
            await loadProfiles();
        } catch (error) {
            Portal.setCode("profile-output", error.message);
            Portal.toast(error.message, "error");
        }
    });
}

const caFilter = document.getElementById("ca-filter");
if (caFilter) {
    caFilter.addEventListener("input", event => {
        const query = event.target.value.toLowerCase();
        renderCaTable(caRows.filter(row =>
            [
                row.caId,
                row.name,
                row.region,
                row.status,
                row.type,
                row.chainStatus,
                row.hierarchyPath,
                row.parentCaId
            ].some(value => String(value || "").toLowerCase().includes(query))
        ));
    });
}

const refreshCasButton = document.getElementById("refresh-cas");
if (refreshCasButton) {
    refreshCasButton.addEventListener("click", () => Promise.all([loadSummary(), loadCas()]).catch(error => Portal.toast(error.message, "error")));
}

const refreshProfilesButton = document.getElementById("refresh-profiles");
if (refreshProfilesButton) {
    refreshProfilesButton.addEventListener("click", () => loadProfiles().catch(error => Portal.toast(error.message, "error")));
}

const applyProfilePresetButton = document.getElementById("apply-profile-preset");
if (applyProfilePresetButton) {
    applyProfilePresetButton.addEventListener("click", applyPreset);
}

Promise.all([loadSummary(), loadCas(), loadProfiles()]).catch(error => Portal.toast(error.message, "error"));
