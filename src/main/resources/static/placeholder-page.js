(function () {
    Portal.requireSession(false);
    const script = document.currentScript;
    const moduleName = script.dataset.module;
    const stage = script.dataset.stage;
    const summary = script.dataset.summary;
    const root = document.getElementById("placeholder-root");
    root.innerHTML = `
        <div class="panel-header">
            <h3>${moduleName}</h3>
            <span class="tag">${stage}</span>
        </div>
        <div class="key-value">
            <div><strong>Current State</strong><span>Route scaffolded, detailed UI intentionally not started in Stage 1.</span></div>
            <div><strong>Next Work</strong><span>${summary}</span></div>
            <div><strong>Why</strong><span>We are reducing scope so authentication and shared layout are completed cleanly before module-specific implementation.</span></div>
        </div>
    `;
})();
