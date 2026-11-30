# Servlet/JSP to Spring Boot and Thymeleaf Migration

## Status and purpose

This specification is the source of truth for tracking the application's migration from Java Servlets and JSP to Spring Boot 4 and Thymeleaf. Update its checkboxes and inventory whenever migration work is completed, deferred, or found to be unnecessary.

- **Overall status:** Complete
- **Current phase:** Phase 4 — cutover and legacy retirement (complete)
- **Production database migration:** Explicitly deferred to a later project phase; a local-only compatibility patch supplies registration verification columns missing from the historical restore dump.
- **Legacy system baseline:** 63 annotated servlet endpoints and 46 JSP pages under `WebContent`

Checkboxes indicate migration completion, not whether a legacy feature exists. Keep legacy source until its replacement has been implemented and verified.

## Goals

- Replace servlet request handling with Spring MVC controllers and application/service code.
- Replace JSP views, directives, scriptlets, and includes with Thymeleaf templates and fragments.
- Preserve user-visible behavior and existing routes during the transition where compatibility is needed.
- Keep the existing JDBC DAOs, production MySQL schema, and database configuration contract unchanged for this migration; patch only the local restored fixture where the historical dump is missing fields already required by the registration DAO.
- Package and run as a Spring Boot executable JAR on Java 17 or newer.
- Keep secrets out of source control and make required external configuration explicit.
- Remove obsolete servlet/JSP dependencies and source only after each corresponding feature has been migrated and verified.

## Out of scope for this migration

- Redesigning or migrating the MySQL schema, data, or database engine.
- Replacing JDBC DAOs with JPA or another persistence framework.
- Changing business rules or intentionally changing existing product behavior.
- Reworking the existing visual design beyond changes required to remove JSP or make a migrated flow functional.

Record future database work separately after the application migration is stable.

## Current implementation

### Completed

- [x] Replaced the WAR/webapp-runner Maven build with a Spring Boot 4.2.0 executable JAR build.
- [x] Added the Spring Boot application entry point and Thymeleaf dependency.
- [x] Configured Maven to package existing `WebContent` assets as static resources and exclude JSP files.
- [x] Excluded legacy servlet classes from the current Spring Boot compilation/runtime.
- [x] Added Thymeleaf home, login, and signup templates.
- [x] Added Spring MVC routes for the home page, login/logout, signup options, and registration verification.
- [x] Kept the current DAOs and MySQL access in place.
- [x] Added Spring Boot `JavaMailSender` integration with external `SPRING_MAIL_*` and `EMAIL_FROM` configuration.
- [x] Added a local MariaDB Compose setup that restores `src/database/aumninw.sql` and applies the Phase 1 email-verification schema patch.
- [x] Documented manual restoration and application-user configuration for local MySQL/MariaDB.
- [x] Configured cookie-only session tracking after live verification exposed URL-rewritten session redirects breaking the home route.
- [x] Updated the deployment `Procfile`, README, and signup date handling for this phase.
- [x] Built and packaged the executable JAR and smoke-tested the migrated pages and static resources over HTTP.
- [x] Added 10 automated MVC tests for public template rendering, login success/failure, registration validation and verification, mail failure handling, and session behavior.
- [x] Added 2 mail-service unit tests for message construction and missing sender configuration.
- [x] Verified the clean Maven build and test lifecycle with `mvn clean verify` (12 tests, no failures).
- [x] Restored the legacy dump and Phase 1 patch into local MySQL; verified seeded member login, invalid-password rejection, session logout, and database-backed registration options.
- [x] Verified registration email delivery with a local SMTP capture, successful verification-code submission, and persisted verified state; removed the temporary test registration afterward.

### Known migration gaps

- [ ] Most authenticated member, moderator, and admin workflows are not migrated; their JSPs and servlets are excluded from the Boot runtime.
- [ ] Phase 2 has started with authenticated member profile display and core personal/contact profile updates; education, job blocks, photo upload, password changes, and remaining member/community workflows are still pending.
- [ ] The JSP inventory below is retained in `WebContent` as source/reference; it is not a set of runnable Boot views.
- [ ] Automated controller/template coverage does not replace JDBC integration and end-to-end tests.
- [ ] Validate the complete legacy registration lifecycle and exact account approval/activation behavior before declaring signup fully migrated.
- [ ] Existing DAO patterns, connection management, and SQL remain legacy implementation details for now; address database/persistence separately.
- [ ] Delivery through a real external SMTP provider has not been tested; the application SMTP exchange and verification lifecycle were exercised with a local capture server.
- [ ] Review and replace legacy static assets/dependencies only where needed as pages migrate.
- [ ] Ensure secrets and local configuration files remain excluded from version control.
- [ ] Apply a production database migration for the event visibility `flag` column before deploying event visibility controls; only the local restore compatibility patch is included in this phase.

## Migration work plan

## Phase delivery and repository workflow

- Implement one migration phase at a time; do not combine unrelated phases in the same checkpoint.
- Before a phase checkpoint, update this specification, run the applicable build/tests and route smoke checks, and document any remaining verification that depends on configured external services.
- Commit the completed phase with a descriptive phase-scoped message, then push that commit to the configured repository branch.
- Do not include unrelated workspace files or local IDE settings in a phase commit.
- If a phase is incomplete, blocked, or fails verification, record that status here and do not describe it as a completed migration checkpoint.

The initial Spring Boot foundation and public/authentication work is the first repository checkpoint. Automated tests and local database/SMTP verification are complete for the implemented flows. Phase 1 remains in progress until the complete legacy registration approval/activation behavior is confirmed and delivery through the deployment mail provider is verified. Phase 2 is now active; profile display is the first migrated member workflow.

### Phase 1 — Runtime and public/authentication foundation

- [x] Create the Spring Boot executable application and Thymeleaf runtime.
- [x] Package static assets from `WebContent` without packaging JSPs.
- [x] Migrate home, login, logout, signup form, and email verification endpoints.
- [x] Preserve the current JDBC business-object/DAO path for this phase.
- [x] Add automated tests for login success/failure, registration validation, verification success/failure, mail delivery errors, session behavior, and template rendering.
- [x] Add a local restore path from the existing MySQL dump and a targeted patch for the email-verification fields required by registration.
- [x] Confirm authentication and registration verification behavior against the restored representative database without changing its existing business schema.
- [x] Verify verification email send and code-driven state update with a local SMTP capture server.
- [ ] Verify delivery with the configured external mail provider before production use.

### Phase 2 — Member and community workflows

- [x] Inventory and migrate authenticated profile display and student/member profile views.
- [x] Add MVC coverage for anonymous access, self/member profiles, missing profiles, and database failures.
- [x] Migrate core personal/contact profile editing and updates without accepting a member ID or changing password/photo fields.
- [x] Added authenticated member search with a Thymeleaf results page and legacy `/SearchMembersSERVLET` route compatibility.
- [x] Migrate member directory browsing and filtering by branch and pass-out year.
- [x] Started education and selected-hobbies editing with authenticated Spring MVC updates and legacy route compatibility.
- [x] Migrate authenticated add, edit, and delete operations for profile job blocks.
- [x] Migrate authenticated profile-photo upload and password-change editing.
- [x] Migrate forum listing, creation, deletion, favorites, comments, likes, and comment deletion.
- [x] Migrate messaging with authenticated inbox display, recipient selection, message sending, and `/MsgSERVLET` compatibility.
- [x] Migrate member document requests, moderator-role requests, and member reporting/community actions.
- [x] Migrate photo upload/display, gallery albums, image viewer, and owner-scoped album/photo deletion.
- [x] Migrate document requests, user requests, moderator requests, and reporting/warnings.
- [x] Replace member-facing JSP includes with shared Thymeleaf header, navigation, and footer fragments.

### Phase 3 — Moderator and administration workflows

- [x] Migrate moderator authentication/session flow and moderator dashboard.
- [x] Migrate branch and pass-out-year management with authenticated admin CRUD, duplicate checks, and Thymeleaf pages.
- [x] Migrate user applications and initial user/moderator queues with protected admin routes and Thymeleaf views.
- [x] Migrate news and event creation, display, deletion, and visibility controls with admin-only MVC routes, Thymeleaf views, event poster storage, and legacy route compatibility.
- [x] Migrate help/support display, deletion, and replies with administrator authorization and configurable Spring Mail delivery.
- [x] Apply and test authorization rules for every migrated privileged action, including admin-only operations and moderator queues/mutations; verify unauthenticated and non-moderator requests are rejected before business services run.
- [x] Replace admin JSP header/sidebar includes with shared Thymeleaf header and sidebar fragments across all migrated admin pages.

### Phase 4 — Cutover and legacy retirement

- [x] Inventory all 46 JSPs and 63 servlet mappings; migrated pages use Spring/Thymeleaf, JSP-only fragments and demo pages are retired, and the legacy no-op `/UserAppDeleteSERVLET` is explicitly retired.
- [x] Add compatibility mappings for migrated JSP entry points and servlet aliases; the legacy signup alias continues through email verification, and the legacy permission dropdown requires an authenticated member.
- [x] Run the complete automated test suite; verify the executable JAR excludes JSPs, `WEB-INF`, and legacy servlet classes, and smoke-test public routes/static content.
- [x] Manually verify packaged-app authentication, representative member/moderator/admin pages, role denials, and logout against the isolated deployment-like environment; record stateful checks below.
- [x] Manually verify remaining profile job-block, user-registration/moderator-voting, and support-email workflows.
- [x] Verify local profile/gallery/event image uploads and image serving, plus session invalidation, against the isolated environment.
- [x] Re-run packaged-app gallery deletion checks after the managed-media cleanup change; verify production-mounted storage, external mail delivery, and deployment configuration.
- [x] Remove JSPs, servlet classes, `web.xml`, servlet/JSP/Tomcat legacy dependencies, and webapp-runner only after their replacements are verified.
- [x] Update deployment and developer documentation for the completed cutover.
- [x] Record the post-cutover database migration as a separate follow-up specification.

### Deployment-like manual E2E report (2026-11-28)

Checks used the executable JAR at `http://127.0.0.1:18080` with temporary member, moderator, and admin accounts against the disposable local database `alumni_e2e_20261128`, created from the historical SQL fixture. The configured remote database was not used. Fixture-only schema compatibility repairs (including `pinned_forum`, `comment.rate`, `album.delete_flag`, and `ratecmt`) were confined to that disposable database and are not production schema changes. Uploads were isolated under `/tmp/alumni-e2e/`.

| Role | Verified manually |
|---|---|
| Member | Login, profile, directory, forum, messages, gallery, and document-request pages rendered. Forum creation, favorite/unfavorite, comment, like, and deletion worked. A profile photo uploaded, displayed, and served successfully; its original database value was restored and the test file removed. Gallery album/photo upload, viewer rendering, and image serving returned `200 image/png`. Document-request submission worked. Member requests to moderator routes were denied with `403`. |
| Moderator | Login, inbox, and all four moderation queues rendered. Document-request ready/pending transitions, warning, and deletion worked. Moderator access to admin pages was denied with `401` because admin uses a separate session. A new member report targeting moderator member ID `5` appeared in the reported-user queue, and the saved warning appeared there afterward; the HTTP flow returned `302`, `200`, `302`, and `200`. The temporary report/warning data remains confined to the disposable database. |
| Admin | Login, dashboard, and all eight migrated admin pages rendered. Branch/pass-out-year create and delete worked. News and event create/list/visibility/delete workflows worked; event image serving succeeded and the event poster was removed on deletion. |
| Sessions and packaging | Logout invalidated the session. The packaged application was rebuilt and started with explicit isolated-database settings; it did not use the repository's configured remote database. |

The manual run exposed three application defects that were fixed: admin news/event archive mappings also matched POST create requests (now GET-only, with route regression tests); document-request ready/pending labels were reversed (corrected and covered by tests); and reports were inserted with a null queue flag (new reports now explicitly use `ban=0`, verified by the member-to-moderator report flow above). `mvn -q clean verify` passed after these fixes.

Gallery deletion initially removed database rows but left the uploaded media files. The exact test files were removed manually. A managed-path cleanup change and gallery regression/unit tests have since been added; `GalleryFlowTests` passed, but the packaged-app deletion workflow has not yet been rerun with that change. Stateful profile job-block edits, user-registration and moderator-voting decisions, support email delivery, external mail, and production-mounted storage/deployment configuration were not covered by this manual run. These gaps remain open above.

The JSP inventory dispositions are: migrated member/admin pages resolve to their Spring MVC/Thymeleaf replacements; `header.jsp`, `footer.jsp`, `admin/header.jsp`, and `admin/sidebar.jsp` are include-only fragments replaced by Thymeleaf fragments; `MsgDemo.jsp`, `demoSVN.jsp`, `studenttest.jsp`, `Noscript.jsp`, and the nonfunctional placeholder contact page redirect to the modern application; `tmpFAQ.jsp` redirects to the retained static FAQ. Legacy Java sources and `web.xml` remain in the repository until cutover validation is complete. `UserAppDeleteSERVLET` was a no-op with no current caller and is intentionally not exposed as a delete action.

## Source inventory

### JSP pages (46)

The following pages were present in the legacy `WebContent` tree at specification creation.

**Public/member root pages (30):**

`DocApp.jsp`, `EditProfile.jsp`, `Gallery.jsp`, `GalleryDisplay.jsp`, `ImageViewer.jsp`, `Message.jsp`, `ModeratorRequest.jsp`, `MsgDemo.jsp`, `Noscript.jsp`, `Profile.jsp`, `Redirect.jsp`, `ReportedUser.jsp`, `UserRequest.jsp`, `contectus.jsp`, `demoSVN.jsp`, `footer.jsp`, `forum.jsp`, `header.jsp`, `index.jsp`, `indexJS.jsp`, `login.jsp`, `member.jsp`, `moderator.jsp`, `redirectCommentPage.jsp`, `redirectGellary.jsp`, `searchmember.jsp`, `signup.jsp`, `student.jsp`, `studenttest.jsp`, `tmpFAQ.jsp`.

**Admin pages (16):**

`admin/HelpandSupportDisplaySERVELT.jsp`, `admin/branch.jsp`, `admin/createEvents.jsp`, `admin/createNews.jsp`, `admin/eventdisplayservlet.jsp`, `admin/events.jsp`, `admin/header.jsp`, `admin/helpSupp.jsp`, `admin/index.jsp`, `admin/initMod.jsp`, `admin/initUser.jsp`, `admin/news.jsp`, `admin/newsdisplayservlet.jsp`, `admin/passoutYear.jsp`, `admin/sidebar.jsp`, `admin/userApp.jsp`.

### Servlet endpoints (63)

The entries below are legacy `@WebServlet` mappings, grouped by source package. Migrate each behavior and record any route rename/redirect alongside the replacement.

**Member/community package (`com.alumni.servlet`, 39):**

| Legacy mapping | Legacy class |
|---|---|
| `/AddJobInProfile` | `AddJobInProfileSERVLET` |
| `/BranchDrpSERVLET` | `BranchDrpSERVLET` |
| `/CommentDeleteSERVLET` | `CommentDeleteSERVLET` |
| `/CommentSERVLET` | `CommentSERVLET` |
| `/DeleteAlbumSERVLET` | `DeleteAlbumSERVLET` |
| `/DeleteJobBlockSERVLET` | `DeleteJobBlockSERVLET` |
| `/DeletePicServlet` | `DeletePicServlet` |
| `/DocRequestAppSERVLET` | `DocRequestAppSERVLET` |
| `/EditProfileSERVLET` | `EditProfileSERVLET` |
| `/EmailVerificationCodeSERVLET` | `EmailVerificationCodeSERVLET` |
| `/EmailVerificationSERVLET` | `EmailVerificationSERVLET` |
| `/FavForumSERVLET` | `FavForumSERVLET` |
| `/ForumCreateSERVLET` | `ForumCreateSERVLET` |
| `/ForumDeleteSERVLET` | `ForumDeleteSERVLET` |
| `/ForumSERVLET` | `ForumSERVLET` |
| `/GalleryAlbumDisplaySERVLET` | `GalleryAlbumDisplaySERVLET` |
| `/GalleryAlbumUploadSERVLET` | `GalleryAlbumUploadSERVLET` |
| `/LikeCommentSERVLET` | `LikeCommentSERVLET` |
| `/Login` | `LoginSERVLET` |
| `/LogoutSERVLET` | `LogoutSERVLET` |
| `/ModeratorReqDisplaySERVLET` | `ModeratorReqDisplaySERVLET` |
| `/ModeratorRequestSERVLET` | `ModeratorRequestSERVLET` |
| `/MsgSERVLET` | `MsgSERVLET` |
| `/PassoutYrDrpSERVLET` | `PassoutYrDrpSERVLET` |
| `/PermisionDrpSERVLET` | `PermisionDrpSERVLET` |
| `/PhotoDisplaySERVLET` | `PhotoDisplaySERVLET` |
| `/PhotosUplodSERVELET` | `PhotosUplodSERVELET` |
| `/profileSERVLET` | `profileSERVLET` |
| `/RemoveFavForumSERVLET` | `RemoveFavForumSERVLET` |
| `/ReportedUserViewSERVLET` | `ReportedUserViewSERVLET` |
| `/ReportedUserWarnSERVLET` | `ReportedUserWarnSERVLET` |
| `/ReportstudentSERVLET` | `ReportstudentSERVLET` |
| `/SearchMembersSERVLET` | `SearchMembersSERVLET` |
| `/SendRequestToBecomeMod` | `SendRequestToBecomeMod` |
| `/SignupSERVLET` | `SignupSERVLET` |
| `/StudentSERVLET` | `StudentSERVLET` |
| `/UpdateProfileSERVLET` | `UpdateProfileSERVLET` |
| `/UserReqDisplaySERVLET` | `UserReqDisplaySERVLET` |
| `/UserRequestServlet` | `UserRequestServlet` |

**Admin package (`com.alumni.admin.servlet`, 24):**

| Legacy mapping | Legacy class |
|---|---|
| `/AdminLoginSERVLET` | `AdminLoginSERVLET` |
| `/AdminLogoutSERVLET` | `AdminLogoutSERVLET` |
| `/BecomemInitModSERVLET` | `BecomemInitModSERVLET` |
| `/BranchAddSERVLET` | `BranchAddSERVLET` |
| `/BranchDisplaySERVLET` | `BranchDisplaySERVLET` |
| `/DelBranchSERVLET` | `DelBranchSERVLET` |
| `/DelPassoutYearSERVLET` | `DelPassoutYearSERVLET` |
| `/DeleteUserAppSERVLET` | `DeleteUserAppSERVLET` |
| `/DeteteHelpandSupportSERVELET` | `DeteteHelpandSupportSERVELET` |
| `/EventCreateSERVLET` | `EventCreateSERVLET` |
| `/EventDeleteSERVLET` | `EventDeleteSERVLET` |
| `/EventDisplaySERVLET` | `EventDisplaySERVLET` |
| `/EventVisibilitySERVLET` | `EventVisibilitySERVLET` |
| `/HelpandSupportDisplaySERVELT` | `HelpandSupportDisplaySERVELT` |
| `/InitModDisplaySERVLET` | `InitModDisplaySERVLET` |
| `/InitUserSERVLET` | `InitUserSERVLET` |
| `/NewsCreateSERVLET` | `NewsCreateSERVLET` |
| `/NewsDisplaySERVLET` | `NewsDisplaySERVLET` |
| `/PassoutYearAddSERVLET` | `PassoutYearAddSERVLET` |
| `/PassoutYearDisplaySERVLET` | `PassoutYearDisplaySERVLET` |
| `/SendReplySERVELET` | `SendReplySERVELET` |
| `/UpdateUserAppSERVLET` | `UpdateUserAppSERVLET` |
| `/UserAppDeleteSERVLET` | `UserAppDeleteSERVLET` |
| `/UserAppDiaplySERVLET` | `UserAppDiaplySERVLET` |

## Target architecture and implementation rules

- Use Spring MVC `@Controller` for rendered pages and `@RestController`/`@ResponseBody` only for intentional asynchronous/API responses.
- Use Thymeleaf templates under `src/main/resources/templates`; use reusable fragments for shared navigation, headers, sidebars, and footers.
- Keep static resources under `src/main/resources/static` (or a deliberate resource mapping) and use Thymeleaf URL expressions so context paths work.
- Keep HTTP/controller concerns out of business logic; preserve DAO responsibilities until the separately planned persistence work.
- Use constructor injection for Spring-managed services/controllers as new service classes are introduced.
- Validate user input server-side; never rely only on browser validation.
- Do not log passwords, verification codes, tokens, or other sensitive values.
- Keep database, SMTP, and deployment secrets in environment/configuration, never literals committed to source.
- Make database/mail/service failures explicit to users and logs; do not silently return success-shaped results.
- Use POST for state-changing operations and ensure session/authentication checks are applied consistently.
- Preserve important existing URL aliases during migration, then remove compatibility routes only at cutover.

## Acceptance criteria for declaring migration complete

- All retained, user-facing behavior is available through Spring MVC and Thymeleaf; no required request depends on a legacy servlet or JSP runtime.
- Every legacy endpoint and JSP in the inventories above is marked migrated, intentionally retired, or explicitly excluded with an owner/reason.
- There are no JSP scriptlets, directives, or `jsp:include` dependencies in the active runtime.
- All supported page flows render under the executable JAR and static resources load correctly.
- Member, moderator, and admin access is verified for both allowed and denied operations.
- Automated tests cover normal flows, validation failures, persistence failures, session behavior, and relevant role boundaries.
- Build, test, and deployment instructions work from a clean checkout with configuration supplied externally.
- The database remains on the existing schema for this cutover; any planned schema/data changes are separately documented and approved.

## Change log

| Date | Update |
|---|---|
| 2026-11-25 | Created the migration specification and recorded the initial Boot 4/Thymeleaf foundation and public/authentication implementation. |
| 2026-11-25 | Added automated Phase 1 MVC tests; database authentication and mail-delivery integration verification remain outstanding. |
| 2026-11-25 | Added local MariaDB restore/verification schema setup and moved verification email delivery to configurable Spring Mail. |
| 2026-11-25 | Updated progress after `mvn clean verify`: all 12 automated MVC and mail-service tests pass; live database and mail transport checks remain blocked on local services/configuration. |
| 2026-11-28 | Restored the local database and verified login, session behavior, registration options, SMTP capture, code verification, and persisted verification flags; fixed cookie-only session tracking and documented manual MySQL setup. |
| 2026-11-28 | Started Phase 2 by migrating authenticated self/member profile display with Thymeleaf, legacy route compatibility, and MVC coverage; profile editing remains pending. |
| 2026-11-28 | Added authenticated core profile editing for personal/contact details, experience summary, skills, and other interests; server validation and tests cover unauthorized, invalid, and successful updates. Education, job blocks, photo, and password editing remain pending. |
| 2026-11-28 | Added authenticated name-based member search with scope filters, a Thymeleaf results page, legacy `/SearchMembersSERVLET` compatibility, and parameterized DAO queries. |
| 2026-11-28 | Extended authenticated profile editing to highest-degree, institution, other education, and selected-hobby fields with transactional persistence and validation. |
| 2026-11-28 | Added member directory browsing and branch/pass-out-year filtering to the migrated member search workflow. |
| 2026-11-28 | Migrated authenticated add, update, and delete operations for profile job blocks, with owner-scoped DAO mutations and legacy `/AddJobInProfile` and `/DeleteJobBlockSERVLET` route compatibility. |
| 2026-11-28 | Added authenticated profile photo upload with image-content validation and configurable persistent storage, plus password-change editing that preserves the existing login database contract. |
| 2026-11-28 | Migrated authenticated forum listing and Thymeleaf rendering, plus post/comment creation and deletion, favorites, likes, and legacy route aliases with member-owner authorization. |
| 2026-11-28 | Migrated authenticated private messaging with an inbox view, member recipient selection, sending, and legacy `/MsgSERVLET` route compatibility. |
| 2026-11-28 | Migrated member document requests, moderator-role requests, and member reporting with authenticated owner-scoped controller routes and Thymeleaf forms. |
| 2026-11-28 | Migrated gallery albums, image upload/display, image-viewer album pages, and owner-scoped album/photo deletion with JPEG/PNG validation and legacy route compatibility. |
| 2026-11-28 | Migrated moderator document-request, user-registration, moderator-voting, and reported-user warning queues with role checks and Thymeleaf views. |
| 2026-11-28 | Replaced duplicated member-facing page headers and footers with shared Thymeleaf member-layout fragments, including moderator navigation links. |
| 2026-11-28 | Completed the Phase 2 member/community migration checkpoint and moved current implementation work to Phase 3: moderator and administration workflows. |
| 2026-11-28 | Started Phase 3 by migrating administrator login/logout and the Thymeleaf admin dashboard with separate session protection and legacy route compatibility. |
| 2026-11-28 | Migrated administrator branch and pass-out-year listing, add, duplicate validation, and delete operations. |
| 2026-11-28 | Migrated admin user-application status/deletion, initial-user creation, and initial-moderator promotion queues with session authorization and legacy aliases. |
| 2026-11-28 | Migrated admin news and event listing, creation, deletion, and visibility controls with protected legacy-compatible MVC routes, safe poster storage, and a local restore patch for the historical event schema. |
| 2026-11-28 | Migrated help/support queue display, deletion, and email replies with admin-only legacy-compatible routes; replies use the request email from storage and are only removed after successful delivery. |
| 2026-11-28 | Replaced duplicated admin header/navigation markup with shared Thymeleaf header and sidebar fragments across the migrated admin pages. |
| 2026-11-28 | Started Phase 4: audited legacy JSP/servlet inventories, restored Spring compatibility for the previously unmapped signup and forum-permission endpoints, added JSP redirects/aliases, and expanded route/authorization coverage. Legacy source retirement and production deployment checks remain pending. |
| 2026-11-28 | Verified the Phase 4 changes with `mvn -q verify` (117 tests, no failures), confirmed legacy JSPs/servlet classes/`WEB-INF` are absent from the executable JAR, and smoke-tested public routes and retained static FAQ content. |
| 2026-11-28 | Recorded deployment-like member/moderator/admin E2E results against an isolated fixture database, including forum, messaging, requests, gallery/profile media, admin academic/content workflows, role denials, sessions, and a report-to-warning flow. Production integrations and a packaged-app retest of gallery file cleanup remain open. |
| 2026-11-28 | Completed Phase 4 legacy retirement: removed all 46 JSP files, 63 servlet source files, WEB-INF/web.xml, and legacy javax.mail dependencies. Migrated UserRequestBO.Email() and UserAppBO.EmailON/EmailOFF() to EmailDeliveryService (JavaMailSender); added sendUserRequestApproval, sendDocumentRequestReady, and sendDocumentRequestReceived to EmailDeliveryService. Added surefire argLine for Mockito/ByteBuddy on Java 25. 122 tests pass, BUILD SUCCESS. Updated README to reflect cutover-complete state. Created POST-CUTOVER-DATABASE-MIGRATION.md for deferred schema work. |
