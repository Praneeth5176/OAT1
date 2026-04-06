# What Was Done

This document lists the practical code changes made to turn the repo into a staged PKI / KMS portal scaffold.

## Project Restructure

The original project was expanded from a small Spring Boot certificate demo into a module-based application with:
- domain-separated backend packages
- static multi-page frontend
- route forwarding for nested frontend pages
- shared portal shell and session behavior
- staged UI coverage aligned to the requirement document

## Backend Changes

Added or expanded modules:
- `auth`
- `admin`
- `ca`
- `clm`
- `kms`
- `workflow`
- `audit`
- `ops`
- `shared`
- `config`

Implemented backend capabilities:
- direct login/session response flow
- user and tenant management endpoints
- role assignment endpoints
- admin summary and audit query endpoints
- CA inventory, detail, summary, and history endpoints
- sub-CA creation workflow endpoints
- CA chain publication and key rotation endpoints
- profile create, list, and publish endpoints
- enrollment request create, list, detail, and approval endpoints
- certificate inventory, detail, history, and lifecycle endpoints
- approval workflow engine
- hash-chained audit log service
- revocation operations status endpoint

## Frontend Changes

Added or expanded portal routes:
- `/login`
- `/dashboard`
- `/admin`
- `/ca`
- `/clm`
- `/kms`
- `/approvals`
- `/reports`

Implemented frontend capabilities:
- landing page and login page
- topbar/sidebar shell
- browser-stored session
- route protection
- admin user/tenant/audit screens
- CA inventory/detail/history screen
- profile builder and presets
- enrollment queue and request detail
- certificate inventory/detail/history
- lifecycle action console

## Stage Coverage Implemented

Stage 1:
- auth shell
- session flow
- route scaffolding

Stage 2:
- admin management
- audit visibility
- tenant handling

Stage 3:
- CA management
- profile management
- workflow-aware CA detail

Stage 4:
- enrollment
- request approval
- certificate lifecycle management

## Test and Build Work

Stabilized test execution on the current machine by adding:
- `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`

This keeps `./mvnw clean test` passing on the current JDK/runtime combination.
