CREATE TABLE approval_workflows (
    workflow_id VARCHAR(64) PRIMARY KEY,
    resource_type VARCHAR(128) NOT NULL,
    resource_id VARCHAR(255) NOT NULL,
    operation VARCHAR(128) NOT NULL,
    required_approvals INTEGER NOT NULL,
    approver_roles_csv VARCHAR(512) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    sla_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    rejected_by VARCHAR(255),
    rejection_reason VARCHAR(1024)
);

CREATE TABLE approval_actions (
    action_id BIGSERIAL PRIMARY KEY,
    workflow_id VARCHAR(64) NOT NULL,
    approver VARCHAR(255) NOT NULL,
    role VARCHAR(128) NOT NULL,
    approved_at TIMESTAMPTZ NOT NULL,
    comment VARCHAR(1024)
);

CREATE INDEX idx_approval_workflows_status ON approval_workflows (status);
CREATE INDEX idx_approval_workflows_resource ON approval_workflows (resource_type, resource_id);
CREATE INDEX idx_approval_actions_workflow ON approval_actions (workflow_id, approved_at);
