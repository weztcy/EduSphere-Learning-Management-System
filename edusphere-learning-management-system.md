# Portfolio Project Data — EduSphere - Learning Management System

- **Category:** `web-development` (`Web Development`)
- **Accent Color:** `cyan`
- **Target Assets Folder:** `public/images/projects/edusphere_learning_management_system/`
- **Required Local Images:** `banner.webp`, `image01.webp` .. `image32.webp`

## TypeScript Data (`ProjectCaseStudy`)

```typescript
{
  "id": "edusphere-learning-management-system",
  "code": "PRO-67 // WEB-15",
  "title": "EduSphere - Learning Management System",
  "category": "web-development",
  "categoryLabel": "Website",
  "year": "2026",
  "status": "Completed",
  "accentColor": "cyan",
  "repoUrl": "https://github.com/weztcy/EduSphere-Learning-Management-System",
  "license": "MIT License",
  "banner": "/images/projects/edusphere_learning_management_system/banner.webp",
  "summary": "Full-stack LMS built with Spring Boot, Vue 3, TypeScript, and PostgreSQL featuring modular courses, timed exams, grading, and PDF certificates.",
  "projectDescription": "EduSphere is a full-stack Learning Management System built with Java 21 Spring Boot, Vue 3, TypeScript, and PostgreSQL 17. It unifies modular course authoring, timed assessments, versioned assignments, protected file storage, discussions, and verifiable PDF certificates with RBAC.",
  "architectureSummary": "Vue 3 TypeScript SPA behind Nginx proxies same-origin cookie requests to a Spring Boot REST API backed by PostgreSQL 17 and Flyway.",
  "techStack": [
    "Java",
    "Spring Boot",
    "Spring JDBC",
    "Spring Security Crypto",
    "Vue.js",
    "Vue Router",
    "TypeScript",
    "Bootstrap",
    "Vite",
    "PostgreSQL",
    "Flyway",
    "Apache PDFBox",
    "Apache Tika",
    "Nginx",
    "Docker",
    "Mailpit",
    "JUnit"
  ],
  "telemetryMatrix": {
    "projectType": "Full-Stack Web Application",
    "targetPlatform": "Web Browser and Docker",
    "primaryDomain": "EdTech Learning Management System",
    "architecturePipeline": "Vue 3 SPA to Nginx, Spring Boot & PostgreSQL",
    "testingAndAudit": "Passed",
    "projectStatus": "Completed",
    "projectYear": "2026"
  },
  "projectInfo": {
    "projectType": "Full-Stack Learning Management System",
    "developmentStatus": "Completed",
    "developmentYear": "2026",
    "platform": "Web Browser (Desktop & Mobile) / Docker",
    "projectCategory": "Web Development"
  },
  "projectBackground": "Educational teams and corporate academies often struggle with fragmented tools for hosting lessons, administering timed quizzes, tracking assignment revisions, and verifying completion credentials. EduSphere consolidates these workflows into an auditable, self-hostable platform backed by transactional database rules.",
  "problemStatements": [
    {
      "title": "Curriculum Edits Breaking Active Learner Progress",
      "description": "Updating modules, passing thresholds, or required evaluations in live courses can silently invalidate or corrupt progress calculations for already enrolled students.",
      "issueCode": "ISSUE_01"
    },
    {
      "title": "Client-Side Assessment Timer & Grading Exposure",
      "description": "Browser-only quiz timers and prematurely exposed answer keys or unpublished grades undermine evaluation integrity in academic and training environments.",
      "issueCode": "ISSUE_02"
    },
    {
      "title": "Unsecured Course Assets & Credential Verification",
      "description": "Serving uploaded learning materials from public static directories and issuing unverified certificates exposes private IP and prevents third-party credential validation.",
      "issueCode": "ISSUE_03"
    }
  ],
  "projectObjectives": [
    {
      "title": "Snapshot Enrollment Rules & Immutable Attempts",
      "description": "Capture required curriculum items, passing scores, and sequential constraints at enrollment time alongside per-attempt question snapshots.",
      "targetTag": "TARGET_01"
    },
    {
      "title": "Enforce Server-Side Security & Timing",
      "description": "Validate every mutation with HttpOnly SameSite cookies, custom CSRF headers, rate limiting, and a 15-second backend assessment expiry scheduler.",
      "targetTag": "TARGET_02"
    },
    {
      "title": "Automate Weighted Grading & PDF Certification",
      "description": "Compute final weighted grades across quizzes, exams, and assignments, automatically issuing verifiable PDF certificates when graduation criteria are met.",
      "targetTag": "TARGET_03"
    }
  ],
  "coreFeatures": [
    {
      "title": "Multi-Role Dashboards & Course Studio",
      "description": "Dedicated workspaces for Students, Instructors, and Administrators with modular curriculum authoring, prerequisite cycle prevention, and publication review queues.",
      "badge": "Core Workflow"
    },
    {
      "title": "Timed Assessments & Versioned Assignments",
      "description": "Supports randomized single/multiple-choice, boolean, and manual short-answer questions plus text/file assignments with late penalties and revision history.",
      "badge": "Evaluation"
    },
    {
      "title": "Weighted Gradebook & Verifiable PDF Certificates",
      "description": "Computes final scores against configurable passing thresholds, generates PDF credentials via Apache PDFBox, and offers public code lookup and admin revocation.",
      "badge": "Certification"
    },
    {
      "title": "Protected File Storage & Tika Validation",
      "description": "Inspects MIME signatures and Office ZIP structures with Apache Tika, enforcing enrollment and sequential locks before streaming private materials.",
      "badge": "Security"
    },
    {
      "title": "Course Discussions, Notifications & Audit Trails",
      "description": "Includes moderated Q&A threads, a 1-minute scheduler for 24-hour deadline reminders, full admin audit logs, and formula-safe CSV reporting.",
      "badge": "Operations"
    }
  ],
  "interfaceShowcase": [
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image01.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image02.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image03.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image04.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image05.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image06.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image07.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image08.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image09.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image10.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image11.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image12.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image13.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image14.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image15.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image16.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image17.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image18.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image19.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image20.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image21.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image22.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image23.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image24.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image25.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image26.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image27.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image28.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image29.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image30.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image31.webp" },
    { "imageUrl": "/images/projects/edusphere_learning_management_system/image32.webp" }
  ],
  "userFlow": {
    "summary": "Learners browse the catalog, enroll with snapshotted curriculum rules, progress through sequential lessons, complete timed quizzes and assignments, and receive verifiable PDF certificates while instructors grade submissions and admins govern platform operations.",
    "steps": [
      {
        "step": "01",
        "title": "Authentication & Role Routing",
        "description": "Users sign in or register, receiving an HttpOnly edu_session cookie and routing automatically to Student, Instructor, or Admin workspaces.",
        "actorOrNode": "AuthController / Vue Router"
      },
      {
        "step": "02",
        "title": "Course Authoring & Admin Review",
        "description": "Instructors build modules, lessons, weighted evaluations, and assignments, submitting courses for Admin review before catalog publication.",
        "actorOrNode": "CourseController / AdminController"
      },
      {
        "step": "03",
        "title": "Enrollment & Sequential Learning",
        "description": "Students enroll in published courses, locking required items and passing thresholds into enrollment snapshots while tracking lesson completion.",
        "actorOrNode": "LearningController / PostgreSQL"
      },
      {
        "step": "04",
        "title": "Timed Evaluation & Assignment Grading",
        "description": "Learners submit timed quiz attempts and versioned assignments; instructors grade subjective items and publish weighted scores.",
        "actorOrNode": "EvaluationController"
      },
      {
        "step": "05",
        "title": "Certificate Issuance & Verification",
        "description": "Meeting all required items and passing score triggers idempotent PDF certificate generation verifiable publicly via unique EDU codes.",
        "actorOrNode": "CertificateController / PDFBox"
      }
    ]
  },
  "systemArchitecture": {
    "summary": "EduSphere uses a containerized three-tier topology: a Vue 3 TypeScript SPA served by Nginx with CSP headers proxies `/api/` calls to a Java 21 Spring Boot backend, which enforces CSRF/rate-limit filters and persists data in PostgreSQL 17 and mounted private file volumes.",
    "layers": [
      {
        "name": "Client & Edge Proxy Layer",
        "role": "Renders responsive role-based SPA views, enforces route guards, sets Content Security Policy headers, and proxies `/api/` requests.",
        "components": ["Vue 3 SPA", "Vue Router", "Bootstrap", "Nginx"]
      },
      {
        "name": "Security & API Gateway Layer",
        "role": "Validates `HttpOnly` session cookies, `X-EduSphere: 1` anti-CSRF headers, exact `Origin` matching, and IP auth rate limits.",
        "components": ["RequestGuard", "AuthService", "Domain REST Controllers"]
      },
      {
        "name": "Business Logic & Scheduler Layer",
        "role": "Handles curriculum progression, evaluation grading, Tika file inspection, PDF certificate generation, attempt expiry, and deadline reminders.",
        "components": ["CourseService", "LearningService", "EvaluationService", "DeadlineReminders"]
      },
      {
        "name": "Persistence & Messaging Layer",
        "role": "Stores relational state via Flyway-managed schemas, private uploaded files on Docker volumes, and transactional email via Mailpit/SMTP.",
        "components": ["PostgreSQL 17", "Flyway Migrations", "File Storage Volume", "Mailpit"]
      }
    ]
  },
  "databaseDataFlow": {
    "type": "Database Schema / ERD",
    "summary": "PostgreSQL 17 schema versioned across Flyway V1 to V4 tracks users, sessions, modular courses, snapshotted enrollments, assessment attempts, versioned submissions, protected files, discussions, certificates, and audit logs.",
    "entitiesOrPipelines": [
      {
        "name": "users & sessions",
        "type": "Table",
        "fields": ["id", "name", "email", "password", "role", "status", "verified", "token", "expires_at"]
      },
      {
        "name": "courses, modules & lessons",
        "type": "Table",
        "fields": ["id", "instructor_id", "category_id", "status", "min_score", "sequential", "kind", "file_id", "position"]
      },
      {
        "name": "enrollments & enrollment_items",
        "type": "Table",
        "fields": ["id", "user_id", "course_id", "status", "passing_score", "sequential", "item_id", "required"]
      },
      {
        "name": "assessments & attempts",
        "type": "Table",
        "fields": ["id", "course_id", "kind", "weight", "reveal", "questions", "started_at", "expires_at", "snapshot", "score"]
      },
      {
        "name": "assignments, submissions & versions",
        "type": "Table",
        "fields": ["id", "due_at", "penalty", "format", "attachment_id", "file_id", "late", "published", "snapshot"]
      },
      {
        "name": "files, certificates & audit_log",
        "type": "Table",
        "fields": ["id", "mime", "accessed_at", "enrollment_id", "code", "status", "actor_id", "action", "detail"]
      }
    ]
  },
  "technicalImplementation": [
    {
      "category": "Security",
      "title": "Stateless-Free Cookie Auth, CSRF Guard & Rate Limiter",
      "description": "RequestGuard enforces `X-EduSphere: 1` headers and exact `APP_URL` Origin checks on all mutating HTTP methods while rate-limiting `/api/auth/` to 20 requests per minute per IP alongside `HttpOnly` `SameSite=Strict` session cookies.",
      "badge": "CSRF & Auth"
    },
    {
      "category": "Evaluation Integrity",
      "title": "Snapshot-Locked Assessments & 15s Expiry Scheduler",
      "description": "Starting an assessment captures an immutable JSON snapshot of randomized questions and options, auto-closes expired attempts via a 15-second scheduled job, and ignores answers submitted past expiry.",
      "badge": "Scheduler"
    },
    {
      "category": "File Protection",
      "title": "Apache Tika Signature & Office ZIP Verification",
      "description": "FileController verifies uploaded binary magic bytes with Apache Tika and inspects Office document ZIP structures before storing normalized files under UUID keys outside public static roots.",
      "badge": "File Guard"
    },
    {
      "category": "Verification",
      "title": "Containerized PostgreSQL 17 Integration Suite",
      "description": "Verified via 18 JUnit integration tests in IntegrationTest.java against live PostgreSQL 17 and Flyway V1–V4 migrations, plus 51 Nginx smoke requests and Vue TypeScript builds.",
      "badge": "18/18 Passed"
    }
  ],
  "primaryTechSpecs": {
    "programmingLanguage": "Java and TypeScript",
    "framework": "Spring Boot and Vue.js",
    "database": "PostgreSQL"
  },
  "architectureQuality": {
    "badges": [
      "Session CSRF Guard",
      "Flyway Schema Migrations",
      "Role Access Control",
      "Docker Compose Ready"
    ]
  }
}
```
