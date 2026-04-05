const session = Portal.requireSession(false);
const allowed = Portal.requireRole(["PKI_ADMIN", "SECURITY_OFFICER"], true);

const adminContent = document.getElementById("admin-content");
const deniedPanel = document.getElementById("admin-access-denied");

if (!allowed) {
    adminContent.classList.add("hide");
    deniedPanel.classList.remove("hide");
} else {
    deniedPanel.classList.add("hide");
}

let userRows = [];
let auditFilters = {};
let tenantNames = {};

function csvRoles(value) {
    return String(value).split(",").map(item => item.trim()).filter(Boolean);
}

function sortByLatest(rows, key = "timestamp") {
    return [...rows].sort((left, right) => new Date(right[key]).getTime() - new Date(left[key]).getTime());
}

function userTableColumns() {
    return [
        { label: "User ID", key: "id" },
        { label: "Email", key: "email" },
        { label: "Display Name", key: "displayName" },
        { label: "Tenant", render: row => row.tenantName || tenantNames[row.tenantId] || row.tenantId || "-" },
        { label: "Roles", render: row => row.roles.map(role => `<span class="role-pill">${role}</span>`).join(" ") },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "MFA", render: row => row.mfaRequired ? "Required" : "Optional" },
        { label: "Use", render: row => `<button class="secondary" data-user="${row.id}" data-roles="${row.roles.join(",")}">Select</button>` }
    ];
}

function applySelectedUser(userId, roles) {
    const row = userRows.find(item => item.id === userId);
    if (!row) {
        return;
    }
    document.querySelector('#role-form input[name="userId"]').value = userId;
    document.querySelector('#role-form input[name="roles"]').value = roles;
    document.querySelector('#user-edit-form input[name="userId"]').value = row.id;
    document.querySelector('#user-edit-form input[name="email"]').value = row.email;
    document.querySelector('#user-edit-form input[name="displayName"]').value = row.displayName;
    document.querySelector('#user-edit-form select[name="status"]').value = row.status;
    document.querySelector('#user-edit-form input[name="tenantId"]').value = row.tenantId || "";
    document.querySelector('#user-edit-form input[name="password"]').value = "";
    document.querySelector('#user-edit-form select[name="mfaRequired"]').value = String(row.mfaRequired);
    document.querySelector('#disable-form input[name="userId"]').value = row.id;
    document.querySelector('#audit-filter-form input[name="userId"]').value = row.id;
    auditFilters = {
        ...auditFilters,
        userId: row.id
    };
}

function wireUserSelection() {
    document.querySelectorAll("[data-user]").forEach(button => {
        button.addEventListener("click", () => applySelectedUser(button.dataset.user, button.dataset.roles));
    });
}

function renderUserTable(rows, emptyText) {
    Portal.renderTable("user-table", userTableColumns(), rows, emptyText);
    wireUserSelection();
}

function renderSummary(data) {
    document.getElementById("admin-summary").innerHTML = [
        ["Total Users", data.totalUsers],
        ["Active Users", data.activeUsers],
        ["Tenants", data.totalTenants],
        ["Audit Events", data.auditEvents],
        ["Privileged Users", data.privilegedUsers],
        ["MFA Required", data.mfaRequiredUsers],
        ["Disabled Users", data.disabledUsers]
    ].map(([label, value]) => `
        <article class="stat-card">
            <p class="eyebrow">${label}</p>
            <h3>${value}</h3>
        </article>
    `).join("");
}

async function loadSummary() {
    renderSummary(await Portal.api("/ui/admin/summary"));
}

async function loadUsers() {
    userRows = sortByLatest(await Portal.api("/ui/admin/users"), "createdAt");
    renderUserTable(userRows, "No users found.");
}

async function loadTenants() {
    const rows = await Portal.api("/ui/admin/tenants");
    tenantNames = Object.fromEntries(rows.map(row => [row.id, row.name]));
    Portal.renderTable("tenant-table", [
        { label: "Tenant ID", key: "id" },
        { label: "Name", key: "name" },
        { label: "Status", render: row => Portal.badge(row.status) },
        { label: "Created", key: "createdAt" }
    ], rows, "No tenants found.");
}

async function loadAudit() {
    const query = new URLSearchParams(Object.entries(auditFilters).filter(([, value]) => value));
    const rows = await Portal.api(`/ui/admin/audit${query.toString() ? `?${query}` : ""}`);
    Portal.renderTable("audit-table", [
        { label: "User ID", key: "userId" },
        { label: "Action", key: "action" },
        { label: "Actor", key: "actor" },
        { label: "Timestamp", key: "timestamp" }
    ], sortByLatest(rows), "No audit events recorded.");
}

async function loadAuditChain() {
    const rows = await Portal.api("/ui/admin/audit-chain");
    Portal.renderTable("audit-chain-table", [
        { label: "Time", key: "timestamp" },
        { label: "Actor", key: "actor" },
        { label: "Action", key: "action" },
        { label: "Resource Type", key: "resourceType" },
        { label: "Resource ID", key: "resourceId" },
        { label: "Hash", render: row => `${row.eventHash.substring(0, 12)}...` },
        { label: "Previous", render: row => `${row.previousHash.substring(0, 12)}...` }
    ], sortByLatest(rows), "No audit chain events recorded.");
}

if (allowed) {
    document.getElementById("user-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        try {
            const result = await Portal.api("/ui/admin/users", {
                method: "POST",
                body: JSON.stringify({
                    email: form.get("email"),
                    displayName: form.get("displayName"),
                    roles: csvRoles(form.get("roles")),
                    mfaRequired: form.get("mfaRequired") === "true",
                    tenantId: form.get("tenantId"),
                    password: form.get("password")
                })
            });
            Portal.setCode("user-output", result);
            Portal.toast("User created", "success");
            await Promise.all([loadUsers(), loadSummary(), loadAudit(), loadAuditChain()]);
        } catch (error) {
            Portal.setCode("user-output", error.message);
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("user-edit-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        try {
            const result = await Portal.api(`/ui/admin/users/${form.get("userId")}`, {
                method: "PUT",
                body: JSON.stringify({
                    email: form.get("email"),
                    displayName: form.get("displayName"),
                    status: form.get("status"),
                    mfaRequired: form.get("mfaRequired") === "true",
                    tenantId: form.get("tenantId"),
                    password: form.get("password")
                })
            });
            Portal.setCode("user-edit-output", result);
            Portal.toast("User updated", "success");
            await Promise.all([loadUsers(), loadSummary(), loadAudit(), loadAuditChain()]);
        } catch (error) {
            Portal.setCode("user-edit-output", error.message);
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("role-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        try {
            const result = await Portal.api(`/ui/admin/users/${form.get("userId")}/roles`, {
                method: "PUT",
                body: JSON.stringify({ roles: csvRoles(form.get("roles")) })
            });
            Portal.setCode("role-output", result);
            Portal.toast("Roles updated", "success");
            await Promise.all([loadUsers(), loadAudit(), loadAuditChain()]);
        } catch (error) {
            Portal.setCode("role-output", error.message);
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("tenant-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        try {
            const result = await Portal.api("/ui/admin/tenants", {
                method: "POST",
                body: JSON.stringify({ name: form.get("name") })
            });
            Portal.setCode("tenant-output", result);
            Portal.toast("Tenant created", "success");
            await Promise.all([loadTenants(), loadSummary(), loadAudit(), loadAuditChain()]);
        } catch (error) {
            Portal.setCode("tenant-output", error.message);
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("disable-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        try {
            const result = await Portal.api(`/ui/admin/users/${form.get("userId")}/disable`, {
                method: "PUT",
                body: JSON.stringify({ reason: form.get("reason") })
            });
            Portal.setCode("disable-output", result);
            Portal.toast("User disabled", "success");
            await Promise.all([loadUsers(), loadSummary(), loadAudit(), loadAuditChain()]);
        } catch (error) {
            Portal.setCode("disable-output", error.message);
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("user-filter").addEventListener("input", event => {
        const query = event.target.value.toLowerCase();
        renderUserTable(userRows.filter(row =>
            [row.email, row.displayName, row.id, row.tenantId, row.tenantName, tenantNames[row.tenantId], row.status].some(value => String(value || "").toLowerCase().includes(query))
        ), "No matching users.");
    });

    document.getElementById("audit-filter-form").addEventListener("submit", async event => {
        event.preventDefault();
        const form = new FormData(event.currentTarget);
        auditFilters = {
            userId: form.get("userId"),
            action: form.get("action"),
            actor: form.get("actor"),
            date: form.get("date")
        };
        try {
            await loadAudit();
            Portal.toast("Audit filter applied", "success");
        } catch (error) {
            Portal.toast(error.message, "error");
        }
    });

    document.getElementById("refresh-users").addEventListener("click", () => loadUsers().catch(error => Portal.toast(error.message, "error")));
    document.getElementById("refresh-tenants").addEventListener("click", () => loadTenants().catch(error => Portal.toast(error.message, "error")));
    document.getElementById("refresh-audit-log").addEventListener("click", () => loadAudit().catch(error => Portal.toast(error.message, "error")));
    document.getElementById("refresh-audit").addEventListener("click", () => {
        auditFilters = {};
        document.getElementById("audit-filter-form").reset();
        loadAudit().catch(error => Portal.toast(error.message, "error"));
    });
    document.getElementById("refresh-audit-chain").addEventListener("click", () => loadAuditChain().catch(error => Portal.toast(error.message, "error")));

    Promise.all([loadSummary(), loadUsers(), loadTenants(), loadAudit(), loadAuditChain()])
        .catch(error => Portal.toast(error.message, "error"));
}
