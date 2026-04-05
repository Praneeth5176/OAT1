ALTER TABLE admin_audit_events
    ADD COLUMN admin_user_id character varying(64);

UPDATE admin_audit_events a
SET admin_user_id = u.user_id
FROM admin_users u
WHERE a.user_id = u.user_id;

UPDATE admin_audit_events a
SET admin_user_id = u.user_id
FROM admin_users u
WHERE a.admin_user_id IS NULL
  AND a.user_id = u.email;

UPDATE kms_keys kk
SET tenant = t.tenant_id
FROM tenants t
WHERE kk.tenant = t.name
  AND kk.tenant <> t.tenant_id;

UPDATE kms_policies kp
SET tenant = t.tenant_id
FROM tenants t
WHERE kp.tenant = t.name
  AND kp.tenant <> t.tenant_id;

INSERT INTO tenants (tenant_id, name, status, created_at)
SELECT DISTINCT tenant_value, tenant_value, 'ACTIVE', CURRENT_TIMESTAMP
FROM (
    SELECT tenant AS tenant_value FROM kms_keys
    UNION
    SELECT tenant AS tenant_value FROM kms_policies
) tenants_in_use
LEFT JOIN tenants t ON t.tenant_id = tenants_in_use.tenant_value
WHERE tenant_value IS NOT NULL
  AND t.tenant_id IS NULL;

ALTER TABLE admin_audit_events
    ADD CONSTRAINT fk_admin_audit_events_admin_user
        FOREIGN KEY (admin_user_id) REFERENCES admin_users (user_id);

ALTER TABLE kms_keys
    ADD CONSTRAINT fk_kms_keys_tenant
        FOREIGN KEY (tenant) REFERENCES tenants (tenant_id);

ALTER TABLE kms_policies
    ADD CONSTRAINT fk_kms_policies_tenant
        FOREIGN KEY (tenant) REFERENCES tenants (tenant_id);

CREATE INDEX idx_admin_audit_events_admin_user ON admin_audit_events (admin_user_id);
