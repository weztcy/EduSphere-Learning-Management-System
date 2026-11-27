# EduSphere - Learning Management System

![Project Banner](screenshots/banner.webp)

![Project Type](https://img.shields.io/badge/Project_Type-Full--Stack-blue)
![Primary Language](https://img.shields.io/badge/Primary_Language-Java_%2F_TypeScript-blue)
![Framework](https://img.shields.io/badge/Framework-Spring_Boot_%2F_Vue.js-orange)
![Runtime / Platform](https://img.shields.io/badge/Runtime_%2F_Platform-JVM_%2F_Node.js-green)
![Package Manager](https://img.shields.io/badge/Package_Manager-Maven_%2F_npm-red)
![Build Tool](https://img.shields.io/badge/Build_Tool-Maven_%2F_Vite-purple)
![Database](https://img.shields.io/badge/Database-PostgreSQL-informational)
![Project Status](https://img.shields.io/badge/Project_Status-Production--Ready-success)
![Project Year](https://img.shields.io/badge/Project_Year-2026-blue)
![License](https://img.shields.io/badge/License-MIT-yellow)

## Project Overview

EduSphere is a full-stack Learning Management System (LMS) designed to unify structured course delivery, automated and manual evaluations, assignment grading, community discussions, and verifiable digital certification within a single web workspace. Built with a Java 21 Spring Boot backend, a Vue 3 TypeScript frontend, and a PostgreSQL 17 database managed via Flyway migrations, the platform serves three distinct operational roles: Students, Instructors, and Administrators. It addresses the need for an auditable, self-hostable learning platform where curriculum progression, enrollment rule snapshots, timed assessments, private file access, and certificate issuance are enforced strictly at the server layer.

## Key Features

- **Role-Based Workspaces**: Dedicated dashboards and navigation flows for Students, Instructors, and Administrators with server-enforced access control.
- **Course Catalog & Discovery**: Publicly browsable catalog of published courses featuring full-text title/summary search, category filtering, sorting by newest or relevance, and pagination.
- **Curriculum Builder & Sequential Learning**: Modular course authoring with ordered modules and lessons supporting Text, Video, Document, Presentation, and External Link formats, plus optional sequential completion locking.
- **Enrollment Rule Snapshots**: Captures active curriculum requirements, passing thresholds, and sequential rules at enrollment time so later course revisions do not corrupt existing learner progress.
- **Timed Quizzes & Exams**: Supports single-choice, multiple-choice, boolean, and manual short-answer questions with question/option randomization, autosave, server-side expiry scheduling every 15 seconds, and configurable answer-reveal policies.
- **Versioned Assignment Submissions**: Supports text, file, or combined submissions with deadline enforcement, configurable late-submission penalties, revision history snapshots, and instructor grading or return-for-revision workflows.
- **Weighted Gradebook & Automated Certification**: Computes final weighted scores across evaluations and assignments, withholds unpublished grades from learners, automatically issues PDF certificates via Apache PDFBox upon meeting all graduation criteria, and provides public certificate verification by unique `EDU-...` code.
- **Protected Private File Storage**: Validates file uploads using Apache Tika MIME/signature inspection and ZIP structure verification for Office documents, enforces enrollment and sequential locks on downloads, and protects referenced assets from accidental deletion.
- **Course Discussions & Content Moderation**: Per-course discussion threads and replies with pinning, locking, user reporting, moderator hiding, and automated reply notifications.
- **In-App Notifications & Deadline Reminders**: Automated scheduler running every minute to send deduplicated 24-hour upcoming deadline reminders alongside notifications for enrollments, graded work, discussion replies, and issued certificates.
- **Administrative Governance & Reporting**: User role/status management, course publication review queues, category CRUD/archiving, certificate revocation, audit log search, and formula-neutralized CSV exports for enrollment reports and course analytics.

## Tech Stack

| Category | Technology | Purpose |
|---|---|---|
| Backend Language | Java | Core server-side language targeting JDK 21 |
| Backend Framework | Spring Boot | REST API controllers, dependency injection, scheduling, and mail integration |
| Data Access | Spring JDBC | Direct parameterized SQL queries and transactional persistence |
| Database | PostgreSQL | Primary relational database storing users, courses, attempts, files, and audit logs |
| Database Migrations | Flyway | Versioned SQL schema migrations across `V1` through `V4` |
| Security & Auth | Spring Security Crypto | BCrypt password hashing paired with custom `HttpOnly` session cookies and CSRF/Origin guards |
| PDF & File Inspection | Apache PDFBox & Apache Tika | Dynamic certificate PDF generation and MIME/magic-byte upload validation |
| Frontend Framework | Vue.js & Vue Router | Reactive single-page application and role-guarded client routing |
| Frontend Language | TypeScript | Strict static typing across UI views, components, and API client calls |
| UI & Styling | Bootstrap & Lucide Icons | Responsive grid layout, form controls, and consistent iconography |
| Build Tool & Proxy | Vite & Nginx | Frontend bundling, SPA static serving, security headers, and `/api/` reverse proxying |
| Containerization & Mail | Docker Compose & Mailpit | Multi-service orchestration and local SMTP email capture for verification and resets |
| Testing | JUnit & Spring Boot Test | Automated end-to-end integration test suite executed against live PostgreSQL |

## Application Architecture

EduSphere follows a containerized three-tier full-stack architecture served behind an Nginx edge proxy. The Vue 3 TypeScript single-page application communicates exclusively over same-origin `/api` routes using `HttpOnly` session cookies and a custom `X-EduSphere: 1` anti-CSRF header. Nginx applies Content Security Policy headers and proxies API traffic to the Spring Boot 3.5 backend, which enforces authentication, role-based authorization, rate limiting, and file access controls before persisting state to PostgreSQL 17 and Docker-mounted local file storage. Background schedulers handle assessment expiry, deadline reminders, and Mailpit SMTP delivery.

```mermaid
flowchart LR
    Client["Vue 3 + TypeScript SPA<br/>(Browser)"] -->|"Same-Origin HTTPS/HTTP<br/>edu_session Cookie + X-EduSphere: 1"| Nginx["Nginx Reverse Proxy<br/>(CSP & Security Headers)"]
    Nginx -->|"Static Assets"| SPA["Built Dist Bundle"]
    Nginx -->|"/api/* Proxy"| Guard["RequestGuard Filter<br/>(CSRF, Origin & Rate Limit)"]
    Guard --> Controllers["Spring Boot REST Controllers<br/>(Auth, Course, Learning, Evaluation, Admin)"]
    Controllers --> Services["Domain Services & Schedulers<br/>(Expiry 15s, Reminders 1m)"]
    Services -->|"Spring JDBC + Flyway"| DB[("PostgreSQL 17<br/>Relational Database")]
    Services -->|"Apache Tika & PDFBox"| Storage[("Docker Volume<br/>Private File Storage")]
    Services -->|"Spring Mail"| SMTP["Mailpit / SMTP Server<br/>(Verification & Resets)"]
```

## Screenshots / Preview

### 1. Student Dashboard Overview
![Student Dashboard Overview](screenshots/image1.webp)
The learner workspace home screen (`Ringkasan`) presents personalized summary metrics for active courses, completed courses, evaluations taken, and earned certificates. Below the hero banner, learners can immediately resume active courses via progress cards or review upcoming assignment and exam deadlines in the `Agenda belajar` panel.

### 2. Student My Courses View
![Student My Courses View](screenshots/image2.webp)
The `Kursus saya` view displays all enrolled courses in a responsive grid with visual cover cards, difficulty badges, category labels, and instructor names. Each card tracks live completion percentages and provides a direct action link to continue learning where the student left off.

### 3. Course Learning Room — Lesson Materials
![Course Learning Room Lesson Materials](screenshots/image3.webp)
Inside the course player's `Materi` tab, learners navigate structured curriculum modules and individual lessons in the left sidebar alongside the active lesson content panel. A top banner confirms graduation eligibility once all required items pass, while bottom navigation buttons advance or revisit lessons sequentially.

### 4. Course Learning Room — Evaluations Tab
![Course Learning Room Evaluations Tab](screenshots/image4.webp)
The `Evaluasi` tab lists all quizzes and exams configured for the course, displaying each assessment's grade weight, time limit, maximum attempts, passing threshold, and active schedule window. Students can launch a new attempt or review scores and explanations from previously submitted attempts.

### 5. Course Learning Room — Assignments Tab
![Course Learning Room Assignments Tab](screenshots/image5.webp)
The `Tugas` tab presents assignment instructions, downloadable instructor attachments, deadline rules, and grading rubrics. Once evaluated, learners see their submission status badge, published score, and written feedback from the instructor.

### 6. Course Learning Room — Discussion Forum
![Course Learning Room Discussion Forum](screenshots/image6.webp)
The `Diskusi` tab provides a course-scoped Q&A board where enrolled learners and instructors can publish new topics, read pinned guidance threads, and post replies. Each thread displays timestamps and allows members to report inappropriate content for moderator review.

### 7. Course Learning Room — Gradebook & Final Score
![Course Learning Room Gradebook and Final Score](screenshots/image7.webp)
The `Nilai` tab aggregates all weighted assessments and assignments into a transparent gradebook showing component weights, earned scores, pass/fail statuses, and instructor comments. At the bottom, the system displays the computed weighted final score alongside the course's passing threshold.

### 8. Public Course Catalog
![Public Course Catalog](screenshots/image8.webp)
The `Jelajahi kursus` catalog enables prospective and existing learners to discover published courses using keyword search, category filter chips, and sorting controls. Course cards summarize difficulty level, estimated duration in hours, total enrolled learners, and enrollment pricing.

### 9. Student Certificates Vault
![Student Certificates Vault](screenshots/image9.webp)
The `Sertifikat saya` page showcases all digital completion certificates earned by the learner, complete with course title, issue timestamp, validity badge, and unique verification code. Users can download an official PDF copy generated by Apache PDFBox or jump directly to the public verification screen.

### 10. In-App Notification Center
![In App Notification Center](screenshots/image10.webp)
The `Notifikasi` view centralizes automated platform alerts including 24-hour approaching deadline reminders, newly issued certificates, graded submissions, discussion replies, and course enrollments. Each notification includes a quick action button to mark the item as read and navigate directly to the relevant resource.

### 11. Public Certificate Verification
![Public Certificate Verification](screenshots/image11.webp)
Accessible without authentication via `Verifikasi sertifikat`, this screen lets employers or third parties validate the authenticity of an EduSphere credential by entering its unique `EDU-...` code. Verified results expose recipient, course, instructor, issue date, and validity status without leaking private account details.

### 12. Account Settings & Password Management
![Account Settings and Password Management](screenshots/image12.webp)
The `Pengaturan akun` screen separates profile customization (display name and biography) from credential management. Updating the password requires verifying the current password and automatically invalidates all active sessions across devices for security.

### 13. About EduSphere Overview
![About EduSphere Overview](screenshots/image13.webp)
The `Tentang EduSphere` page outlines the platform's core learning pillars: guided modular curricula, practical evaluations with instructor feedback, and publicly verifiable digital credentials. A direct call-to-action guides visitors back into the published course catalog.

### 14. Instructor Dashboard Overview
![Instructor Dashboard Overview](screenshots/image14.webp)
Logged-in instructors see an operational summary tailored to teaching responsibilities, highlighting managed courses, total enrolled learners, submissions awaiting grading, and total graduates. Quick links allow instructors to jump into course authoring or inspect managed course cards immediately.

### 15. Instructor Course Management Grid
![Instructor Course Management Grid](screenshots/image15.webp)
The `Kelola kursus` view organizes all courses authored by the instructor across Draft, Pending Review, and Published states. From here, instructors can launch the `+ Buat kursus` creation workflow or open any course in the Instructor Studio.

### 16. Instructor Studio — New Course Form
![Instructor Studio New Course Form](screenshots/image16.webp)
The Instructor Studio creation screen captures essential course metadata including title, summary, rich description, line-by-line learning objectives, category, difficulty level, language, estimated duration, passing score threshold, and sequential lesson enforcement.

### 17. Instructor Studio — Course Information & Review Notes
![Instructor Studio Course Information and Review Notes](screenshots/image17.webp)
When editing an existing course on the `Informasi` tab, instructors see its current publication badge and any administrator review notes at the top of the studio. All metadata fields remain editable for ongoing maintenance and syllabus updates.

### 18. Instructor Studio — Curriculum Editor
![Instructor Studio Curriculum Editor](screenshots/image18.webp)
The `Kurikulum` tab enables instructors to add modules, insert lessons across supported media types, reorder items with directional buttons, and edit or archive individual entries. A notice clarifies that active learners retain their enrollment-time curriculum snapshot when edits occur.

### 19. Instructor Studio — Evaluations Management
![Instructor Studio Evaluations Management](screenshots/image19.webp)
The `Evaluasi` tab lists all course quizzes and exams with their weight percentages, minimum passing scores, and required flags. Instructors can create new evaluations or archive outdated ones while keeping total weighted evaluation and assignment percentages aligned to 100% for publication.

### 20. Instructor Studio — Assignments Management
![Instructor Studio Assignments Management](screenshots/image20.webp)
The `Tugas` tab manages project-based learning tasks, showing weight allocation, passing thresholds, and archive controls. Instructors can configure allowed submission formats, file extensions, size limits, and late-submission penalties via the `+ Buat tugas` modal.

### 21. Instructor Studio — Grading & Feedback Queue
![Instructor Studio Grading and Feedback Queue](screenshots/image21.webp)
The `Penilaian & umpan balik` tab gathers student assignment submissions and subjective quiz answers into a unified grading queue. Instructors can download submitted files, assign or revise scores with mandatory audit reasons, and publish feedback directly to learners.

### 22. Instructor Studio — Participant Analytics & CSV Export
![Instructor Studio Participant Analytics and CSV Export](screenshots/image22.webp)
The `Peserta & hasil belajar` tab surfaces per-course KPI cards for registered students, graduates, completion rate, and average evaluation score. Below the metrics, an enrollment table tracks individual progress and final scores with a one-click CSV export button.

### 23. Instructor Studio — Discussion Moderation
![Instructor Studio Discussion Moderation](screenshots/image23.webp)
Inside the Instructor Studio `Diskusi` tab, course managers gain elevated moderation controls over community threads and replies. Alongside posting and editing, instructors can pin important discussions, lock threads against further replies, or hide inappropriate posts.

### 24. Admin Console — User Management
![Admin Console User Management](screenshots/image24.webp)
The Administrator `Pengguna` tab provides a searchable directory of all platform accounts across Student, Instructor, and Admin roles. Administrators can create new accounts, adjust user roles, or change account status (`Aktif`, `Nonaktif`, `Diblokir`), which immediately revokes active sessions for affected users.

### 25. Admin Console — Course Review & Catalog Oversight
![Admin Console Course Review and Catalog Oversight](screenshots/image25.webp)
The `Kursus` tab gives administrators full visibility across courses in Draft, Pending Review, Published, Rejected, and Archived states. Reviewers can inspect enrollment counts and open any course via `Tinjau & kelola` to approve publication or return feedback notes.

### 26. Admin Console — Category Management
![Admin Console Category Management](screenshots/image26.webp)
The `Kategori` tab manages taxonomy labels used throughout the catalog, displaying the number of courses assigned to each category. Administrators can create new categories, rename existing ones, archive unused labels, or permanently delete categories with zero courses.

### 27. Admin Console — Certificate Registry & Revocation
![Admin Console Certificate Registry and Revocation](screenshots/image27.webp)
The `Sertifikat` tab displays the global ledger of issued completion certificates along with recipient names, courses, verification codes, and validity statuses. Administrators can revoke compromised or erroneous certificates with a recorded reason that blocks PDF downloads and updates public verification.

### 28. Admin Console — Content Moderation Queue
![Admin Console Content Moderation Queue](screenshots/image28.webp)
The `Moderasi` tab aggregates user-submitted reports on discussion threads, showing reporter identity, timestamp, and open/resolved status badges. Moderators can hide flagged discussions directly from the queue or jump straight into the originating course context.

### 29. Admin Console — Enrollment Reports & CSV Export
![Admin Console Enrollment Reports and CSV Export](screenshots/image29.webp)
The `Laporan` tab enables administrators to filter platform-wide enrollments by date range, course, category, enrollment status, and learner name or email. Filtered results render in a paginated table and can be exported as a formula-safe CSV file of up to 5,000 rows.

### 30. Admin Console — System Audit Log
![Admin Console System Audit Log](screenshots/image30.webp)
The `Audit` tab records security-sensitive and operational events across the platform, including grade changes, certificate issuance or revocation, course reviews, and data imports. Administrators can search by actor or action, filter by date range, and expand JSON payload details per entry.

### 31. Admin Console — Platform Settings
![Admin Console Platform Settings](screenshots/image31.webp)
The `Pengaturan` tab controls global runtime policies such as requiring administrator approval before instructor courses can be published (`Kursus wajib melalui review administrator`), while clarifying which integrations are managed via backend environment variables.

### 32. Admin Console — Payment & Transactions Status
![Admin Console Payment and Transactions Status](screenshots/image32.webp)
The `Transaksi` tab displays the current state of payment processing, transparently informing administrators that paid gateway checkout is disabled until an external payment provider contract is configured.

## Prerequisites

- **Containerized Stack (Recommended)**:
  - Docker Desktop or Docker Engine `24+` with Docker Compose v2
  - PowerShell `5.1+` or `7+` (for helper scripts on Windows)
- **Local Development Without Containers (Optional)**:
  - Java Development Kit (JDK) `21` and Apache Maven `3.9+`
  - Node.js `22+` and npm `10+`
  - PostgreSQL `17`

## Installation & Setup

1. Clone the repository and enter the project directory:
   ```bash
   git clone https://github.com/weztcy/EduSphere-Learning-Management-System.git
   cd "EduSphere - Learning Management System"
   ```

2. Create the local `.env` configuration file from the provided template:
   ```powershell
   Copy-Item .env.example .env
   ```

3. Build and start all services (`db`, `mail`, `backend`, and `frontend`) via Docker Compose:
   ```powershell
   docker compose up -d --build
   ```
   Alternatively, run the helper script from the repository root:
   ```powershell
   ./scripts/start.ps1
   ```

4. Wait for PostgreSQL, Flyway migrations (`V1`–`V4`), and the backend health check (`/api/health`) to report healthy status:
   ```powershell
   docker compose ps
   ```

## Usage

Once the containers are running, open the application in your browser at `http://localhost:5173`. Local email previews for password resets and account verification are captured by Mailpit at `http://localhost:18025`.

1. Verify backend and database health:
   ```bash
   curl http://localhost:5173/api/health
   ```

2. Sign in with a demo account (when `DEMO_ENABLED=true` in `.env`) or register a new learner account via `/register`. Default demo credentials configured by `DemoData` use the password defined in `DEMO_PASSWORD` (`EduSphere!2026` in `.env.example`):
   - **Student**: `peserta@edusphere.local`
   - **Instructor**: `pengajar@edusphere.local`
   - **Administrator**: `admin@edusphere.local`

3. Navigate between course catalog discovery (`/catalog`), the learning workspace (`/learn/:id`), instructor course studio (`/manage/:id`), and the admin console (`/admin`).

4. Stop the running stack when finished:
   ```powershell
   docker compose down
   ```

## Environment Variables

Backend and Compose services read runtime configuration from `.env` and container environment variables defined in `compose.yaml` and `backend/src/main/resources/application.yml`.

| Variable | Description | Example |
|---|---|---|
| `DATABASE_URL` | JDBC connection URL for PostgreSQL | `jdbc:postgresql://db:5432/edusphere` |
| `DATABASE_USER` | PostgreSQL username | `edusphere` |
| `DATABASE_PASSWORD` | PostgreSQL password (required by Compose) | `edusphere-local-development` |
| `APP_URL` | Exact frontend origin URL without trailing slash (used for Origin checks and links) | `http://localhost:5173` |
| `SECURE_COOKIE` | Sets the `Secure` flag on `edu_session` cookies (enable under HTTPS) | `false` |
| `EMAIL_VERIFICATION` | Enforces email verification before protected mutations | `false` |
| `DEMO_ENABLED` | Enables seeding of local demo users and courses on startup | `true` |
| `DEMO_PASSWORD` | Password assigned to seeded demo accounts | `EduSphere!2026` |
| `SMTP_HOST` | SMTP server hostname for transactional emails | `mail` |
| `SMTP_PORT` | SMTP port (`1025` for Mailpit) | `1025` |
| `STORAGE_PATH` | Container or local path for uploaded private files | `/app/data/files` |
| `BOOTSTRAP_ADMIN_EMAIL` | Optional email for initial production admin bootstrap | `admin@example.com` |
| `BOOTSTRAP_ADMIN_PASSWORD` | Optional password for initial production admin bootstrap | `StrongAdminPass!2026` |

Sample `.env` configuration (from `.env.example`):

```dotenv
DATABASE_PASSWORD=edusphere-local-development
DEMO_ENABLED=true
DEMO_PASSWORD=EduSphere!2026
APP_URL=http://localhost:5173
SECURE_COOKIE=false
EMAIL_VERIFICATION=false
```

## API Documentation

EduSphere exposes a JSON REST API under `/api` (documented completely in [docs/API.md](docs/API.md)). All mutating requests (`POST`, `PUT`, `PATCH`, `DELETE`) require the custom `X-EduSphere: 1` header and same-origin credentials.

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| `GET` | `/api/health` | Returns service and PostgreSQL database health status | Public |
| `POST` | `/api/auth/register` | Registers a new `STUDENT` account and sets `edu_session` cookie | Public |
| `POST` | `/api/auth/login` | Authenticates credentials and sets `HttpOnly` session cookie | Public |
| `GET` | `/api/courses` | Searches, filters, sorts, and paginates published courses | Public |
| `POST` | `/api/instructor/courses` | Creates a new draft course owned by the authenticated instructor | `INSTRUCTOR`, `ADMIN` |
| `POST` | `/api/enrollments` | Enrolls an eligible student in a published free course | `STUDENT` |
| `GET` | `/api/learning/{cid}` | Retrieves course player state, modules, progress, and evaluations | Course Member |
| `POST` | `/api/assessments/{aid}/attempts` | Starts or resumes a timed assessment attempt with question snapshot | Enrolled Student |
| `POST` | `/api/assignments/{aid}/submissions` | Submits or revises text/file assignment work | Enrolled Student |
| `POST` | `/api/certificates/issue/{eid}` | Validates graduation requirements and issues a certificate idempotently | Owner / `ADMIN` |
| `GET` | `/api/certificates/verify/{code}` | Publicly verifies certificate authenticity by unique code | Public |
| `GET` | `/api/admin/reports` | Queries enrollment reports with filtering and optional CSV export | `ADMIN` |

Example login and course enrollment request sequence:

```javascript
await fetch('/api/auth/login', {
  method: 'POST',
  credentials: 'same-origin',
  headers: { 'Content-Type': 'application/json', 'X-EduSphere': '1' },
  body: JSON.stringify({ email: 'peserta@edusphere.local', password: 'EduSphere!2026' })
});

await fetch('/api/enrollments', {
  method: 'POST',
  credentials: 'same-origin',
  headers: { 'Content-Type': 'application/json', 'X-EduSphere': '1' },
  body: JSON.stringify({ course_id: 'uuid-published-course' })
});
```

## Database Configuration

EduSphere uses **PostgreSQL 17** for persistent relational storage and **Flyway** for automatic schema versioning on backend startup. Migration scripts live under `backend/src/main/resources/db/migration/`:

1. Start the PostgreSQL container (`db`) via Docker Compose; Flyway executes automatically when the `backend` service boots:
   - `V1__initial.sql`: Creates core tables (`users`, `sessions`, `account_tokens`, `categories`, `courses`, `prerequisites`, `modules`, `lessons`, `enrollments`, `lesson_progress`, `enrollment_items`, `assessments`, `attempts`, `assignments`, `submissions`, `submission_versions`, `files`, `threads`, `posts`, `content_reports`, `certificates`, `notifications`, `audit_log`, `settings`) and performance indexes.
   - `V2__assignment_attachments_and_reminders.sql`: Adds `attachment_id` to `assignments` and creates `sent_reminders` for deduplicated deadline alerts.
   - `V3__enrollment_rule_snapshot.sql`: Snapshots `passing_score` and `sequential` constraints onto `enrollments`.
   - `V4__file_access_retention.sql`: Adds `accessed_at` tracking to `files`.

2. Inspect applied Flyway migrations at any time:
   ```powershell
   docker compose exec -T db psql -U edusphere -d edusphere -c "SELECT installed_rank, version, success FROM flyway_schema_history"
   ```

## Authentication & Authorization

Security controls are implemented in `AuthController`, `AuthService`, and `RequestGuard` on the backend and mirrored in Vue Router navigation guards on the frontend:

- **Cookie-Based Sessions**: Login and registration issue a server-persisted `edu_session` token stored in an `HttpOnly`, `SameSite=Strict` cookie (7-day expiry) rather than browser `localStorage`.
- **BCrypt Password Hashing**: Passwords (10–72 characters) are hashed using Spring Security's `BCryptPasswordEncoder`; one-time email verification tokens (24 hours) and password reset tokens (30 minutes) are stored hashed.
- **CSRF & Origin Protection**: `RequestGuard` rejects any `POST`, `PUT`, `PATCH`, or `DELETE` request missing `X-EduSphere: 1` or carrying a mismatched `Origin` header with HTTP `403`.
- **Auth Rate Limiting**: Mutating requests under `/api/auth/` are rate-limited per IP to 20 requests per minute, returning HTTP `429` with `Retry-After: 60`.
- **Strict RBAC & Session Revocation**: Supports `ADMIN`, `INSTRUCTOR`, and `STUDENT` roles. Public registration always enforces `STUDENT`. Changing a user's role, status, or password immediately revokes all active sessions for that account.

## Testing

The repository includes an automated backend integration test suite (`backend/src/test/java/id/edusphere/IntegrationTest.java`) running against a real PostgreSQL 17 database (`edusphere_test`), alongside TypeScript type-checking and Vite frontend build verification.

- **Backend Integration Suite**: 18 end-to-end test scenarios covering registration, role enforcement, course review workflows, sequential lesson locking, assessment timers and idempotent submissions, late assignment penalties, private file MIME validation, discussion moderation, CSRF guards, and CSV exports (`docs/validation/JUnit.txt` records 18 tests run, 0 failures, 0 errors, 0 skipped).
- **Frontend Type & Build Check**: Strict Vue TypeScript compilation (`vue-tsc --noEmit`) and Vite production bundling.

Run the containerized integration test suite against PostgreSQL 17:

```powershell
./scripts/test.ps1
```

Run frontend type checking and production build validation locally:

```bash
cd frontend
npm ci
npm run build
```

## Build & Deployment

Both tiers build into immutable, production-ready Docker images orchestrated by `compose.yaml`:

1. **Backend Image (`backend/Dockerfile`)**: Uses a multi-stage build with `maven:3.9.11-eclipse-temurin-21` to package the Spring Boot JAR and runs it as a non-root `app` user on `eclipse-temurin:21-jre-jammy` with `/app/data/files` mounted as persistent volume `file_data`.
2. **Frontend Image (`frontend/Dockerfile`)**: Builds the Vite TypeScript bundle on `node:22-alpine` and serves static assets via `nginx:1.28-alpine` configured with `frontend/nginx.conf` (enforcing `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, and strict `Content-Security-Policy` headers).
3. **Production Backup**: Create consistent database and file storage snapshots (`database.dump` + `files.tar.gz`) using the included backup script:
   ```powershell
   ./scripts/backup.ps1
   ```

## Contributing

Contributions are welcome to improve features, security coverage, or documentation. Please follow these steps:

1. Fork the repository.
2. Create a feature or fix branch (`git checkout -b feature/your-change`).
3. Implement and verify your changes using `./scripts/test.ps1` and `npm run build`.
4. Commit your changes with a clear, descriptive message and push the branch.
5. Open a pull request detailing the problem solved and verification performed.

## License

This project is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.

## Author & Contact

**Yohanes Dimas Pratama**

- GitHub: [github.com/weztcy](https://github.com/weztcy)
- Portfolio: [yohanesdimas.com](https://yohanesdimas.com)
- LinkedIn: [linkedin.com/in/yohanes-dimas](https://www.linkedin.com/in/yohanes-dimas)
