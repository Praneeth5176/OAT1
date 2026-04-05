# Implementation Gaps

Related status documents:
- `docs/STATUS_OVERVIEW.md`
- `docs/WHAT_WAS_DONE.md`
- `docs/CURRENT_CAPABILITIES.md`
- `docs/NEXT_STEPS.md`

This repository now mirrors the requirement document at the API and package-structure level, but several sections of the specification depend on infrastructure or workflows that cannot be completed inside a local Spring Boot repo alone.

## Not Implemented End-to-End

- Real Cloud HSM integration for non-exportable CA, OCSP, and KMS keys
- Offline root CA ceremonies, cross-signing, and chain publication workflows
- RFC-compliant OCSP responder, CRL generation, artifact hosting, and relying-party distribution
- Full OAuth2, mTLS, FIDO2, TOTP, WAF, rate limiting at the edge, and external identity providers
- Full relational domain modeling, append-only audit storage, SIEM export, and multi-region replication
- Approval chains involving multiple human actors and separation-of-duties enforcement

## What The Code Does Instead

- Uses in-memory stores to preserve workflow state and endpoint contracts
- Persists service state snapshots into an H2 database through Spring Data JPA for restart durability
- Enforces KMS policy decisions in-process for algorithm family, key size, ECC curve, rate limits, and approval-required actions
- Requires `/kms/v1/**` requests to present simulated mTLS and OAuth2 headers before KMS operations are allowed
- Routes sign, encrypt, and decrypt actions through a simulated HSM provider so key material never appears in API responses or service state
- Validates enrollment CSR shape, proof-of-possession markers, and revocation propagation in-process rather than through a real CA/validator stack
- Models CA ceremony, sub-CA CSR generation, profile validation, and chain publication as in-process workflows with simulated provider outputs
- Models admin authentication, MFA challenge handling, bcrypt password hashing, and lockout/session rules in-memory rather than with durable IAM infrastructure
- Models approval orchestration and bulk-operation approval as in-memory workflow state without durable queues or human task inboxes
- Models report scheduling and PDF export as in-memory metadata and generated text artifacts rather than durable schedulers or binary document rendering
- Returns placeholders where certificates, CSRs, signatures, and session tokens would normally be created by secure services
- Keeps comments in service methods where the document requires external systems or ceremonies
- Exposes `/ui/implementation-gaps` so the running app reports these limitations directly

## Recommended Next Steps

1. Add a persistence layer with JPA or a document store for users, requests, certificates, and audit events.
2. Replace placeholder key handling with a real HSM/KMS provider abstraction.
3. Introduce Spring Security with JWT/OAuth2 and step-up authentication policies.
4. Implement CA, OCSP, and CRL services behind clear provider interfaces.
Status: done as simulated provider abstractions in code; real infrastructure integration still pending.
5. Add workflow orchestration for dual control, approval routing, and audit immutability.
Status: done as an in-memory approval engine with callback-based completion and hash-chained audit records; durable persistence and retries are still pending.
