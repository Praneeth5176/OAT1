(function () {
    let sessionTimer = null;

    const NAV = [
        { href: "/dashboard/", label: "Dashboard", key: "dashboard" },
        { href: "/kms/", label: "Keys", key: "kms" },
        { href: "/clm/", label: "Certificates and CLM Ops", key: "clm" },
        { href: "/ca/", label: "CA Mgmt", key: "ca" },
        { href: "/approvals/", label: "Policies", key: "approvals" },
        { href: "/reports/", label: "Reports", key: "reports" },
        { href: "/admin/", label: "Admin", key: "admin", roles: ["PKI_ADMIN", "SECURITY_OFFICER"] }
    ];

    function api(path, options = {}) {
        return fetch(path, {
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            },
            ...options
        }).then(async response => {
            const text = await response.text();
            const body = text ? JSON.parse(text) : null;
            if (!response.ok) {
                throw new Error(body?.message || `Request failed: ${response.status}`);
            }
            return body;
        });
    }

    function getSession() {
        try {
            const session = JSON.parse(sessionStorage.getItem("portal.session") || "null");
            if (!session) return null;
            if (session.expiresAt && new Date(session.expiresAt).getTime() <= Date.now()) {
                sessionStorage.removeItem("portal.session");
                return null;
            }
            return session;
        } catch {
            return null;
        }
    }

    function setSession(session) {
        sessionStorage.setItem("portal.session", JSON.stringify(session));
        renderTopbar();
        startSessionTimer();
    }

    function clearSession() {
        sessionStorage.removeItem("portal.session");
        if (sessionTimer) {
            clearInterval(sessionTimer);
            sessionTimer = null;
        }
        renderTopbar();
    }

    function toast(message, type = "info") {
        const stack = document.getElementById("toast-stack");
        if (!stack) return;
        const node = document.createElement("div");
        node.className = `toast ${type}`;
        node.textContent = message;
        stack.appendChild(node);
        setTimeout(() => node.remove(), 3200);
    }

    function statusClass(value) {
        const normalized = String(value || "").toUpperCase();
        if (normalized.includes("APPROVED") || normalized.includes("ACTIVE") || normalized.includes("ISSUED") || normalized.includes("PUBLISHED") || normalized.includes("SUCCESS")) return "success";
        if (normalized.includes("PENDING") || normalized.includes("REQUESTED") || normalized.includes("DRAFT")) return "warning";
        if (normalized.includes("REVOKED") || normalized.includes("FAILED") || normalized.includes("ERROR")) return "danger";
        return "info";
    }

    function badge(value) {
        return `<span class="status-badge ${statusClass(value)}">${value}</span>`;
    }

    function pretty(value) {
        return JSON.stringify(value, null, 2);
    }

    function setCode(id, value) {
        const node = document.getElementById(id);
        if (node) node.textContent = typeof value === "string" ? value : pretty(value);
    }

    function renderTable(targetId, columns, rows, emptyText = "No data available.") {
        const target = document.getElementById(targetId);
        if (!target) return;
        if (!rows || rows.length === 0) {
            target.innerHTML = `<div class="empty">${emptyText}</div>`;
            return;
        }

        const head = columns.map(column => `<th>${column.label}</th>`).join("");
        const body = rows.map(row => `
            <tr>
                ${columns.map(column => `<td>${column.render ? column.render(row) : (row[column.key] ?? "")}</td>`).join("")}
            </tr>
        `).join("");

        target.innerHTML = `<div class="table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`;
    }

    function renderKeyValue(targetId, values) {
        const target = document.getElementById(targetId);
        if (!target) return;
        target.innerHTML = `
            <div class="key-value">
                ${values.map(item => `<div><strong>${item.label}</strong><span>${item.value ?? "-"}</span></div>`).join("")}
            </div>
        `;
    }

    function renderSidebar() {
        const sidebar = document.getElementById("sidebar");
        if (!sidebar) return;
        const current = document.body.dataset.page;
        const session = getSession();
        const roles = session?.roles || [];
        const visibleNav = NAV.filter(item => !item.roles || item.roles.some(role => roles.includes(role)));
        sidebar.innerHTML = `
            <div class="brand-block">
                <div class="brand-lockup">
                    <img class="brand-logo" src="/logo.png" alt="Company logo">
                    <div>
                        <p class="eyebrow">Platform</p>
                        <h2>PKI Control Plane</h2>
                    </div>
                </div>
                <p>Requirement-driven admin portal scaffold with module-specific screens.</p>
            </div>
            <nav class="nav-links">
                ${visibleNav.map(item => `<a class="nav-link ${item.key === current ? "active" : ""}" href="${item.href}"><span>${item.label}</span><span>→</span></a>`).join("")}
            </nav>
            <div class="sidebar-footer">
                <p>Current build uses Spring Boot static pages with same-origin API calls.</p>
                <p>Infrastructure-heavy features still remain simulated in the backend.</p>
            </div>
        `;
    }

    function renderLanguageSwitcher() {
        return `
            <div class="language-switcher" aria-label="Language switcher">
                <a href="#Weglot-en" class="language-option" data-language-option="en" aria-pressed="false">English</a>
                <a href="#Weglot-ja" class="language-option" data-language-option="ja" aria-pressed="false">Japanese</a>
            </div>
        `;
    }

    function renderTopbar() {
        const topbar = document.getElementById("topbar");
        if (!topbar) return;
        const session = getSession();
        const expiryText = session?.expiresAt ? formatRemaining(session.expiresAt) : null;
        topbar.innerHTML = `
            <div>
                <div class="eyebrow">Session</div>
                <strong>${session ? "Authenticated console session" : "Guest mode"}</strong>
                <div class="session-line">${session ? `${session.username} · ${session.tenant} · ${session.roles.join(", ")}` : "Use the login page to store demo session state in browser storage."}</div>
                <div class="session-line">${session ? `Expires in ${expiryText}` : "Protected routes redirect to login when no valid session exists."}</div>
            </div>
            <div class="topbar-actions">
                ${renderLanguageSwitcher()}
                ${session ? `
                    <label class="tenant-switch">
                        <span>Tenant</span>
                        <select id="tenant-placeholder">
                            <option selected>${session.tenant}</option>
                        </select>
                    </label>
                    <a class="secondary" href="/login/">Switch Session</a>
                    <button class="secondary" id="clear-session">Logout</button>
                ` : `<a class="primary" href="/login/">Go To Login</a>`}
            </div>
        `;
        window.PortalLanguage?.sync();
        const button = document.getElementById("clear-session");
        if (button) {
            button.addEventListener("click", () => {
                clearSession();
                toast("Logged out", "info");
                if (document.body.dataset.protected === "true") {
                    window.location.href = "/login/";
                }
            });
        }
    }

    function loading(target, isLoading) {
        if (!target) return;
        target.classList.toggle("loading", isLoading);
    }

    function requireSession(redirect = true) {
        const session = getSession();
        if (!session && redirect) {
            window.location.href = "/login/";
        }
        return session;
    }

    function hasRole(expectedRoles) {
        const session = getSession();
        if (!session) return false;
        return expectedRoles.some(role => session.roles.includes(role));
    }

    function requireRole(expectedRoles, redirect = false) {
        const allowed = hasRole(expectedRoles);
        if (!allowed && redirect) {
            window.location.href = "/dashboard/";
        }
        return allowed;
    }

    function formatRemaining(expiresAt) {
        const remainingMs = new Date(expiresAt).getTime() - Date.now();
        const remainingSeconds = Math.max(0, Math.floor(remainingMs / 1000));
        const minutes = Math.floor(remainingSeconds / 60);
        const seconds = remainingSeconds % 60;
        return `${minutes}:${String(seconds).padStart(2, "0")}`;
    }

    function startSessionTimer() {
        if (sessionTimer) {
            clearInterval(sessionTimer);
        }
        sessionTimer = setInterval(() => {
            const session = getSession();
            if (!session) {
                clearInterval(sessionTimer);
                sessionTimer = null;
                renderTopbar();
                if (document.body.dataset.protected === "true") {
                    toast("Session expired. Sign in again.", "error");
                    window.location.href = "/login/";
                }
                return;
            }
            renderTopbar();
        }, 1000);
    }

    document.addEventListener("DOMContentLoaded", () => {
        if (document.body.dataset.protected === "true") {
            requireSession(true);
        }
        renderSidebar();
        renderTopbar();
        startSessionTimer();
    });

    window.Portal = {
        api,
        badge,
        getSession,
        setSession,
        clearSession,
        toast,
        pretty,
        setCode,
        renderTable,
        renderKeyValue,
        loading,
        requireSession,
        hasRole,
        requireRole
    };
})();
