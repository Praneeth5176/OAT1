# Next Steps

This document lists the recommended follow-up work from the current repo state.

## Immediate Product Steps

### 1. Approvals Center

Why next:
- CA and CLM already create approval workflows
- approval handling is present but not centralized in the UI

Recommended work:
- pending workflow inbox
- workflow detail page
- approval action UI
- visibility into dual-control progress
- links back to CA and certificate resources

### 2. KMS Frontend

Why next:
- backend scaffold already exists
- portal still lacks a fully surfaced KMS console

Recommended work:
- policy summary cards
- policy create/edit/activate flows
- key inventory
- sign/verify views
- operation history

### 3. Reports and Operations

Recommended work:
- report pages with filters
- architecture/system overview page
- revocation dashboard
- implementation-gaps view cleanup

## Foundation Steps

### 4. Persistence

Recommended work:
- store users
- store tenants
- store CAs
- store profiles
- store requests
- store certificates
- store workflows
- store audit records

Why important:
- current state is lost on restart
- workflow and audit behavior are not durable

### 5. Security Hardening

Recommended work:
- Spring Security
- backend role enforcement
- stronger session/token handling
- optional MFA reintroduction if required

Why important:
- current session and role handling are lightweight frontend-driven controls

### 6. Real Integrations

Recommended work:
- real HSM / KMS integration
- real CA signing flow
- real OCSP / CRL services
- durable approval orchestration
- durable audit export

Why important:
- current PKI and lifecycle behavior is scaffolded, not production-grade

## Suggested Order

Recommended order:
1. Approvals center
2. KMS frontend
3. Reports and operations frontend
4. Persistence
5. Security hardening
6. Real integrations
