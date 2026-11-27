# EduSphere — API Documentation

**EduSphere** is a Learning Management System (LMS) platform for online course management, participant enrollment, sequential/non-sequential learning, quiz/exam evaluations, assignment submission & grading, discussion forums, PDF certificate issuance & verification, file management, and system administration.

**Backend Architecture & Tech Stack:**
- **Language & Framework:** Java 21, Spring Boot 3.5.7 (`spring-boot-starter-web`, `spring-boot-starter-jdbc`, `spring-boot-starter-mail`, `spring-security-crypto`)
- **Database & Migrations:** PostgreSQL 17 with `JdbcTemplate` and Flyway (`V1`–`V4`)
- **File & PDF Processing:** Apache Tika 3.2.3 (uploaded file MIME detection), Apache PDFBox 3.0.6 (PDF certificate generation)
- **SMTP Email:** JavaMail (`localhost:1025` / Mailpit `mail:1025` in Docker, web UI `18025`)
- **Default Ports:** Spring Boot backend listens on `:8080`; Vue/Nginx frontend on `http://localhost:5173` (proxying `/api/` to `http://backend:8080`).

---

## 1. General Information & Base URL

- **Direct Backend (Development / Docker Internal):** `http://localhost:8080` (`http://backend:8080` on Docker network)
- **Via Frontend Nginx Proxy (Docker):** `http://localhost:5173` (default `APP_URL`)
- **Route Prefix:** All API endpoints are under the `/api` prefix.
- **Request & Response Format:**
  - JSON request `Content-Type`: `application/json`
  - File upload request `Content-Type` (`POST /api/files`): `multipart/form-data` (max file **50 MB**, max request **51 MB**)
  - JSON response `Content-Type`: `application/json`
  - Special download `Content-Type`: `text/csv;charset=UTF-8` (report/analytics CSV export), `application/pdf` (certificate download), and original file MIME (file download).
  - **Timestamp Format:** ISO-8601 UTC string from `Instant.now().toString()` (e.g., `2026-11-27T07:22:54.123456Z`) stored as a `text` column in PostgreSQL.
  - **ID Types:** UUID v4 string (`varchar(36)`, e.g., `550e8400-e29b-41d4-a716-446655440000`).

---

## 2. Authentication & Authorization

### Authentication Mechanism & CSRF Guard
1. **Session Cookie (`edu_session`):**
   - Upon successful `POST /api/auth/register` or `POST /api/auth/login`, the backend generates a random 32-byte token (`SecureRandom`, 64-char hex), stores its SHA-256 hash in the `sessions` table with a **7-day** expiration (`86400 * 7` seconds), and sends the cookie:
     `edu_session=<token>; Path=/; HttpOnly; SameSite=Strict; Max-Age=604800` (plus `; Secure` if `SECURE_COOKIE=true`).
   - On every authenticated request, `AuthService` reads the `edu_session` cookie and matches its SHA-256 hash against `sessions` (`expires_at > now` and `users.status = 'ACTIVE'`).
   - If `EMAIL_VERIFICATION=true` is configured, `AuthService.require` rejects users who are not `verified=true` with HTTP `403`. (The default in `.env.example` and `application.yml` is `false`, so new users are immediately `verified=true`).
2. **Mutation Guard Header (`RequestGuard`):**
   - For **all** requests other than `GET`, `HEAD`, `OPTIONS` (`POST`, `PUT`, `PATCH`, `DELETE`), the `RequestGuard` filter requires:
     - Header `X-EduSphere: 1`
     - If the `Origin` header is sent, its value must exactly match `app.base-url` (default `http://localhost:5173`).
   - If either condition is not met, the server immediately responds with `403`: `{"message":"Validasi asal permintaan gagal."}`.

### Roles & Permissions Table (RBAC)

| Role | Description | Permissions |
| :--- | :--- | :--- |
| **Public (Anonymous)** | No session cookie | Health check, public auth endpoints, view active categories list, view `PUBLISHED` course catalog & details (without lesson content/URL/file), verify certificate by code, fetch `PUBLISHED` course thumbnail images. |
| `STUDENT` | Learner (default role on register) | All public access + student dashboard, profile & password change, enroll in free (`PUBLISHED`) courses, access learning space (`/api/learning/{cid}`), mark lessons complete, take & submit quizzes/exams, submit assignments, view own grades, participate in enrolled course discussion forums, report discussions, view & mark notifications, view/issue/download own certificates, upload/download files in enrolled courses. |
| `INSTRUCTOR` | Instructor | Basic account access + instructor dashboard, create/edit own courses, submit courses for review/publish (or directly `PUBLISHED` if `require_review=false`), configure prerequisites, modules, lessons, quizzes/exams, assignments, view review queue, grade quizzes/assignments on own courses, moderate discussions on own courses, view analytics & participants on own courses, upload/delete files in own courses. *(Note: does not have access to `STUDENT`-only endpoints such as `POST /api/enrollments` or `POST /api/assignments/{aid}/submissions`).* |
| `ADMIN` | System administrator | Full access across all courses (acts as manager for all courses in `CourseService.manages`) + all `/api/admin/*` endpoints (manage users/roles/status, categories, audit logs, certificates & revocation, enrollment status, `require_review` setting, report moderation queue, enrollment reports & CSV export). |

---

## 3. Standard Response Format & Error Handling

### Success Response Patterns
- **Single resource:** Direct JSON object (column map from `JdbcTemplate.queryForList` or `Map`), e.g., `user`, `course`, `enrollment`, `assignment`.
- **Action / Confirmation message:** `{"message": "..."}` or `{"id": "<uuid>"}`.
- **List / Collection without pagination:** Direct JSON array (`[...]`), e.g., `GET /api/categories`, `GET /api/enrollments`, `GET /api/certificates`, `GET /api/admin/categories`, `GET /api/admin/moderation`.
- **List with Pagination (`Data.page`):**
```json
{
  "items": [],
  "total": 42,
  "page": 1,
  "size": 20
}
```

### Error Response Pattern
All exceptions are handled by `@RestControllerAdvice` (`Errors.java`) and `RequestGuard.java` with a uniform JSON structure:

```json
{
  "message": "Error message"
}
```

### HTTP Status Code Table

| Status Code | Meaning & Actual Usage in Code |
| :--- | :--- |
| `200 OK` | Request succeeded (all controllers return `200` by default for read, create, update, and delete operations, as well as file/PDF/CSV downloads). |
| `400 Bad Request` | `Data.required`/`text`/`num`/`choice` input validation failed, invalid email/URL/JSON/date format, invalid page/search parameters, course publish requirements not met (weight != 100%, missing module/lesson), invalid uploaded file format/extension/size. |
| `401 Unauthorized` | Session missing, expired, account not `ACTIVE`, or invalid login credentials. |
| `403 Forbidden` | Missing `X-EduSphere: 1` header / `Origin` mismatch (`RequestGuard`), email unverified (`EMAIL_VERIFICATION=true`), role not permitted, lesson access locked due to `sequential` mode, or accessing/editing another user's resource. |
| `404 Not Found` | Record not found in database (`Data.one`), non-published course accessed by non-manager, physical file missing, or endpoint not found (`NoResourceFoundException`). |
| `409 Conflict` | SQL integrity/duplicate constraint violation (`DataIntegrityViolationException`, e.g., duplicate email/category), paid course on enroll, sequential lesson prerequisite not completed on `complete`, assignment already graded/past due, quiz attempt limit reached/window closed, discussion locked/hidden, admin disabling self, category/file still referenced. |
| `413 Payload Too Large` | Multipart upload size exceeds Spring limit `50MB`/`51MB` (`MaxUploadSizeExceededException`). |
| `500 Internal Server Error` | Internal server error or unhandled SMTP email delivery failure. |

---

## 4. Endpoint Summary (Quick Reference)

| Module | Method | Endpoint | Auth / Role | Description |
| :--- | :--- | :--- | :--- | :--- |
| System | `GET` | `/api/health` | Public | Check DB connection and service status |
| System | `GET` | `/api/dashboard` | Auth (`ALL`) | Get dashboard stats, notifications, and deadlines (`STUDENT` only) |
| System | `GET` | `/api/payments` | Auth (`ALL`) | Payment feature status (currently disabled) |
| Auth & Profile | `POST` | `/api/auth/register` | Public | Register new `STUDENT` account + send verification email |
| Auth & Profile | `POST` | `/api/auth/login` | Public | Log in with email & password, create `edu_session` cookie |
| Auth & Profile | `POST` | `/api/auth/logout` | Public | Delete current session & clear cookie |
| Auth & Profile | `POST` | `/api/auth/forgot-password` | Public | Send password reset token email (30 minutes) |
| Auth & Profile | `POST` | `/api/auth/reset-password` | Public | Reset password with token & revoke sessions |
| Auth & Profile | `POST` | `/api/auth/verify-email` | Public | Verify account email using verification token |
| Auth & Profile | `POST` | `/api/auth/resend-verification` | Auth (`ALL`, optional verified) | Resend verification email |
| Auth & Profile | `GET` | `/api/users/me` | Auth (`ALL`, optional verified) | Get active user profile |
| Auth & Profile | `PATCH` | `/api/users/me` | Auth (`ALL`) | Update `name` and `bio` of active user |
| Auth & Profile | `POST` | `/api/users/me/password` | Auth (`ALL`) | Change account password & revoke all sessions |
| Catalog & Courses | `GET` | `/api/categories` | Public | List active categories (`archived=false`) |
| Catalog & Courses | `GET` | `/api/courses` | Public | `PUBLISHED` course catalog with filter, sort & pagination |
| Catalog & Courses | `GET` | `/api/courses/{cid}` | Public / Manager | Course details, module/lesson syllabus, and prerequisites |
| Instructor Courses | `GET` | `/api/instructor/courses` | Auth (`INSTRUCTOR`, `ADMIN`) | List instructor's courses (or all if `ADMIN`) |
| Instructor Courses | `POST` | `/api/instructor/courses` | Auth (`INSTRUCTOR`, `ADMIN`) | Create new course (initial status `DRAFT`) |
| Instructor Courses | `PUT` | `/api/instructor/courses/{cid}` | Auth (Course manager) | Update course metadata |
| Instructor Courses | `POST` | `/api/instructor/courses/{cid}/status` | Auth (Manager / `ADMIN`) | Change course status (`DRAFT`, `PENDING_REVIEW`, `PUBLISHED`, `REJECTED`, `ARCHIVED`) |
| Instructor Courses | `PUT` | `/api/instructor/courses/{cid}/prerequisites` | Auth (Course manager) | Set prerequisite courses list (cycle-prevention validation) |
| Curriculum | `POST` | `/api/courses/{cid}/modules` | Auth (Course manager) | Add module to course |
| Curriculum | `PUT` | `/api/modules/{mid}` | Auth (Course manager) | Update or archive module |
| Curriculum | `POST` | `/api/modules/{mid}/lessons` | Auth (Course manager) | Add lesson to module |
| Curriculum | `PUT` | `/api/lessons/{lid}` | Auth (Course manager) | Update or archive lesson |
| Course Analytics | `GET` | `/api/courses/{cid}/analytics` | Auth (Course manager) | Completion stats, average score, activity, or participant CSV export |
| Learning & Grades | `POST` | `/api/enrollments` | Auth (`STUDENT`) | Enroll in a free (`PUBLISHED`) course |
| Learning & Grades | `GET` | `/api/enrollments` | Auth (`ALL`) | List user's enrolled courses with progress summary |
| Learning & Grades | `GET` | `/api/learning/{cid}` | Auth (Enrolled / Manager) | Complete learning space (curriculum, sequential lock status, evaluations, assignments) |
| Learning & Grades | `POST` | `/api/learning/{cid}/lessons/{lid}/complete` | Auth (`STUDENT`) | Mark lesson complete and trigger graduation/certificate evaluation |
| Learning & Grades | `GET` | `/api/courses/{cid}/grades` | Auth (Participant / Manager) | View course grade summary |
| Learning & Grades | `GET` | `/api/courses/{cid}/participants` | Auth (Course manager) | List course participants with progress & grades (paginated) |
| Evaluations | `POST` | `/api/courses/{cid}/assessments` | Auth (Course manager) | Create new quiz or exam |
| Evaluations | `DELETE` | `/api/assessments/{aid}` | Auth (Course manager) | Archive quiz/exam |
| Evaluations | `POST` | `/api/assessments/{aid}/attempts` | Auth (`STUDENT`) | Start or resume quiz/exam attempt |
| Evaluations | `GET` | `/api/attempts/{tid}` | Auth (Owner / Manager) | View attempt question details, answers, and results |
| Evaluations | `PUT` | `/api/attempts/{tid}/answers` | Auth (`STUDENT`) | Auto-save attempt answers (`IN_PROGRESS`) |
| Evaluations | `POST` | `/api/attempts/{tid}/submit` | Auth (`STUDENT`) | Submit attempt and auto-calculate score (if no `SHORT` questions) |
| Evaluations | `POST` | `/api/attempts/{tid}/grade` | Auth (Course manager) | Manually grade attempt (e.g., `SHORT` essay questions) |
| Evaluations | `POST` | `/api/courses/{cid}/assignments` | Auth (Course manager) | Create new assignment |
| Evaluations | `DELETE` | `/api/assignments/{aid}` | Auth (Course manager) | Archive assignment |
| Evaluations | `POST` | `/api/assignments/{aid}/submissions` | Auth (`STUDENT`) | Submit or revise assignment answer (preserves previous versions) |
| Evaluations | `GET` | `/api/courses/{cid}/review-queue` | Auth (Course manager) | Queue of assignment submissions & quiz attempts to grade |
| Evaluations | `POST` | `/api/submissions/{sid}/grade` | Auth (Course manager) | Grade or return (`RETURNED`) participant assignment |
| Discussions & Notif | `GET` | `/api/courses/{cid}/discussions` | Auth (Participant / Manager) | List course discussion threads & replies (paginated) |
| Discussions & Notif | `POST` | `/api/courses/{cid}/discussions` | Auth (Participant / Manager) | Create new discussion thread |
| Discussions & Notif | `POST` | `/api/discussions/{tid}/posts` | Auth (Participant / Manager) | Reply to discussion thread |
| Discussions & Notif | `PATCH` | `/api/discussions/{tid}` | Auth (Owner / Manager) | Edit thread content or moderate (`hidden`/`pinned`/`locked`) |
| Discussions & Notif | `PATCH` | `/api/posts/{pid}` | Auth (Owner / Manager) | Edit reply or hide reply (`hidden`) |
| Discussions & Notif | `POST` | `/api/discussions/{tid}/report` | Auth (Participant / Manager) | Report discussion thread |
| Discussions & Notif | `GET` | `/api/notifications` | Auth (`ALL`) | List user notifications (paginated) |
| Discussions & Notif | `POST` | `/api/notifications/{nid}/read` | Auth (`ALL`) | Mark notification as read |
| Certificates | `GET` | `/api/certificates` | Auth (`ALL`) | List user's certificates |
| Certificates | `POST` | `/api/certificates/issue/{eid}` | Auth (Owner / `ADMIN`) | Trigger certificate issuance for eligible enrollment |
| Certificates | `GET` | `/api/certificates/verify/{code}` | Public | Verify certificate validity by `EDU-...` code |
| Certificates | `GET` | `/api/certificates/{cid}/download` | Auth (Owner / `ADMIN`) | Download certificate in PDF format |
| Files | `POST` | `/api/files` | Auth (Participant / Manager) | Upload file to course (max 50 MB, Tika & ZIP validation) |
| Files | `GET` | `/api/files/{fid}` | Public (thumbnail) / Auth (Participant / Manager) | Display or download file |
| Files | `DELETE` | `/api/files/{fid}` | Auth (Course manager) | Delete file that has never been accessed and is unreferenced |
| Admin | `GET` | `/api/admin/users` | Auth (`ADMIN`) | List users with search & pagination |
| Admin | `POST` | `/api/admin/users` | Auth (`ADMIN`) | Create new user with selected role |
| Admin | `PATCH` | `/api/admin/users/{uid}` | Auth (`ADMIN`) | Update user `role` and `status` and revoke their sessions |
| Admin | `GET` | `/api/admin/categories` | Auth (`ADMIN`) | List all categories including archived with course counts |
| Admin | `POST` | `/api/admin/categories` | Auth (`ADMIN`) | Create new category |
| Admin | `PATCH` | `/api/admin/categories/{cid}` | Auth (`ADMIN`) | Update category name or archive status |
| Admin | `DELETE` | `/api/admin/categories/{cid}` | Auth (`ADMIN`) | Delete category not used by any course |
| Admin | `GET` | `/api/admin/audit` | Auth (`ADMIN`) | View audit logs with search & date range filter |
| Admin | `GET` | `/api/admin/certificates` | Auth (`ADMIN`) | List all certificates (latest 100 or paginated if `page` is sent) |
| Admin | `POST` | `/api/admin/certificates/{cid}/revoke` | Auth (`ADMIN`) | Revoke (`REVOKED`) certificate with audit reason |
| Admin | `PATCH` | `/api/admin/enrollments/{eid}` | Auth (`ADMIN`) | Update enrollment status (`ACTIVE`, `SUSPENDED`, `CANCELLED`) |
| Admin | `GET` | `/api/admin/settings` | Auth (`ADMIN`) | View system settings (`require_review`, `payments_enabled`) |
| Admin | `PUT` | `/api/admin/settings` | Auth (`ADMIN`) | Update `require_review` setting |
| Admin | `GET` | `/api/admin/moderation` | Auth (`ADMIN`) | List latest 100 discussion content reports |
| Admin | `GET` | `/api/admin/reports` | Auth (`ADMIN`) | Filtered enrollment report (paginated JSON or CSV export) |

---

## 5. Endpoint Details by Module

### 5.1 System & Dashboard

#### `GET /api/health`
- **Description & Business Behavior:** Checks backend readiness and database connection (`SELECT 1`).
- **Access:** Public.
- **Success Response (`200 OK`):** `{"status": "UP", "service": "EduSphere"}`
- **Error Response:** `500` if DB query fails.

#### `GET /api/dashboard`
- **Description & Business Behavior:** Retrieves role-specific dashboard summary (`ADMIN`, `INSTRUCTOR`, or `STUDENT`), 5 latest notifications, unread notification count (`unread`), and up to 5 nearest assignment deadlines (`deadlines`, `STUDENT` only for unsubmitted assignments in `ACTIVE` enrollments).
- **Access:** Authenticated (`STUDENT`, `INSTRUCTOR`, `ADMIN`).
- **Success Response (`200 OK`):**
```json
{
  "stats": {
    "Kursus aktif": 2,
    "Kursus selesai": 1,
    "Evaluasi dikerjakan": 3,
    "Sertifikat": 1
  },
  "notifications": [],
  "deadlines": [],
  "unread": 0
}
```
- **Error Response:** `401`, `403` (if unverified when `EMAIL_VERIFICATION=true`).

#### `GET /api/payments`
- **Description & Business Behavior:** Returns payment feature status (currently disabled because no gateway is configured).
- **Access:** Authenticated (`STUDENT`, `INSTRUCTOR`, `ADMIN`).
- **Success Response (`200 OK`):**
```json
{
  "enabled": false,
  "items": [],
  "message": "Pembayaran dinonaktifkan sampai penyedia gateway ditentukan."
}
```

---

### 5.2 Authentication & User Profile

> **Important:** All `POST`/`PUT`/`PATCH`/`DELETE` endpoints require the `X-EduSphere: 1` header.

#### `POST /api/auth/register`
- **Description & Business Behavior:** Registers a new user with role `STUDENT`, creates an email verification token (valid 24 hours) and sends it via SMTP to `${APP_URL}/verify-email?token=...`, and immediately creates an `edu_session` cookie (7 days).
- **Rate Limit:** Maximum 20 requests per minute per IP (`RequestGuard` for non-GET `/api/auth/*`).
- **Access:** Public.
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `name` | `string` | Yes | Non-empty, max 120 chars | Full name |
| `email` | `string` | Yes | Valid email format (`^[^\s@]+@[^\s@]+\.[^\s@]+$`), max 254, unique | Account email |
| `password` | `string` | Yes | Min 10 chars, max 72 chars | Password (BCrypt cost 12) |

- **Success Response (`200 OK`):** Sets `Set-Cookie: edu_session=...` and returns user object without `password`:
```json
{
  "id": "uuid",
  "name": "Siti Aminah",
  "email": "siti@example.com",
  "role": "STUDENT",
  "status": "ACTIVE",
  "bio": "",
  "verified": true,
  "created_at": "2026-11-27T07:00:00Z",
  "last_active": "2026-11-27T07:00:00Z"
}
```
- **Error Response:** `400`, `403`, `409` (email already registered), `429`.

#### `POST /api/auth/login`
- **Description & Business Behavior:** Verifies email and password against an `ACTIVE` account. Updates `last_active` and sets the `edu_session` cookie (valid 7 days).
- **Rate Limit:** Maximum 20 requests per minute per IP.
- **Access:** Public.
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"email": "user@example.com", "password": "Password123"}` (`email` required ≤ 254; `password` required ≤ 72).
- **Success Response (`200 OK`):** User object without `password` + `Set-Cookie: edu_session=...`.
- **Error Response:** `400`, `401` (`Email atau kata sandi tidak valid.`), `403`, `429`.
- **`curl` Example:**
```bash
curl -i -c cookies.txt -X POST http://localhost:5173/api/auth/login \
  -H "Content-Type: application/json" \
  -H "X-EduSphere: 1" \
  -d '{"email":"student@edusphere.test","password":"EduSphere!2026"}'
```

#### `POST /api/auth/logout`
- **Description & Business Behavior:** Deletes the session token from the database and clears the `edu_session` cookie (`Max-Age=0`).
- **Access:** Public.
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Anda telah keluar."}`

#### `POST /api/auth/forgot-password`
- **Description & Business Behavior:** If the email is registered and `ACTIVE`, generates a `RESET` token (valid 30 minutes) and sends an email to `${APP_URL}/reset?token=...`.
- **Access:** Public (Rate limit 20/minute).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"email": "user@example.com"}`
- **Success Response (`200 OK`):** `{"message": "Jika email terdaftar, tautan reset akan dikirim."}`

#### `POST /api/auth/reset-password`
- **Description & Business Behavior:** Validates the `RESET` token (`expires_at > now`), updates the new password (10–72 chars), deletes all user sessions, and records audit log `RESET`.
- **Access:** Public (Rate limit 20/minute).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"token": "<hex>", "password": "PasswordBaru123"}`
- **Success Response (`200 OK`):** `{"message": "Kata sandi diperbarui. Silakan masuk kembali."}`
- **Error Response:** `400`, `403`, `404` (invalid/expired token), `429`.

#### `POST /api/auth/verify-email`
- **Description & Business Behavior:** Validates the `VERIFY` token, sets `users.verified = true`, deletes the token, and records audit log `VERIFY`.
- **Access:** Public (Rate limit 20/minute).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"token": "<hex>"}`
- **Success Response (`200 OK`):** `{"message": "Email berhasil diverifikasi."}`
- **Error Response:** `400`, `403`, `404`, `429`.

#### `POST /api/auth/resend-verification`
- **Description & Business Behavior:** Resends the `VERIFY` token email for the currently logged-in user (even if not yet `verified`).
- **Access:** Authenticated (valid `edu_session` cookie).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Email verifikasi dikirim."}`
- **Error Response:** `401`, `403`, `429`.

#### `GET /api/users/me`
- **Description & Business Behavior:** Returns active user account data (without `password` field).
- **Access:** Authenticated (valid `edu_session` cookie).
- **Success Response (`200 OK`):** User object without `password`.
- **Error Response:** `401`.

#### `PATCH /api/users/me`
- **Description & Business Behavior:** Updates `name` and `bio` of the active user. Rejects with `403` if the body includes `role` or `status` keys.
- **Access:** Authenticated (`ALL`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `name` | `string` | Yes | Non-empty, max 120 chars | User name |
| `bio` | `string` | No | Max 3000 chars | Short biography |

- **Success Response (`200 OK`):** Updated user object (without `password`).
- **Error Response:** `400`, `401`, `403`.

#### `POST /api/users/me/password`
- **Description & Business Behavior:** Changes the active user's password after matching `current_password`. Deletes all user sessions in the database and clears the `edu_session` cookie.
- **Access:** Authenticated (`ALL`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `current_password` | `string` | Yes | Matches current password hash (≤ 72) | Old password |
| `password` | `string` | Yes | 10–72 chars | New password |

- **Success Response (`200 OK`):** `{"message": "Kata sandi diubah. Silakan masuk kembali."}`
- **Error Response:** `400`, `401`, `403`.

---

### 5.3 Catalog, Course Management & Curriculum

#### `GET /api/categories`
- **Description & Business Behavior:** Retrieves all non-archived categories (`archived=false`), ordered by `name`.
- **Access:** Public.
- **Success Response (`200 OK`):** Array of category objects (`id`, `name`, `archived`).

#### `GET /api/courses`
- **Description & Business Behavior:** Searches `PUBLISHED` courses with keyword filter (`q` on `title` and `summary`), category (`category`), sorting (`newest` or `relevance`), and pagination.
- **Access:** Public.
- **Query Parameters:**

| Name | Type | Required | Default | Validation / Description |
| :--- | :--- | :--- | :--- | :--- |
| `q` | `string` | No | `""` | Search keyword for title/summary (max 200 chars) |
| `category` | `string` | No | `""` | Category UUID filter |
| `page` | `integer` | No | `1` | Page number (`1`–`99999`) |
| `size` | `integer` | No | `9` | Page size (`1`–`50`) |
| `sort` | `string` | No | `"newest"` | `"newest"` or `"relevance"` |

- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size }`. Each item contains `courses` table columns plus `instructor_name`, `category_name`, and `students` (enrollment count).
- **Error Response:** `400`.

#### `GET /api/courses/{cid}`
- **Description & Business Behavior:** Retrieves complete course details along with `modules` (including `lessons`), `prerequisites`, `students`, and `can_publish` flag. If the caller is not a manager (`ADMIN` or course-owning instructor), non-`PUBLISHED` courses return `404`, and sensitive lesson fields (`content`, `url`, `file_id`) are stripped from the syllabus response.
- **Access:** Public (for `PUBLISHED` courses) or Course manager (`INSTRUCTOR` owner / `ADMIN`).
- **Path Parameters:** `cid` (course UUID).
- **Success Response (`200 OK`):** Complete course object with `modules`, `prerequisites`, `can_publish`, and `students` arrays.
- **Error Response:** `404`.

#### `GET /api/instructor/courses`
- **Description & Business Behavior:** Retrieves courses created by the logged-in instructor (or **all** courses if logged in as `ADMIN`), paginated 20 per page, ordered by `updated_at DESC`.
- **Access:** Authenticated (`INSTRUCTOR`, `ADMIN`).
- **Query Parameters:** `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }`.
- **Error Response:** `400`, `401`, `403`.

#### `POST /api/instructor/courses`
- **Description & Business Behavior:** Creates a new course with initial status `DRAFT` and records audit log `COURSE_CREATED`.
- **Access:** Authenticated (`INSTRUCTOR`, `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `category_id` | `string` | Yes | Active category UUID (`archived=false`) | Category ID |
| `title` | `string` | Yes | Non-empty, max 200 chars | Course title |
| `summary` | `string` | No | Max 500 chars | Short summary |
| `description` | `string` | No | Max 30000 chars | Full description |
| `objectives` | `string` | No | Max 5000 chars | Learning objectives |
| `level` | `string` | No | `"Pemula"` (default), `"Menengah"`, `"Lanjutan"` | Difficulty level |
| `language` | `string` | No | Max 40 chars (default `"Bahasa Indonesia"`) | Language of instruction |
| `duration` | `integer` | No | `1`–`100000` (default `60`) | Estimated duration (minutes) |
| `price` | `integer` | No | `0`–`1000000000` (default `0`) | Price (free courses `0` can be enrolled directly) |
| `min_score` | `integer` | No | `0`–`100` (default `70`) | Minimum passing score |
| `sequential` | `boolean` | No | Default `false` | Require completing lessons in order |
| `thumbnail_id` | `string` | No | Image file UUID (`image/png`/`image/jpeg`) in this course | Thumbnail file ID |

- **Success Response (`200 OK`):** Newly created course object.
- **Error Response:** `400`, `401`, `403`, `404` (category/thumbnail not found).

#### `PUT /api/instructor/courses/{cid}`
- **Description & Business Behavior:** Updates metadata of own course (or any course if `ADMIN`) and records audit log `COURSE_UPDATED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Path Parameters:** `cid` (course UUID).
- **Request Body:** Same as `POST /api/instructor/courses`.
- **Success Response (`200 OK`):** Updated course object.
- **Error Response:** `400`, `401`, `403`, `404`.

#### `POST /api/instructor/courses/{cid}/status`
- **Description & Business Behavior:** Changes course publication status (`DRAFT`, `PENDING_REVIEW`, `PUBLISHED`, `REJECTED`, `ARCHIVED`).
  - If `require_review=true` in the database, only `ADMIN` can change status to `PUBLISHED` or `REJECTED`.
  - `REJECTED` status requires a non-empty `reason`.
  - `PUBLISHED` or `PENDING_REVIEW` validates course completeness (`validPublish`): non-empty `title`, `description`, `objectives`, at least 1 active module and 1 active lesson, non-archived category, and if active quizzes/assignments exist, total `weight` must equal `100%` (tolerance `< 0.01`).
  - Records audit log `COURSE_STATUS` and sends notification to the course-owning instructor.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `status` (default `"PENDING_REVIEW"`), `reason` (optional, max 2000; required for `REJECTED`).
- **Success Response (`200 OK`):** Updated course object.
- **Error Response:** `400`, `401`, `403`, `404`.

#### `PUT /api/instructor/courses/{cid}/prerequisites`
- **Description & Business Behavior:** Replaces the entire list of prerequisite courses (max 20 IDs). Ensures each prerequisite is `PUBLISHED`, is not the course itself, and does not form a prerequisite graph cycle (*recursive CTE check*).
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"ids": ["uuid-kursus-1", "uuid-kursus-2"]}`
- **Success Response (`200 OK`):** `{"message": "Prasyarat disimpan."}`
- **Error Response:** `400`, `401`, `403`, `404`.

#### `POST /api/courses/{cid}/modules`
- **Description & Business Behavior:** Adds a new module to a course.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `title` (required, ≤ 200), `position` (integer `0`–`10000`, default `0`).
- **Success Response (`200 OK`):** Created module object.

#### `PUT /api/modules/{mid}`
- **Description & Business Behavior:** Updates `title`, `position`, or archives (`archived`) a module. Records audit log `MODULE_UPDATED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `title` (required ≤ 200), `position` (`0`–`10000`, default `0`), `archived` (boolean, default `false`).
- **Success Response (`200 OK`):** `{"message": "Modul disimpan."}`

#### `POST /api/modules/{mid}/lessons`
- **Description & Business Behavior:** Adds a lesson to a module. For `kind="TEXT"`, `content` is required non-empty; for other kinds (`VIDEO`, `DOCUMENT`, `PRESENTATION`, `LINK`), either `url` (valid http/https) or `file_id` (belonging to this course) is required.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `title` | `string` | Yes | Non-empty, max 200 chars | Lesson title |
| `kind` | `string` | No | `"TEXT"` (default), `"VIDEO"`, `"DOCUMENT"`, `"PRESENTATION"`, `"LINK"` | Material type |
| `content` | `string` | Conditional | Required if `kind="TEXT"`, max 100000 chars | Text/article content |
| `url` | `string` | Conditional | Valid `http`/`https` URL (no userinfo), max 2000 | External link |
| `file_id` | `string` | Conditional | File UUID registered to this course | Attachment file ID |
| `duration` | `integer` | No | `1`–`10000` (default `10`) | Duration (minutes) |
| `required` | `boolean` | No | Default `true` | Required for completion/sequential |
| `downloadable` | `boolean` | No | Default `true` | Allow students to download file |
| `position` | `integer` | No | `0`–`10000` (default `0`) | Display order |
| `archived` | `boolean` | No | Default `false` | Archive status |

- **Success Response (`200 OK`):** Created lesson object.

#### `PUT /api/lessons/{lid}`
- **Description & Business Behavior:** Updates an existing lesson and records audit log `LESSON_UPDATED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** Same as `POST /api/modules/{mid}/lessons`.
- **Success Response (`200 OK`):** Updated lesson object.

---

### 5.4 Course Analytics

#### `GET /api/courses/{cid}/analytics`
- **Description & Business Behavior:** Retrieves enrollment statistics, completion rate (`completion_rate`), average evaluation score (`average_score`), enrollment status distribution (`by_status`), and 10 most recent completed lesson activities (`recent_activity`). If `csv=true`, returns a CSV file download (max 5000 rows) with *CSV formula injection* protection.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Path Parameters:** `cid` (course UUID).
- **Query Parameters:**

| Name | Type | Required | Default | Description |
| :--- | :--- | :--- | :--- | :--- |
| `from` | `string` | No | `""` | Start `created_at` timestamp (ISO-8601) |
| `to` | `string` | No | `""` | End `created_at` timestamp (ISO-8601) |
| `csv` | `boolean` | No | `false` | If `true`, returns `text/csv` (`peserta-kursus.csv`) |

- **Success Response (`200 OK`):**
```json
{
  "total": 25,
  "completed": 10,
  "completion_rate": 40,
  "average_score": 82.5,
  "by_status": [{"status": "ACTIVE", "total": 15}, {"status": "COMPLETED", "total": 10}],
  "recent_activity": [{"name": "Budi", "title": "Pengenalan", "completed_at": "2026-11-27T06:00:00Z"}]
}
```
- **Error Response:** `401`, `403`, `404`.

---

### 5.5 Enrollments, Learning & Grades

#### `POST /api/enrollments`
- **Description & Business Behavior:** Enrolls a `STUDENT` user into a `PUBLISHED` and free (`price == 0`; paid courses return `409`) course. Ensures all prerequisite courses are `COMPLETED` for that user. Upon enrollment, the server takes a *snapshot* of course rules (`passing_score`, `sequential`) and copies active items (`LESSON`, `ASSESSMENT`, `ASSIGNMENT`) into `enrollment_items`, sends a notification, and records audit log `ENROLLED`. If already enrolled, returns the existing enrollment data (idempotent).
- **Access:** Authenticated (`STUDENT`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"course_id": "uuid-kursus"}`
- **Success Response (`200 OK`):** `enrollment` object.
- **Error Response:** `400` (course not published / prerequisites incomplete), `401`, `403`, `404`, `409` (paid course).

#### `GET /api/enrollments`
- **Description & Business Behavior:** Retrieves all enrollments belonging to the active user complete with course metadata and progress/grade summary (`studentSummary`).
- **Access:** Authenticated (`ALL`).
- **Success Response (`200 OK`):** Array of enrollment objects enriched with `progress`, `completed_items`, `required_items`, `final_score`, `eligible`, `grades`, and `status`.

#### `GET /api/learning/{cid}`
- **Description & Business Behavior:** Loads the complete learning space for a course: modules & lessons (using `enrollment_items` snapshot for students; if `sequential=true`, lessons after an incomplete `required` item are marked `locked: true` and their `content`/`url`/`file_id` are hidden), `completed_lessons` list, `assessments`, `assignments`, `submissions`, `attempts`, and `summary`.
- **Access:** Authenticated (Enrolled participant `ACTIVE`/`COMPLETED` or Course manager).
- **Path Parameters:** `cid` (course UUID).
- **Success Response (`200 OK`):** Complete course object with learning data.
- **Error Response:** `401`, `403`, `404`.

#### `POST /api/learning/{cid}/lessons/{lid}/complete`
- **Description & Business Behavior:** Marks a lesson (`lid`) as completed by a participant (`STUDENT`). If the enrollment uses `sequential=true`, requires all preceding `required` lessons to be completed (`409` if not). Updates `last_lesson_id`, recalculates progress, and automatically updates enrollment status to `COMPLETED` and issues a certificate (`EDU-...`) if all graduation requirements are met.
- **Access:** Authenticated (`STUDENT` actively enrolled in the course).
- **Special Request Headers:** `X-EduSphere: 1`
- **Path Parameters:** `cid` (course UUID), `lid` (lesson UUID).
- **Success Response (`200 OK`):** `studentSummary` object (`progress`, `completed_items`, `required_items`, `final_score`, `eligible`, `grades`, `status`).
- **Error Response:** `401`, `403`, `404`, `409` (preceding lesson not completed).

#### `GET /api/courses/{cid}/grades`
- **Description & Business Behavior:**
  - If the caller is a manager (`INSTRUCTOR` owner / `ADMIN`) and `user_id` is not sent: returns an array of all participants (max 100) with complete grade summaries (`check`).
  - If `user_id` is sent (only allowed for self or by a manager): returns that participant's grade summary (`studentSummary` for students, `check` for managers).
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Query Parameters:** `user_id` (optional, user UUID).
- **Success Response (`200 OK`):** Array of enrollment+summary or grade summary object.
- **Error Response:** `401`, `403`, `404`.

#### `GET /api/courses/{cid}/participants`
- **Description & Business Behavior:** Retrieves the list of course participants along with their progress and graduation status (20 per page).
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Query Parameters:** `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }`.
- **Error Response:** `400`, `401`, `403`, `404`.

---

### 5.6 Evaluations (Quizzes, Exams & Assignments)

#### `POST /api/courses/{cid}/assessments`
- **Description & Business Behavior:** Creates a new quiz (`QUIZ`) or exam (`EXAM`) with 1–100 questions. Each question is automatically assigned a UUID `id` and supports types `SINGLE`, `MULTIPLE`, `BOOLEAN`, or `SHORT`. For non-`SHORT` types, 2–10 options (each ≤ 1000 chars) and valid answer key indices `correct` are required (`SINGLE`/`BOOLEAN` exactly 1 key; `MULTIPLE` ≥ 1 key). Records audit log `ASSESSMENT_CREATED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `title` | `string` | Yes | Non-empty, max 200 chars | Evaluation title |
| `instructions` | `string` | No | Max 10000 chars | Instructions |
| `kind` | `string` | No | `"QUIZ"` (default) or `"EXAM"` | Evaluation type |
| `duration` | `integer` | No | `1`–`240` (default `20`) | Time limit (minutes) |
| `max_attempts` | `integer` | No | `1`–`100` (default `3`) | Max student attempts |
| `min_score` | `integer` | No | `0`–`100` (default `70`) | Passing score |
| `required` | `boolean` | No | Default `true` | Required for graduation |
| `weight` | `integer` | No | `0`–`100` (default `50`) | Grade weight toward course |
| `opens_at` | `string` | No | ISO-8601 timestamp | Opening time |
| `closes_at` | `string` | No | ISO-8601 timestamp; must be > `opens_at` | Closing time |
| `randomize` | `boolean` | No | Default `false` | Randomize question & option order |
| `reveal` | `string` | No | `"IMMEDIATE"` (default), `"AFTER_END"`, `"NEVER"` | Score & answer key reveal policy |
| `questions` | `array` | Yes | 1–100 question objects (`text`, `type`, `weight`, `options`, `correct`, `explanation`) | Question list |

- **Success Response (`200 OK`):** `{"id": "uuid-assessment"}`
- **Error Response:** `400`, `401`, `403`, `404`.

#### `DELETE /api/assessments/{aid}`
- **Description & Business Behavior:** Archives a quiz/exam (`archived = true`) and records audit log `ASSESSMENT_ARCHIVED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Evaluasi diarsipkan."}`

#### `POST /api/assessments/{aid}/attempts`
- **Description & Business Behavior:** Starts a new attempt or resumes an `IN_PROGRESS` attempt (if past `expires_at`, it is automatically finished first). Validates enrollment, `opens_at`/`closes_at` window, and `max_attempts` limit. If `randomize=true`, shuffles questions and options and remaps `correct` indices in `snapshot`. Expiration time is calculated as `min(now + duration, closes_at)`.
- **Access:** Authenticated (Enrolled `STUDENT`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** Attempt object (without answer keys/explanations while `IN_PROGRESS` or if `reveal` does not permit).
- **Error Response:** `401`, `403`, `404`, `409` (not yet open / already closed / attempt limit reached).

#### `GET /api/attempts/{tid}`
- **Description & Business Behavior:** Views attempt details including snapshot questions and saved answers. Answer keys (`correct`), `explanation`, `score`, and `feedback` are only shown to managers or after the attempt is finished and the `reveal` policy is satisfied.
- **Access:** Authenticated (Attempt owner or Course manager).
- **Success Response (`200 OK`):** Filtered attempt object.
- **Error Response:** `401`, `403`, `404`.

#### `PUT /api/attempts/{tid}/answers`
- **Description & Business Behavior:** Temporarily saves answers for an `IN_PROGRESS` attempt. If time has expired (`expires_at < now`), automatically finalizes the attempt.
- **Access:** Authenticated (`STUDENT` attempt owner).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"answers": {"<question_id>": [0]}}` (array of integer indices for choice questions, or string ≤ 10000 chars for `SHORT` questions; total JSON length < 100000 chars).
- **Success Response (`200 OK`):** Updated attempt object.
- **Error Response:** `400`, `401`, `403`, `404`.

#### `POST /api/attempts/{tid}/submit`
- **Description & Business Behavior:** Saves final answers and finishes the attempt (`finish`). If all questions are choice-based (`SINGLE`/`MULTIPLE`/`BOOLEAN`), the score is calculated automatically (`status = 'SUBMITTED'`); if there is at least 1 `SHORT` question, status becomes `'NEEDS_REVIEW'` with `score = null`. Triggers `LearningService.check` for graduation evaluation.
- **Access:** Authenticated (`STUDENT` attempt owner).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** Same as `PUT /api/attempts/{tid}/answers` (`answers` optional if already saved).
- **Success Response (`200 OK`):** Updated attempt object.

#### `POST /api/attempts/{tid}/grade`
- **Description & Business Behavior:** Manually grades a submitted attempt (`status <> 'IN_PROGRESS'`), changes status to `SUBMITTED`, records audit log `ATTEMPT_GRADE`, and re-evaluates enrollment graduation.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `score` (`0`–`100`, default `0`), `reason` (required, ≤ 2000), `feedback` (optional, ≤ 10000).
- **Success Response (`200 OK`):** `{"message": "Nilai dipublikasikan."}`
- **Error Response:** `400`, `401`, `403`, `404`, `409` (attempt still `IN_PROGRESS`).

#### `POST /api/courses/{cid}/assignments`
- **Description & Business Behavior:** Creates a new assignment in a course.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:**

| Name | Type | Required | Validation / Rules | Description |
| :--- | :--- | :--- | :--- | :--- |
| `title` | `string` | Yes | Non-empty, max 200 chars | Assignment title |
| `instructions` | `string` | Yes | Non-empty, max 30000 chars | Assignment instructions |
| `due_at` | `string` | No | ISO-8601 timestamp | Submission deadline |
| `allow_late` | `boolean` | No | Default `false` | Allow late submissions |
| `penalty` | `integer` | No | `0`–`100` (default `0`) | Score deduction (points) if late |
| `format` | `string` | No | `"BOTH"` (default), `"TEXT"`, `"FILE"` | Required submission format |
| `required` | `boolean` | No | Default `true` | Required for graduation |
| `weight` | `integer` | No | `0`–`100` (default `50`) | Assignment grade weight |
| `min_score` | `integer` | No | `0`–`100` (default `70`) | Passing score |
| `max_size` | `integer` | No | `1`–`52428800` bytes (default `10485760` / 10 MB) | Max answer file size |
| `extensions` | `string` | No | Comma-separated list from: `pdf,docx,pptx,txt,zip,png,jpg,mp4` | Allowed file extensions |
| `attachment_id` | `string` | No | File UUID registered in this course | Assignment prompt attachment file |

- **Success Response (`200 OK`):** Created assignment object.

#### `DELETE /api/assignments/{aid}`
- **Description & Business Behavior:** Archives an assignment (`archived = true`) and records audit log `ASSIGNMENT_ARCHIVED`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Tugas diarsipkan."}`

#### `POST /api/assignments/{aid}/submissions`
- **Description & Business Behavior:** Submits or revises an assignment by a `STUDENT`. Checks deadline (`409` if late and `allow_late=false`), answer format (`TEXT`/`FILE`/`BOTH`), and `file_id` ownership, size, and extension validity. If previously submitted and not `GRADED` (`RETURNED` status can be revised), the old version snapshot is saved to `submission_versions`. Sends a notification to the instructor.
- **Access:** Authenticated (Enrolled `STUDENT`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `content` (text ≤ 100000 chars), `file_id` (file UUID owned by user in this course).
- **Success Response (`200 OK`):** `submission` object.
- **Error Response:** `400`, `401`, `403`, `404`, `409` (past due / already graded).

#### `GET /api/courses/{cid}/review-queue`
- **Description & Business Behavior:** Retrieves up to 100 latest assignment submissions and 100 latest quiz/exam attempts (excluding `IN_PROGRESS`) for review/grading by course managers.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Success Response (`200 OK`):** `{"submissions": [...], "attempts": [...]}`

#### `POST /api/submissions/{sid}/grade`
- **Description & Business Behavior:** Grades (`GRADED`) or returns for revision (`RETURNED`) an assignment submission. If late (`late=true`), the final score is automatically reduced by `penalty` (`max(0, score - penalty)`). Records audit log `SUBMISSION_GRADE`, sends notification to the student, and triggers `LearningService.check` graduation evaluation.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `score` (`0`–`100`, default `0`), `status` (`"GRADED"` default or `"RETURNED"`), `reason` (required ≤ 2000), `feedback` (optional ≤ 10000).
- **Success Response (`200 OK`):** `{"message": "Penilaian disimpan."}`

---

### 5.7 Discussion Forum & Notifications

#### `GET /api/courses/{cid}/discussions`
- **Description & Business Behavior:** Retrieves course discussion threads along with replies (`posts`, max 100 per thread) paginated at 20 threads per page (`pinned` threads appear first). Managers see all threads/posts; students only see `hidden=false`.
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Query Parameters:** `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }`.

#### `POST /api/courses/{cid}/discussions`
- **Description & Business Behavior:** Creates a new discussion thread in a course.
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `title` (required ≤ 200), `content` (required ≤ 20000).
- **Success Response (`200 OK`):** `{"id": "uuid-thread"}`

#### `POST /api/discussions/{tid}/posts`
- **Description & Business Behavior:** Posts a reply to a discussion thread. Rejected with `409` if the thread has `locked=true` or `hidden=true`. Sends a notification to the thread author when replied to by someone else.
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `content` (required ≤ 20000).
- **Success Response (`200 OK`):** `{"id": "uuid-post"}`
- **Error Response:** `400`, `401`, `403`, `404`, `409`.

#### `PATCH /api/discussions/{tid}`
- **Description & Business Behavior:** Edits thread `title`/`content` (by thread author or manager), or performs moderation (`hidden`, `pinned`, `locked`) which is restricted to managers and requires `reason` (≤ 2000). Moderation automatically records audit log `DISCUSSION_MODERATED` and resolves related `content_reports` for that thread (`status='RESOLVED'`).
- **Access:** Authenticated (Thread author or Course manager; moderation restricted to Managers).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `title` & `content` (for text edits), or `hidden`/`pinned`/`locked` (boolean) + `reason` (required string for moderation).
- **Success Response (`200 OK`):** `{"message": "Diskusi diperbarui."}`

#### `PATCH /api/posts/{pid}`
- **Description & Business Behavior:** Edits reply `content` by author/manager, or hides a reply (`hidden`, manager only with required `reason` ≤ 2000 and records audit log `POST_MODERATED`).
- **Access:** Authenticated (Reply author or Course manager).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Balasan diperbarui."}`

#### `POST /api/discussions/{tid}/report`
- **Description & Business Behavior:** Submits a violation report for a discussion thread to the admin moderation queue (`content_reports`).
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `reason` (required ≤ 2000).
- **Success Response (`200 OK`):** `{"message": "Laporan dikirim untuk ditinjau."}`

#### `GET /api/notifications`
- **Description & Business Behavior:** Retrieves the active user's notifications (20 per page, newest first).
- **Access:** Authenticated (`ALL`).
- **Query Parameters:** `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }`.

#### `POST /api/notifications/{nid}/read`
- **Description & Business Behavior:** Marks one notification belonging to the user as read (`is_read = true`).
- **Access:** Authenticated (`ALL`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Notifikasi dibaca."}`

---

### 5.8 Certificates

#### `GET /api/certificates`
- **Description & Business Behavior:** Retrieves all certificates issued to the active user, ordered by `issued_at DESC`.
- **Access:** Authenticated (`ALL`).
- **Success Response (`200 OK`):** Array of certificate objects (`id`, `enrollment_id`, `code`, `student_name`, `course_title`, `instructor_name`, `issued_at`, `status`, `reason`).

#### `POST /api/certificates/issue/{eid}`
- **Description & Business Behavior:** Re-checks graduation eligibility for an enrollment (`eid`) and issues a certificate if eligible (`eligible == true` and enrollment status `ACTIVE`/`COMPLETED`).
- **Access:** Authenticated (Enrollment owner or `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** Issued/existing certificate object.
- **Error Response:** `401`, `403`, `404`, `409` (`Persyaratan kelulusan belum terpenuhi.`).

#### `GET /api/certificates/verify/{code}`
- **Description & Business Behavior:** Verifies the validity of a public certificate code (e.g., `EDU-A1B2C3D4E5F67890`). Returns recipient details, course, instructor, issue date, and status (`VALID` or `REVOKED`).
- **Access:** Public.
- **Path Parameters:** `code` (unique certificate code).
- **Success Response (`200 OK`):** Concise certificate object.
- **Error Response:** `404` (`Data tidak ditemukan.`).

#### `GET /api/certificates/{cid}/download`
- **Description & Business Behavior:** Generates and downloads a PDF certificate document (landscape A4 `842x595` pt using Apache PDFBox). Rejected with `409` if the certificate status is `REVOKED`.
- **Access:** Authenticated (Certificate owner or `ADMIN`).
- **Success Response (`200 OK`):** Binary stream `application/pdf` with `Content-Disposition: attachment; filename=EduSphere-<code>.pdf`.
- **Error Response:** `401`, `403`, `404`, `409` (`Sertifikat telah dibatalkan.`).

---

### 5.9 File Management

#### `POST /api/files`
- **Description & Business Behavior:** Uploads a file within a course scope (`course_id`). Multi-layer validation:
  - User must have course access (enrolled or manager).
  - Allowed extensions: `pdf`, `docx`, `pptx`, `txt`, `zip`, `png`, `jpg`, `jpeg`, `mp4`, `webm`.
  - Size: 1 byte – 50 MB (`52428800` bytes).
  - MIME content detection using **Apache Tika** must match the extension; for `docx` and `pptx`, the ZIP structure is verified to contain `word/document.xml` or `ppt/presentation.xml`.
- **Access:** Authenticated (Enrolled participant or Course manager).
- **Special Request Headers:** `X-EduSphere: 1`, `Content-Type: multipart/form-data`
- **Request Body (`multipart/form-data`):**
  - `course_id` (query/form parameter `string`, required): Course UUID.
  - `file` (multipart file, required): File to upload.
- **Success Response (`200 OK`):** File metadata object (`id`, `owner_id`, `course_id`, `name`, `mime`, `size`, `extension`, `created_at`, `accessed_at`).
- **Error Response:** `400`, `401`, `403`, `404`, `413` (> 50 MB).

#### `GET /api/files/{fid}`
- **Description & Business Behavior:** Downloads or displays (`inline`) a file.
  - If the file is an image `thumbnail_id` of a `PUBLISHED` course, it can be accessed **publicly** without login.
  - Other than public thumbnails, the requester must have course access. Students may only access files bound to lessons or assignment attachments in their `enrollment_items` (and following `sequential` lock rules as well as the `downloadable` flag when `download=true`).
  - Access by anyone other than the owner (`owner_id`) records the first `accessed_at` timestamp (for retention policy).
- **Access:** Public (published course thumbnail) or Authenticated (Authorized participant / Owner / Manager).
- **Query Parameters:** `download` (boolean, default `false` — `false` produces `inline`, `true` produces `attachment`).
- **Success Response (`200 OK`):** File stream with original MIME and `Content-Disposition`.
- **Error Response:** `401`, `403`, `404`.

#### `DELETE /api/files/{fid}`
- **Description & Business Behavior:** Permanently deletes a file from the database and disk. Rejected with `409` if the file has ever been accessed (`accessed_at != null`) for history retention, or if still referenced by `lessons`, `submissions`, `submission_versions`, `assignments`, or `courses.thumbnail_id`.
- **Access:** Authenticated (`INSTRUCTOR` owner / `ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Berkas dihapus."}`
- **Error Response:** `401`, `403`, `404`, `409`.

---

### 5.10 Administration (`ADMIN`)

> All `/api/admin/*` endpoints require an account with role `ADMIN`.

#### `GET /api/admin/users`
- **Description & Business Behavior:** Retrieves user list (20 per page) with `ILIKE` search on `name` and `email`.
- **Access:** Authenticated (`ADMIN`).
- **Query Parameters:** `q` (optional, < 200 chars), `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }`.

#### `POST /api/admin/users`
- **Description & Business Behavior:** Creates a new user with a selected role (`ADMIN`, `INSTRUCTOR`, `STUDENT`; default `STUDENT`) and records audit log `USER_CREATED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `name` (≤ 120), `email` (valid ≤ 254), `password` (10–72), `role` (`"ADMIN"`, `"INSTRUCTOR"`, `"STUDENT"`).
- **Success Response (`200 OK`):** New user object (without `password`).

#### `PATCH /api/admin/users/{uid}`
- **Description & Business Behavior:** Updates user `role` (`ADMIN`/`INSTRUCTOR`/`STUDENT`) and `status` (`ACTIVE`/`INACTIVE`/`BLOCKED`), deletes all sessions for that user (`sessions`), and records audit log `USER_ACCESS_CHANGED`. Admins cannot disable or demote their own account (`409`).
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `role` (optional), `status` (optional).
- **Success Response (`200 OK`):** Updated user object (without `password`).
- **Error Response:** `400`, `401`, `403`, `404`, `409`.

#### `GET /api/admin/categories`
- **Description & Business Behavior:** Retrieves all categories (including archived) along with the number of courses in each category (`courses`).
- **Access:** Authenticated (`ADMIN`).
- **Success Response (`200 OK`):** Array of category objects.

#### `POST /api/admin/categories`
- **Description & Business Behavior:** Creates a new category and records audit log `CATEGORY_CREATED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"name": "Pengembangan Web"}` (required ≤ 100 chars, unique).
- **Success Response (`200 OK`):** New category object.

#### `PATCH /api/admin/categories/{cid}`
- **Description & Business Behavior:** Updates category `name` and `archived` status and records audit log `CATEGORY_UPDATED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `name` (required ≤ 100), `archived` (boolean, default `false`).
- **Success Response (`200 OK`):** `{"message": "Kategori diperbarui."}`

#### `DELETE /api/admin/categories/{cid}`
- **Description & Business Behavior:** Deletes a category if no courses use it (`409` if still in use) and records audit log `CATEGORY_DELETED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Success Response (`200 OK`):** `{"message": "Kategori dihapus."}`
- **Error Response:** `401`, `403`, `409`.

#### `GET /api/admin/audit`
- **Description & Business Behavior:** Retrieves `audit_log` history (30 per page) with keyword filter (`q` on `action` or actor name) and date range (`from`, `to`).
- **Access:** Authenticated (`ADMIN`).
- **Query Parameters:** `q` (≤ 200), `from` (ISO-8601), `to` (ISO-8601), `page` (≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 30 }`.

#### `GET /api/admin/certificates`
- **Description & Business Behavior:** Retrieves certificate list. If `page` query parameter is not sent, returns a direct array of up to 100 latest certificates; if `page` is sent, returns a pagination object (`size: 20`).
- **Access:** Authenticated (`ADMIN`).
- **Query Parameters:** `page` (optional, integer ≥ 1).
- **Success Response (`200 OK`):** Array or pagination object `{ items, total, page, size: 20 }`.

#### `POST /api/admin/certificates/{cid}/revoke`
- **Description & Business Behavior:** Revokes a certificate (`status='REVOKED'`) with a required reason and records audit log `CERTIFICATE_REVOKED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"reason": "Pelanggaran integritas akademik"}` (required ≤ 2000).
- **Success Response (`200 OK`):** `{"message": "Sertifikat dibatalkan."}`

#### `PATCH /api/admin/enrollments/{eid}`
- **Description & Business Behavior:** Changes enrollment status (`ACTIVE`, `SUSPENDED`, `CANCELLED`; default `"SUSPENDED"`) with a required reason. Enrollments already `COMPLETED` cannot be changed (`409`). Records audit log `ENROLLMENT_STATUS`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `status` (`"ACTIVE"`, `"SUSPENDED"`, `"CANCELLED"`), `reason` (required ≤ 2000).
- **Success Response (`200 OK`):** `{"message": "Enrollment diperbarui."}`

#### `GET /api/admin/settings`
- **Description & Business Behavior:** Retrieves current application configuration (`require_review` from `settings` table and `payments_enabled: false`).
- **Access:** Authenticated (`ADMIN`).
- **Success Response (`200 OK`):** `{"require_review": true, "payments_enabled": false}`

#### `PUT /api/admin/settings`
- **Description & Business Behavior:** Updates the policy on whether instructor courses must pass admin review before publishing (`require_review`) and records audit log `SETTINGS_CHANGED`.
- **Access:** Authenticated (`ADMIN`).
- **Special Request Headers:** `X-EduSphere: 1`
- **Request Body:** `{"require_review": true}`
- **Success Response (`200 OK`):** `{"message": "Pengaturan disimpan."}`

#### `GET /api/admin/moderation`
- **Description & Business Behavior:** Retrieves up to 100 latest discussion forum content reports (`content_reports` joined with `threads` and `users`).
- **Access:** Authenticated (`ADMIN`).
- **Success Response (`200 OK`):** Array of report objects.

#### `GET /api/admin/reports`
- **Description & Business Behavior:** Retrieves cross-course participant enrollment report (20 per page) or exports it as CSV (`edusphere-laporan.csv`, max 5000 rows).
- **Access:** Authenticated (`ADMIN`).
- **Query Parameters:** `from`, `to`, `course` (course UUID), `category` (category UUID), `status` (enrollment status), `user` (search name/email), `csv` (boolean, default `false`), `page` (integer ≥ 1, default `1`).
- **Success Response (`200 OK`):** Pagination object `{ items, total, page, size: 20 }` or `text/csv` file.

---

## 6. Real-Time / WebSocket / SSE / Webhooks

The EduSphere API **only uses HTTP REST** (there are no WebSocket, Server-Sent Events/SSE, or Webhook endpoints). The system has two internal `@Scheduled` tasks on the server:
- `EvaluationService.expire` (every 15 seconds): automatically finishes `IN_PROGRESS` quiz/exam attempts that have passed `expires_at`.
- `DeadlineReminders.send` (every 60 seconds): sends in-app notifications for assignment deadlines and quiz/exam closings within the next 24 hours.

---

## 7. Rate Limiting, Security & Operational Notes

1. **Rate Limiting (`RequestGuard`):**
   - Applied to all `/api/auth/*` endpoints with non-`GET` methods: maximum **20 requests per minute** per IP address (`req.getRemoteAddr()`). Exceeding the limit returns HTTP `429` with header `Retry-After: 60`.
2. **Security & Request Origin Validation:**
   - Every response includes `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.
   - Nginx reverse proxy adds `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy: strict-origin-when-cross-origin`, and a strict `Content-Security-Policy`.
   - All non-`GET`/`HEAD`/`OPTIONS` methods must include the `X-EduSphere: 1` header and (if present) an `Origin` header matching `APP_URL` (`http://localhost:5173`).
   - Passwords are hashed using `BCryptPasswordEncoder(12)`; session & account tokens are stored as SHA-256 hashes.
3. **Upload & Pagination Limits:**
   - Maximum upload file size: **50 MB** (`52428800` bytes; multipart request limit `51MB` in Spring and `client_max_body_size 51m` in Nginx).
   - Default page sizes: course catalog `9` (max `50`), users/participants/discussions/notifications/certificates/reports `20`, audit logs `30`, CSV export max `5000` rows.
4. **Admin Bootstrap & Demo Data:**
   - `BootstrapAdmin` automatically creates an initial `ADMIN` account on startup if `BOOTSTRAP_ADMIN_EMAIL` is set and the `users` table is empty.
   - `DemoData` seeds operational data if `DEMO_ENABLED=true` and `DEMO_PASSWORD` is set.
