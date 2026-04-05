const loginForm = document.getElementById("login-form");
const mfaPanel = document.getElementById("mfa-panel");
const submitButton = document.getElementById("login-submit");
const passwordInput = document.getElementById("login-password");
const togglePasswordButton = document.getElementById("toggle-password");
const messageBox = document.getElementById("login-message");
let pendingLogin = null;

const existingSession = Portal.getSession();
if (existingSession) {
    showMessage("Existing session found. Signing in again will replace it.", "info");
}

const params = new URLSearchParams(window.location.search);
if (params.get("email")) {
    loginForm.elements.username.value = params.get("email");
}
if (params.get("tenant")) {
    loginForm.elements.tenant.value = params.get("tenant");
}

togglePasswordButton.addEventListener("click", () => {
    const visible = passwordInput.type === "text";
    passwordInput.type = visible ? "password" : "text";
    togglePasswordButton.textContent = visible ? "Show" : "Hide";
});

loginForm.addEventListener("submit", async event => {
    event.preventDefault();
    setSubmitting(true);
    clearMessage();
    try {
        if (pendingLogin) {
            await verifyMfa(event.currentTarget);
        } else {
            await login(event.currentTarget);
        }
    } catch (error) {
        Portal.setCode("login-output", error.message);
        showMessage(error.message, "error");
        Portal.toast(error.message, "error");
    } finally {
        setSubmitting(false);
    }
});

async function login(formElement) {
    const form = new FormData(formElement);
    const payload = {
        username: String(form.get("username") || "").trim(),
        password: String(form.get("password") || ""),
        tenant: String(form.get("tenant") || "").trim()
    };
    const result = await Portal.api("/ui/auth/login", {
        method: "POST",
        body: JSON.stringify(payload)
    });

    if (result.mfaRequired) {
        pendingLogin = {
            username: payload.username,
            tenant: payload.tenant,
            challengeId: result.challengeId
        };
        loginForm.elements.challengeId.value = result.challengeId;
        mfaPanel.hidden = false;
        submitButton.textContent = "Verify MFA";
        Portal.setCode("login-output", result);
        showMessage("MFA challenge created. Complete the second step to finish sign-in.", "info");
        Portal.toast("MFA challenge created", "info");
        return;
    }

    completeSession(payload.username, payload.tenant, result);
}

async function verifyMfa(formElement) {
    const form = new FormData(formElement);
    const result = await Portal.api("/ui/auth/mfa/verify", {
        method: "POST",
        body: JSON.stringify({
            challengeId: form.get("challengeId"),
            method: form.get("method"),
            code: form.get("code")
        })
    });
    completeSession(pendingLogin.username, pendingLogin.tenant, result);
}

function completeSession(username, tenant, result) {
    Portal.setSession({
        username,
        tenant,
        accessToken: result.accessToken,
        roles: result.roles,
        expiresAt: new Date(Date.now() + result.expiresIn * 1000).toISOString()
    });
    pendingLogin = null;
    mfaPanel.hidden = true;
    submitButton.textContent = "Sign In";
    loginForm.reset();
    loginForm.elements.username.value = username;
    loginForm.elements.tenant.value = tenant;
    Portal.setCode("login-output", result);
    showMessage("Login successful. Redirecting to the dashboard.", "success");
    Portal.toast("Login successful", "success");
    setTimeout(() => window.location.href = "/dashboard/", 500);
}

function setSubmitting(isSubmitting) {
    Portal.loading(submitButton, isSubmitting);
    submitButton.disabled = isSubmitting;
    togglePasswordButton.disabled = isSubmitting;
}

function showMessage(message, type) {
    messageBox.hidden = false;
    messageBox.className = `auth-message ${type}`;
    messageBox.textContent = message;
}

function clearMessage() {
    messageBox.hidden = true;
    messageBox.className = "auth-message";
    messageBox.textContent = "";
}
