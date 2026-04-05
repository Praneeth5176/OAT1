const registerForm = document.getElementById("register-form");
const registerSubmit = document.getElementById("register-submit");
const registerMessage = document.getElementById("register-message");

registerForm.addEventListener("submit", async event => {
    event.preventDefault();
    clearMessage();

    const form = new FormData(registerForm);
    const password = String(form.get("password") || "");
    const confirmPassword = String(form.get("confirmPassword") || "");

    if (password !== confirmPassword) {
        showMessage("Password and confirm password must match.", "error");
        Portal.toast("Password mismatch", "error");
        return;
    }

    try {
        setSubmitting(true);
        const payload = {
            displayName: String(form.get("displayName") || "").trim(),
            email: String(form.get("email") || "").trim(),
            tenant: String(form.get("tenant") || "").trim(),
            password
        };
        const result = await Portal.api("/ui/auth/register", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        Portal.setCode("register-output", result);
        showMessage("Registration successful. Redirecting to login.", "success");
        Portal.toast("Account created", "success");
        setTimeout(() => {
            window.location.href = `/login/?email=${encodeURIComponent(payload.email)}&tenant=${encodeURIComponent(payload.tenant)}`;
        }, 900);
    } catch (error) {
        Portal.setCode("register-output", error.message);
        showMessage(error.message, "error");
        Portal.toast(error.message, "error");
    } finally {
        setSubmitting(false);
    }
});

function setSubmitting(isSubmitting) {
    Portal.loading(registerSubmit, isSubmitting);
    registerSubmit.disabled = isSubmitting;
}

function showMessage(message, type) {
    registerMessage.hidden = false;
    registerMessage.className = `auth-message ${type}`;
    registerMessage.textContent = message;
}

function clearMessage() {
    registerMessage.hidden = true;
    registerMessage.className = "auth-message";
    registerMessage.textContent = "";
}
