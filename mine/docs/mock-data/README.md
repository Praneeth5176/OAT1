# Mock Data Pack

This folder gives you two fast options for demo data:

1. Run [demo_mvp_seed.sql](/home/ganji.praneeth/Downloads/demo/data/demo_mvp_seed.sql) for a ready-made MVP dataset.
2. Use the Mockaroo field maps below so you do not have to define schemas manually in the UI.

## Fastest Path

Run this after Flyway migrations:

```bash
psql -d demo -f data/demo_mvp_seed.sql
```

This seed file creates linked demo data for:

- `tenants`
- `principals`
- `admin_users`
- `admin_user_roles`
- `certificate_profiles`
- `approval_workflows`
- `approval_workflow_roles`
- `approval_actions`
- `certificate_authorities`
- `kms_policies`
- `kms_policy_*` join tables
- `kms_keys`
- `kms_crypto_operations`
- `enrollment_requests`
- `certificates`
- `generated_reports`
- `scheduled_reports`

## Mockaroo Use

Use Mockaroo only for flat or lightly related tables. For workflow-heavy PKI/KMS tables, generate parent tables first and reuse those IDs in child tables.

Recommended generation order:

1. `tenants`
2. `admin_users`
3. `certificate_profiles`
4. `approval_workflows`
5. `kms_policies`
6. `kms_keys`
7. `enrollment_requests`
8. `certificates`
9. `generated_reports`
10. `scheduled_reports`

## Ready Field Maps

### `tenants`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `tenant_id` | Custom List | `t_oem_a,t_supplier_a,t_lab_a` |
| `name` | Custom List | `OEM-A,SUPPLIER-A,LAB-A` |
| `status` | Custom List | `ACTIVE,ACTIVE,ACTIVE` |
| `created_at` | Datetime | Past 90 days |

### `admin_users`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `user_id` | Formula | `concat("u_", rownum)` |
| `email` | Email Address | Use company-style emails |
| `display_name` | Full Name |  |
| `roles_csv` | Custom List | `PKI_ADMIN,SECURITY_OFFICER`, `KMS_ADMIN`, `AUDITOR` |
| `mfa_required` | Boolean | Mostly `true` for privileged users |
| `status` | Custom List | `ACTIVE,ACTIVE,DISABLED` |
| `tenant_id` | Custom List | `t_oem_a,t_supplier_a,t_lab_a` |
| `created_at` | Datetime | Past 60 days |
| `password_hash` | Custom List | Use one prebuilt bcrypt hash for all demo users |
| `failed_login_attempts` | Number | 0-2 |
| `locked_until` | Blank | Leave empty for demo users |

### `certificate_profiles`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `profile_id` | Custom List | `p_ota_client,p_backend_tls,p_supplier_client` |
| `name` | Custom List | `OTA Client Profile,Backend TLS Profile,Supplier Client Profile` |
| `usage` | Custom List | `CLIENT,SERVER,CLIENT` |
| `key_algorithm` | Custom List | `ECDSA_P256,RSA_3072,ECDSA_P256` |
| `validity_days` | Number | 365-397 |
| `version` | Row Number | Start at 1 |
| `status` | Custom List | `ACTIVE,ACTIVE,DRAFT` |
| `created_at` | Datetime | Past 30 days |
| `updated_at` | Datetime | Past 15 days |
| `eku_json` | Custom List | `["CLIENT_AUTH"]`, `["SERVER_AUTH"]`, `["CLIENT_AUTH","CODE_SIGNING"]` |
| `extensions_json` | Custom List | simple JSON strings |

### `approval_workflows`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `workflow_id` | Formula | `concat("wf_", rownum)` |
| `resource_type` | Custom List | `CA,CERTIFICATE,KMS_KEY,KMS_POLICY` |
| `resource_id` | Formula | `concat(lower(this.resource_type), "_", rownum)` |
| `operation` | Custom List | `CREATE_ROOT_CA,ISSUE_CERTIFICATE,GENERATE_KEY,ACTIVATE_POLICY` |
| `required_approvals` | Custom List | `2` |
| `approver_roles_csv` | Custom List | `PKI_ADMIN,SECURITY_OFFICER`, `KMS_ADMIN,SECURITY_OFFICER` |
| `status` | Custom List | `PENDING,APPROVED,REJECTED` |
| `created_at` | Datetime | Past 7 days |
| `sla_at` | Datetime | Next 1-2 days |
| `completed_at` | Blank / Datetime | only for approved or rejected |
| `rejected_by` | Email Address | optional |
| `rejection_reason` | Sentence | optional |

### `kms_policies`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `policy_id` | Formula | `concat("pol_", rownum)` |
| `tenant` | Custom List | `t_oem_a,t_supplier_a` |
| `version` | Number | 1-3 |
| `status` | Custom List | `ACTIVE,DRAFT` |
| `version_note` | Sentence | short |
| `allowed_algorithms_csv` | Custom List | `RSA_3072,ECDSA_P256`, `ECDSA_P256` |
| `rsa_min_bits` | Custom List | `2048,3072` |
| `rsa_max_bits` | Custom List | `4096` |
| `allowed_curves_csv` | Custom List | `P256,P384`, `P256` |
| `approval_required_for_csv` | Custom List | `GENERATE_KEY,DECRYPT`, `GENERATE_KEY` |
| `created_at` | Datetime | Past 20 days |
| `activated_at` | Datetime | optional |
| `rules_json` | Custom List | small JSON string |
| `rate_limits_json` | Custom List | small JSON string |
| `allowed_roles_csv` | Custom List | `KMS_ADMIN,SECURITY_OFFICER`, `KMS_ADMIN` |
| `environment` | Custom List | `PROD,TEST,DEV` |
| `owner_app` | Custom List | `ota-signer,supplier-console,device-gateway` |

### `kms_keys`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `key_id` | Formula | `concat("key_", rownum)` |
| `alias` | Username | or custom alias list |
| `tenant` | Custom List | `t_oem_a,t_supplier_a` |
| `owner_app` | Custom List | `ota-signer,supplier-console,device-gateway` |
| `environment` | Custom List | `PROD,TEST` |
| `region` | Custom List | `ap-south-1,eu-west-1` |
| `algorithm` | Custom List | `ECDSA,RSA` |
| `key_size` | Custom List | `3072,4096` or blank for EC |
| `curve_name` | Custom List | `P256,P384` or blank for RSA |
| `purpose` | Custom List | `SIGN_VERIFY,ENCRYPT_DECRYPT` |
| `version` | Number | 1-4 |
| `status` | Custom List | `ACTIVE,DISABLED,DELETION_SCHEDULED` |
| `exportable` | Boolean |  |
| `protection` | Custom List | `HSM,SOFTWARE` |
| `hsm_backed` | Boolean |  |
| `hsm_key_id` | Formula | `concat("hsm-key-", rownum)` |
| `policy_id` | Custom List | use real policy IDs |
| `workflow_id` | Custom List | use real workflow IDs or blank |
| `last_used_at` | Datetime | recent |
| `created_at` | Datetime | past |
| `updated_at` | Datetime | recent |
| `rotation_due_at` | Datetime | future |
| `deletion_scheduled_at` | Datetime | optional |
| `last_operation` | Custom List | `SIGN,VERIFY,DISABLE,ROTATE` |
| `tags_json` | Custom List | simple JSON string |

### `generated_reports`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `report_id` | Formula | `concat("rep_", rownum)` |
| `report_type` | Custom List | `certificate-issuance,key-operations,admin-activity` |
| `export_format` | Custom List | `CSV,PDF` |
| `generated_at` | Datetime | recent |
| `rows_json` | Custom List | sample JSON row arrays |
| `content` | Custom List | keep placeholder if exporting to CSV/SQL manually |

### `scheduled_reports`

| Column | Mockaroo Type | Notes |
|---|---|---|
| `schedule_id` | Formula | `concat("sch_", rownum)` |
| `schedule_name` | Sentence | short |
| `report_type` | Custom List | `certificate-issuance,key-operations,admin-activity` |
| `export_format` | Custom List | `CSV,PDF` |
| `filter_json` | Custom List | simple tenant/profile filters |
| `cadence` | Custom List | `DAILY,WEEKLY,MONTHLY` |
| `created_at` | Datetime | past |
| `next_run_at` | Datetime | future |

## Recommendation

For this project:

- Use [demo_mvp_seed.sql](/home/ganji.praneeth/Downloads/demo/data/demo_mvp_seed.sql) for the website MVP.
- Use Mockaroo only when you need volume for demos, screenshots, or table-heavy UI testing.
