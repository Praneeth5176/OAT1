# Project Structure Overview

This document explains the structure of the `demo` project and the purpose of the main files and folders.

The repository contains three major parts:

1. A Spring Boot backend
2. A React/Vite frontend prototype
3. A Spring-served static multi-page portal under `src/main/resources/static`

The backend is the core runtime. It exposes the APIs, owns the database model, and serves static assets. The React app exists as a separate frontend code path, while the static portal is the more complete module-by-module UI already integrated into Spring Boot.

## High-Level Layout

```text
demo/
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── pom.xml
├── package.json
├── vite.config.js
├── mvnw
├── mvnw.cmd
├── .mvn/
├── src/
├── docs/
├── docker/
├── data/
├── target/
├── node_modules/
└── misc project docs/files
```

## Top-Level Files

### Container and runtime

- `Dockerfile`
  - Builds the Spring Boot application inside Docker and produces a runtime image.
  - Uses a multi-stage build: Maven package in the build stage, JRE-only image in the runtime stage.
  - The container runs the Spring Boot jar and exposes the application port.

- `docker-compose.yml`
  - Defines the Docker Compose stack.
  - Runs the application container and Postgres together.
  - Configures the app to connect to the Postgres service using container networking.

- `.dockerignore`
  - Prevents unnecessary files from being copied into the Docker build context.
  - Excludes generated/build folders and local-only files like `target`, `node_modules`, `.idea`, and database files.

### Build and dependency management

- `pom.xml`
  - Main backend build file for Maven.
  - Declares Spring Boot, JPA, Flyway, PostgreSQL, H2, SpringDoc, validation, BouncyCastle, and test dependencies.

- `package.json`
  - Frontend package manifest for the React/Vite app.
  - Declares React, React Router, Axios, and Vite-related packages.

- `package-lock.json`
  - Locks exact frontend dependency versions.

- `vite.config.js`
  - Build/dev-server config for the React frontend.

- `mvnw`, `mvnw.cmd`, `.mvn/`
  - Maven Wrapper scripts and metadata.
  - Lets the project build without requiring a globally installed Maven.

### Repo and local project metadata

- `.gitignore`
  - Files and directories Git should ignore.

- `.gitattributes`
  - Git attribute settings.

- `demo.iml`, `.idea/`
  - IntelliJ project metadata.
  - Useful locally, not part of application runtime.

### Documentation and reference materials

- `README.md`
  - General project readme.

- `FILE_INVENTORY.md`
  - File inventory/reference notes.

- `FRONTEND_STAGE1.md`
  - Frontend planning/implementation notes.

- `HELP.md`
  - Auxiliary project notes.

- `docs/`
  - Status, capabilities, implementation notes, and archived design docs.

- `Isuzu_Requirement Specification Document-V3.2-13th March.docx`
  - Source requirement/reference document.

- `mine/`
  - Local reference materials and working files.
  - Not part of the runtime application.

### Local database and generated output

- `data/`
  - Local H2 database files and seed data.
  - Used for non-Postgres local testing or previous runs.

- `target/`
  - Generated backend build output from Maven.
  - Contains compiled classes, reports, and packaged artifacts.

- `node_modules/`
  - Installed frontend dependencies.

## Source Code Layout

```text
src/
├── main/
│   ├── java/
│   └── resources/
├── test/
├── App.jsx
├── App.css
├── main.jsx
├── components/
├── contexts/
├── layouts/
└── pages/
```

`src/` contains both frontend and backend code. This is slightly unusual but manageable:

- `src/main/java` contains the Spring Boot backend
- `src/main/resources` contains backend configuration and static files
- `src/test` contains backend tests
- `src/*.jsx`, `src/components`, `src/layouts`, `src/pages` contain the React frontend prototype

## React Frontend Prototype

This is a separate frontend code path built with Vite and React. It appears to be an earlier or parallel UI implementation. Some auth calls use Axios, while some views use the browser `fetch` API.

### Entry and app shell

- `src/main.jsx`
  - React entry point.
  - Mounts the app into the browser DOM.

- `src/App.jsx`
  - Main application component.
  - Typically sets up routing and high-level layout.

- `src/App.css`
  - Global app-level styles for the React path.

### Components

- `src/components/LoadingSpinner.jsx`
  - Reusable spinner/loading UI component.

- `src/components/LoadingSpinner.css`
  - Styling for the spinner component.

- `src/components/ProtectedRoute.jsx`
  - Route guard wrapper.
  - Restricts access to routes unless the user/session is available.

### Context

- `src/contexts/AuthContext.jsx`
  - Central auth/session context for the React app.
  - Handles login state, session persistence, and auth API calls.
  - Uses Axios for login and MFA-related requests.

### Layouts

- `src/layouts/PortalLayout.jsx`
  - Shared page shell for the React UI.
  - Wraps the sidebar, topbar, and main page content.

- `src/layouts/PortalLayout.css`
  - Layout styling.

- `src/layouts/Sidebar.jsx`
  - Sidebar navigation for the React app.

- `src/layouts/Sidebar.css`
  - Sidebar styling.

- `src/layouts/Topbar.jsx`
  - Top header for session/user info and actions.

- `src/layouts/Topbar.css`
  - Topbar styling.

### Pages

- `src/pages/DashboardPage.jsx`
  - Dashboard screen for the React app.
  - Fetches dashboard data from backend endpoints and renders summary cards.

- `src/pages/DashboardPage.css`
  - Dashboard styling.

- `src/pages/LoginPage.jsx`
  - React login page UI.

- `src/pages/LoginPage.css`
  - Login page styles.

## Spring Boot Backend

```text
src/main/java/com/example/demo/
├── DemoApplication.java
├── admin/
├── audit/
├── auth/
├── ca/
├── clm/
├── config/
├── kms/
├── ops/
├── reports/
├── revocation/
├── shared/
└── workflow/
```

The backend is organized by business domain. Most domains follow the same pattern:

- `Controller`
  - Defines HTTP endpoints
- `Service`
  - Implements business logic
- `Entity`
  - Maps Java objects to database tables
- `Repository`
  - Spring Data JPA access layer

### Application bootstrap

- `src/main/java/com/example/demo/DemoApplication.java`
  - Main Spring Boot entry point.
  - Starts the application context, embedded Tomcat, and auto-configured components.

## Backend Modules

### `admin/`

Purpose:
- Manages portal users, tenants, audit trails, and admin-facing controls.

Files:
- `AdminController.java`
  - Exposes admin APIs.
  - Likely handles tenant/user management and admin console data retrieval.

- `AdminService.java`
  - Contains admin business rules.
  - Coordinates repositories and audit logging.

- `AdminUserEntity.java`
  - JPA entity for admin users.

- `AdminUserRepository.java`
  - Repository for querying and persisting admin users.

- `TenantEntity.java`
  - JPA entity for tenants.
  - Important if the app is simulating tenant-scoped PKI/KMS separation.

- `TenantRepository.java`
  - Repository for tenant records.

- `AdminAuditEventEntity.java`
  - JPA entity for admin audit events.

- `AdminAuditEventRepository.java`
  - Repository for admin audit event storage.

### `audit/`

Purpose:
- Central audit logging shared across modules.

Files:
- `AuditLogService.java`
  - Shared service used by other domains to append audit records.

- `AuditRecordEntity.java`
  - Database representation of a generic audit record.

- `AuditRecordRepository.java`
  - Repository for stored audit records.

### `auth/`

Purpose:
- Authentication, session bootstrap, and possibly MFA flows.

Files:
- `AuthController.java`
  - REST endpoints for login/session operations.

- `AuthService.java`
  - Implements auth validation, session handling, and MFA/business logic.

### `ca/`

Purpose:
- Certificate Authority management.
- Certificate profiles, CA metadata, and integration with a simulated CA provider.

Files:
- `CaController.java`
  - CA endpoints for UI/API usage.

- `CaService.java`
  - CA business logic and orchestration.

- `CertificateAuthorityEntity.java`
  - CA database model.

- `CertificateAuthorityRepository.java`
  - CA persistence access.

- `CertificateProfileEntity.java`
  - Certificate profile database model.

- `CertificateProfileRepository.java`
  - Profile persistence access.

Provider subpackage:
- `provider/CertificateAuthorityProvider.java`
  - Abstraction for CA operations.

- `provider/SimulatedCertificateAuthorityProvider.java`
  - Simulated implementation used in this demo instead of a real CA.

### `clm/`

Purpose:
- Certificate lifecycle management.
- Enrollment requests, approval, issuance, lifecycle changes, inventory, and certificate state.

Files:
- `EnrollmentController.java`
  - Main CLM/enrollment API surface.
  - Includes request handling for issue/approve/list/detail and lifecycle operations.

- `EnrollmentService.java`
  - Core lifecycle logic.
  - Likely the most important class in the CLM domain.
  - Handles request creation, approval, certificate issuance, renew/rekey/revoke/suspend/activate workflows, and summary/report data.

- `EnrollmentRequestEntity.java`
  - Enrollment request table model.

- `EnrollmentRequestRepository.java`
  - Repository for enrollment requests.

- `CertificateEntity.java`
  - Issued certificate table model.

- `CertificateRepository.java`
  - Repository for certificate data.

- `PendingCertificateOperationEntity.java`
  - Represents pending lifecycle actions awaiting completion or approval.

- `PendingCertificateOperationRepository.java`
  - Repository for pending certificate operations.

- `V15__.sql`
  - SQL-looking artifact inside Java source tree.
  - This is unusual and probably misplaced or legacy.
  - It should normally live under Flyway migrations if still needed.

### `config/`

Purpose:
- Shared app configuration.

Files:
- `OpenApiConfig.java`
  - Configures Swagger/OpenAPI docs.

- `PlatformProperties.java`
  - Binds custom application properties for PKI/KMS/operational settings.

- `WebRoutesConfig.java`
  - Configures web routes and static/resource handling.
  - Useful when the backend serves UI pages directly.

### `kms/`

Purpose:
- Key management functionality.
- Keys, policies, crypto operations, approvals, and simulated HSM-backed behavior.

Files:
- `KmsController.java`
  - Portal-facing KMS endpoints.

- `KmsApiController.java`
  - External or API-style KMS endpoints.
  - Likely used for a more integration-like API path.

- `KmsService.java`
  - Core KMS business logic.
  - Manages key creation, key lifecycle, policy binding, crypto operations, alerts, approval workflows, and some certificate-related KMS support.

- `KmsKeyEntity.java`
  - KMS key table model.

- `KmsKeyRepository.java`
  - Repository for keys.

- `KmsPolicyEntity.java`
  - KMS policy table model.

- `KmsPolicyRepository.java`
  - Repository for policies.

- `KmsCryptoOperationEntity.java`
  - Tracks crypto operation activity/state.

- `KmsCryptoOperationRepository.java`
  - Repository for crypto operations.

- `CertificateIssueRequest.java`
  - DTO for certificate issue requests involving KMS operations.

- `CertificateIssueResponse.java`
  - DTO for certificate issue responses.

#### `kms/hsm/`

Purpose:
- Simulated HSM abstraction layer.

Files:
- `HsmProvider.java`
  - Interface for HSM operations.

- `SimulatedHsmProvider.java`
  - Demo implementation replacing a real HSM.

- `HsmKeyHandle.java`
  - Model/handle returned when keys are created or referenced.

- `HsmKeySpec.java`
  - Input spec describing key generation/import characteristics.

#### `kms/security/`

Purpose:
- Security rules for KMS API exposure.

Files:
- `KmsApiSecurityConfig.java`
  - Security configuration for KMS API endpoints.

- `KmsApiSecurityInterceptor.java`
  - Runtime interceptor for validating requests.
  - Likely checks mTLS-style headers, scopes, or API constraints.

- `KmsSecurityProperties.java`
  - Property binding for KMS security requirements.

### `ops/`

Purpose:
- Operational/health/status views and summaries.

Files:
- `OperationsController.java`
  - Exposes operational endpoints.

- `OperationsService.java`
  - Aggregates system health, status summaries, and operational metrics.

### `reports/`

Purpose:
- Generated reports and scheduled reporting.

Files:
- `ReportsController.java`
  - Reporting endpoints.

- `ReportsService.java`
  - Reporting logic and data aggregation.

- `GeneratedReportEntity.java`
  - Stored/generated report metadata.

- `GeneratedReportRepository.java`
  - Repository for generated reports.

- `ScheduledReportEntity.java`
  - Scheduled report model.

- `ScheduledReportRepository.java`
  - Repository for report scheduling records.

### `revocation/`

Purpose:
- Simulated OCSP/CRL behavior and revocation publishing.

Files:
- `CrlPublisher.java`
  - CRL publishing abstraction.

- `OcspPublisher.java`
  - OCSP publishing abstraction.

- `SimulatedCrlPublisher.java`
  - Demo implementation of CRL publishing.

- `SimulatedOcspPublisher.java`
  - Demo implementation of OCSP publishing.

### `shared/`

Purpose:
- Shared utilities and common cross-domain models.

Files:
- `ApiExceptionHandler.java`
  - Global exception-to-response mapper.

- `IdFactory.java`
  - Utility to generate IDs in a consistent way.

- `PrincipalEntity.java`
  - Shared principal/identity model.

- `PrincipalRepository.java`
  - Principal persistence access.

- `PrincipalService.java`
  - Shared identity/principal business logic.

- `SpecController.java`
  - Exposes requirement/spec-related information to the UI/API.

### `workflow/`

Purpose:
- Approval workflow engine for sensitive actions.
- Used by CA, CLM, KMS, and possibly policies/admin operations.

Files:
- `ApprovalWorkflowController.java`
  - Workflow APIs for list/detail/approve/reject/etc.

- `ApprovalWorkflowService.java`
  - Orchestrates the approval state machine and action execution.

- `ApprovalWorkflowEntity.java`
  - Workflow header record.

- `ApprovalWorkflowRepository.java`
  - Workflow repository.

- `ApprovalActionEntity.java`
  - Individual approval action record.

- `ApprovalActionRepository.java`
  - Repository for approval actions.

## Backend Configuration and Migrations

### Application properties

- `src/main/resources/application.properties`
  - Base application config.
  - Defines app name, default profile, server port, Flyway settings, datasource defaults, OpenAPI paths, and custom platform properties.

- `src/main/resources/application-postgres.properties`
  - Postgres-specific overrides.
  - Uses environment-variable-friendly datasource configuration.

- `src/main/resources/application-h2.properties`
  - H2/local DB overrides.
  - Useful for local fallback or tests outside Postgres.

### Flyway migrations

Folder:
- `src/main/resources/db/migration/`

Files:
- `V1__initial_schema.sql`
  - Initial database schema.

- `V2__approval_workflows.sql`
  - Adds workflow tables.

- `V3__clm_tables.sql`
  - Adds CLM schema.

- `V4__drop_clm_state.sql`
  - Cleans up earlier CLM state model.

- `V5__kms_tables.sql`
  - Adds KMS schema.

- `V6__drop_kms_state.sql`
  - Removes older KMS state structures.

- `V7__ca_tables.sql`
  - Adds CA schema.

- `V8__drop_ca_state.sql`
  - Removes older CA state structures.

- `V9__reports_tables.sql`
  - Adds reporting tables.

- `V10__drop_reports_state.sql`
  - Cleans up older reporting-state model.

- `V11__cleanup_legacy_state_tables.sql`
  - Legacy cleanup migration.

- `V12__add_foreign_keys.sql`
  - Adds FK relationships and integrity constraints.

- `V13__link_admin_audit_and_kms_tenants.sql`
  - Links admin/audit/KMS data to tenants.

- `src/main/java/db/migration/V14__normalize_principals_and_join_tables.java`
  - Java-based Flyway migration.
  - Used when migration logic is more complex than plain SQL.

## Spring-Served Static Portal

This is the more integrated browser UI path. The backend serves these files directly. They call backend APIs using same-origin requests.

```text
src/main/resources/static/
├── app.css
├── common.js
├── index.html
├── favicon.ico
├── stage1-dashboard.js
├── placeholder-page.js
├── admin/
├── approvals/
├── ca/
├── clm/
├── dashboard/
├── kms/
├── login/
├── register/
├── reports/
└── dist/
```

### Shared static files

- `app.css`
  - Shared stylesheet across static pages.
  - Defines shell, cards, forms, tables, badges, and overall page design.

- `common.js`
  - Shared runtime utilities for the static portal.
  - Handles:
    - shared API wrapper
    - session storage helpers
    - sidebar and topbar rendering
    - toasts
    - table rendering
    - common UI helpers

- `index.html`
  - Main static landing page.
  - Gives module entry points into the portal.

- `favicon.ico`
  - Site icon.

- `stage1-dashboard.js`
  - Dashboard-specific data loading/rendering for the static dashboard path.

- `placeholder-page.js`
  - Placeholder support for partially implemented pages.

### Static module pages

Each module usually has:
- `index.html` for layout and markup
- a matching JS file for browser logic and backend API integration

#### `login/`
- `index.html`
  - Static login page.
- `login.js`
  - Handles login submission and session storage.

#### `register/`
- `index.html`
  - Static registration page.
- `register.js`
  - Handles registration behavior.

#### `dashboard/`
- `index.html`
  - Dashboard screen.
  - Loads summary and module highlights.

#### `admin/`
- `index.html`
  - Admin module page layout.
- `admin.js`
  - Admin page behavior, data fetching, and actions.

#### `ca/`
- `index.html`
  - CA management UI layout.
- `ca.js`
  - CA page data loading and actions.

#### `clm/`
- `index.html`
  - Certificate/CLM UI page.
  - Contains enrollment request forms, request detail area, inventory, lifecycle operations, and revocation status sections.

- `clm.js`
  - Browser-side CLM logic.
  - Loads summaries, requests, certificate inventory, revocation state, request approval, certificate detail/history, and lifecycle actions.

#### `kms/`
- `index.html`
  - KMS UI page.
  - Contains key, policy, operation, approval, and alert sections.

- `kms.js`
  - Browser-side KMS logic.
  - Loads keys, policies, crypto operations, workflows, and alerts.

#### `approvals/`
- `index.html`
  - Approval workflow UI.
- `approvals.js`
  - Loads and manages pending workflow actions.

#### `reports/`
- `index.html`
  - Reports UI.
- `reports.js`
  - Loads summaries and report-related data/actions.

### `static/dist/`

- Contains built frontend assets.
- These are generated/minified outputs and should generally not be treated as source of truth for manual editing.

## Tests

```text
src/test/
├── java/com/example/demo/
└── resources/
```

### Test classes

- `DemoApplicationTests.java`
  - Basic application context startup test.

- `admin/AdminAuthControllerTests.java`
  - Tests authentication/admin-related endpoints or flows.

- `ca/CaControllerTests.java`
  - Tests CA endpoints and expected behavior.

- `clm/EnrollmentControllerTests.java`
  - Tests enrollment and certificate lifecycle endpoints.

- `kms/KmsApiControllerTests.java`
  - Tests KMS API behavior.

- `reports/ReportsControllerTests.java`
  - Tests reporting endpoints.

- `workflow/ApprovalWorkflowControllerTests.java`
  - Tests approval workflow endpoints and flow behavior.

### Test resources

- `src/test/resources/application.properties`
  - Test-specific Spring configuration.

- `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`
  - Mockito plugin configuration.

## Docker-Specific Project Files

```text
docker/
└── postgres/
    └── init/
        └── 001-init.sql
```

- `docker/postgres/init/001-init.sql`
  - Initialization script run by the Postgres container on first startup.
  - Currently minimal; Flyway handles the actual application schema migrations.

## Other Project Files

- `schema.sql`
  - Database-related SQL artifact/reference file.
  - May represent an earlier or auxiliary schema snapshot.

- `LAUNCH.sh`
  - Convenience launch script.

- `index.html`
  - Top-level file outside `src/main/resources/static`.
  - Most likely part of local frontend setup or an earlier Vite entry path.

- `readme1.md`
  - Additional notes.

## Practical Mental Model

If you want to understand the system quickly, think about it in this order:

1. `DemoApplication.java`
   - starts everything
2. `application.properties` and profile files
   - decide ports, DB, and runtime behavior
3. Controllers
   - define what endpoints exist
4. Services
   - contain the real domain logic
5. Entities and repositories
   - define persistence
6. `src/main/resources/static`
   - the main module-based portal UI path served by Spring
7. React `src/*.jsx`
   - a parallel frontend implementation/prototype
8. Flyway migrations
   - define how the DB evolves

## Most Important Files to Read First

If someone new joins the project, these are the best starting points:

- `pom.xml`
- `src/main/java/com/example/demo/DemoApplication.java`
- `src/main/resources/application.properties`
- `src/main/java/com/example/demo/clm/EnrollmentService.java`
- `src/main/java/com/example/demo/kms/KmsService.java`
- `src/main/java/com/example/demo/workflow/ApprovalWorkflowService.java`
- `src/main/resources/static/common.js`
- `src/main/resources/static/clm/clm.js`
- `src/main/resources/static/kms/kms.js`
- `docker-compose.yml`
- `Dockerfile`

## Suggested Cleanup Areas

A few structural points worth noting:

- The repo contains both a React app and a static Spring-served portal, which can confuse ownership of the UI.
- `src/main/java/com/example/demo/clm/V15__.sql` looks misplaced.
- `target/` contains generated assets that should not be treated as source files.
- `static/dist/` contains built/minified frontend artifacts and should usually be regenerated rather than edited manually.

