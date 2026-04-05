# Current Capabilities

This document lists what is available in the codebase right now.

## Frontend Pages

Available routes:
- `/`
- `/login`
- `/dashboard`
- `/admin`
- `/ca`
- `/clm`
- `/kms`
- `/approvals`
- `/reports`

### Login and Shell

Available now:
- single-step login
- browser session storage
- logout
- session expiry countdown
- sidebar and topbar shell
- protected route redirects

### Admin

Available now:
- admin summary cards
- user list
- create user
- update user
- assign roles
- tenant list
- create tenant
- audit log viewer
- audit chain viewer
- audit filters

### CA

Available now:
- CA summary cards
- CA inventory table
- CA detail panel
- workflow-aware CA state
- CA history table
- offline root CA request flow
- sub-CA creation
- enforced `ROOT -> ISSUING` hierarchy
- CSR-based sub-CA request metadata
- publish-chain action
- rotate-key action
- profile create/update
- profile detail lookup
- profile validation endpoint
- profile publish
- profile unpublish
- profile presets
- RFC 5280-oriented profile validation rules for basic constraints, key usage, EKU, CRL DP, OCSP, and validity

### CLM

Available now:
- CLM summary cards
- enrollment request create with CSR payload
- proof-of-possession validation
- KMS-backed policy validation for issuance
- request queue
- request lookup
- request approval with optional approval gating
- request-to-certificate linkage
- certificate inventory
- certificate detail panel
- certificate history
- revoke
- suspend
- activate
- renew with replacement active certificate on same key
- rekey with replacement active certificate on new key
- revocation status panel
- adhoc CRL generation

## Backend APIs

### Auth

Available now:
- login endpoint backed by managed users and tenant checks
- bcrypt password hashing for managed users
- password policy enforcement for created and updated users
- account lock after 5 failed attempts
- MFA challenge on privileged logins
- idle session timeout set to 15 minutes
- login success and failure audit events

### Admin

Available now:
- user list/create/update
- user disable
- role assignment
- role catalog
- tenant list/create
- admin summary
- audit query
- audit chain query

### CA

Available now:
- CA list
- CA summary
- CA detail
- CA history
- create sub-CA
- publish chain
- rotate key
- profile list/create/publish

### CLM

Available now:
- create enrollment request
- list requests
- request detail
- approve request
- certificate inventory
- certificate detail
- certificate history
- revoke
- suspend
- activate
- renew
- rekey

### Workflow and Audit

Available now:
- approval workflow creation
- approval workflow lookup
- pending workflow list
- workflow approval action
- workflow reject action
- `/ui/approvals/{id}/approve` and `/ui/approvals/{id}/reject` aliases
- dual control with distinct approver roles
- approval type catalog for CA creation, policy changes, revocation, and bulk operations
- bulk operation workflow creation
- hash-chained audit append
- audit reads by resource

### Other Existing Backend Scaffolds

Present in code:
- KMS module
- KMS `/kms/v1` API surface for key generation, sign, decrypt, and certificate issue
- Simulated HSM provider abstraction with HSM-bound key metadata and crypto execution
- KMS API perimeter checks for mTLS-style client certificate headers and OAuth2-style bearer scope headers
- Structured KMS policy enforcement for algorithm family, RSA size, ECC curve, rate limits, and approval-gated actions
- report run, schedule, and download APIs
- compliance-style report types for certificate issuance, revocation, OCSP, CRL, admin activity, and key operations
- report filters for CA, profile, tenant, and time
- CSV and PDF-style export generation
- reports and operations module
- revocation publisher abstractions
- CA provider abstraction

These exist, but are not yet as fully surfaced in the frontend as admin, CA, and CLM.

## Runtime Characteristics

Current behavior:
- same-origin static frontend served by Spring Boot
- H2 file-backed database configured through Spring Data JPA
- persisted state snapshots for admin, audit, CA, CLM, KMS, and reports modules
- simulated provider behavior for infrastructure-heavy features
- validation and API error handling in place
