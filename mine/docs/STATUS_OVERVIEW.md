# Status Overview

This document is the top-level status view for the current PKI / KMS portal scaffold.

It separates the repo into three practical views:
- what was added or changed in this implementation pass
- what is available in the code right now
- what should be done next

Related documents:
- `docs/WHAT_WAS_DONE.md`
- `docs/CURRENT_CAPABILITIES.md`
- `docs/NEXT_STEPS.md`
- `docs/IMPLEMENTATION_GAPS.md`

## Current Stage Coverage

Completed in visible portal form:
- Stage 1: Auth and portal shell
- Stage 2: Admin management
- Stage 3: CA management
- Stage 4: Certificate enrollment and CLM

Partially present as backend scaffolds:
- KMS
- Approvals center
- Reports and operations

Not yet production-grade:
- persistence
- security hardening
- real PKI / HSM / revocation integrations

## Current Product Shape

Frontend routes available:
- `/`
- `/login`
- `/dashboard`
- `/admin`
- `/ca`
- `/clm`
- `/kms`
- `/approvals`
- `/reports`

Backend domain modules present:
- auth
- admin
- ca
- clm
- kms
- workflow
- audit
- ops
- shared/config

## High-Level Summary

The repo is no longer a minimal Spring Boot demo. It is now a staged admin portal scaffold for:
- user and tenant administration
- certificate authority operations
- enrollment and certificate lifecycle flows
- approval workflow scaffolding
- audit-chain visibility

The main remaining gap is that core infrastructure behavior is still simulated and in-memory.
