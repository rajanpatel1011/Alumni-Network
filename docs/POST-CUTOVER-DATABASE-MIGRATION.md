# Post-Cutover Database Migration

## Status and purpose

This specification records planned schema and data changes deferred from the Servlet/JSP-to-Spring Boot migration. The application migration is complete; this document tracks follow-up work to bring the production database schema fully in line with the migrated application and to remove local-only compatibility patches.

- **Overall status:** Pending
- **Prerequisite:** Servlet/JSP-to-Spring Boot migration is complete (see `SERVLET-JSP-TO-SPRING-BOOT-THYMELEAF-MIGRATION.md`).

## Background

The active Servlet/JSP migration kept the existing production MySQL schema unchanged by design. Two local-only compatibility patches fill gaps between the historical SQL dump and what the migrated application requires at runtime:

| Patch file | Columns added | Required by |
|---|---|---|
| `database/migrations/001-phase1-email-verification.sql` | `member.verification_code`, `member.verified` | `RegistrationDAO` — email verification flow |
| `database/migrations/002-phase3-event-visibility.sql` | `events.flag` | `EventDAO` — event visibility controls |

These patches are applied automatically by the local Docker Compose database service on first initialization. They are **not** applied to the production database, which means:

- The production event visibility feature cannot be enabled until the `events.flag` column is added.
- The registration email verification flow depends on `member.verification_code` and `member.verified` being present in production.

## Production migration tasks

- [ ] Verify that `member.verification_code` and `member.verified` already exist in production, or apply `001-phase1-email-verification.sql` with a live schema migration window.
- [ ] Apply the `events.flag` addition (from `002-phase3-event-visibility.sql`) to production during a maintenance window; enable the event visibility feature only after this migration completes.
- [ ] Confirm that `RegistrationDAO` and `EventDAO` queries work against the patched production schema before enabling member self-registration and event visibility in production.
- [ ] After both patches are live, remove the local-only patch notes from README and this document, and close out this specification.

## Out of scope

- Redesigning tables, changing column types, or migrating data content.
- Switching from MySQL to another database engine.
- Replacing JDBC DAOs with JPA or another ORM.

## Change log

| Date | Update |
|---|---|
| 2026-11-28 | Created as a follow-up to the completed Servlet/JSP-to-Spring Boot migration. Recorded the two local-only schema compatibility patches and the production migration steps required before enabling email verification and event visibility in production. |
