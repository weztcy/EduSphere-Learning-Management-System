# Kontrak REST API

Base URL browser: `/api`, melalui Nginx/Vite. JSON UTF-8, nama properti `snake_case`. ID resource berupa UUID string. Tanggal request memakai ISO-8601 dengan offset/zona waktu, misalnya `2026-11-10T09:00:00+07:00`; backend menormalisasi UTC. Daftar yang dipaginasi menggunakan `{items: [...], total: number, page: number, size: number}`. Endpoint list lain mengembalikan array sesuai tabel. Kolom nullable tetap bernilai `null`, bukan nol.

## Autentikasi, keamanan, status

Login/register mengembalikan user tanpa hash password dan menetapkan cookie `edu_session` HttpOnly, SameSite Strict, Path `/`, kedaluwarsa 7 hari. Simpan cookie pada client; browser menggunakan credentials same-origin. Tidak ada bearer token di localStorage. `SECURE_COOKIE=true` untuk HTTPS.

**Semua POST/PUT/PATCH/DELETE harus membawa `X-EduSphere: 1`.** Jika header Origin ada, nilainya wajib sama persis dengan APP_URL. Server tidak mengizinkan CORS lintas origin. Custom client dapat menggunakan cookie jar dan header tersebut.

Respons sukses saat ini memakai **200**, termasuk create, delete dan submit. Error JSON: `{ "message": "Penjelasan dalam Bahasa Indonesia" }`.

| Status | Arti |
|---|---|
| 400 | Field wajib hilang, tipe/rentang/enum salah, publikasi belum lengkap, signature berkas tidak cocok |
| 401 | Sesi tidak ada/kedaluwarsa/dinonaktifkan, kredensial salah |
| 403 | Peran/kepemilikan/enrollment/urutan tidak memenuhi, CSRF/origin gagal |
| 404 | Resource tidak ada, draft tidak publik, token reset/verifikasi tidak valid/kedaluwarsa |
| 409 | Unik/relasi database, attempt/tugas tidak lagi tersedia, belum memenuhi kelulusan, pembayaran nonaktif |
| 413 | Ukuran multipart melebihi batas global 50 MB |
| 429 | Lebih dari 20 permintaan autentikasi per menit per IP; Retry-After 60 detik |
| 500 | Kesalahan internal; detail SQL/stack tidak dibuka kepada client |

Peran: `ADMIN`, `INSTRUCTOR`, `STUDENT`. **Manager kursus** = ADMIN atau INSTRUCTOR pemilik. **Anggota kursus** = manager atau peserta dengan enrollment Active/Completed. Pengguna yang berubah peran/status diakhiri semua sesinya. Peran frontend tidak menjadi dasar izin backend.

## Schema request

Field bertanda * wajib. Properti opsional yang tidak diberikan memakai default; PUT metadata merupakan penggantian field, bukan patch parsial.

### Akun

- `Register`: `name*` string 1–120, `email*` format email maks254, `password*` 10–72 karakter. Selalu STUDENT meskipun client mengirim role lain.
- `Login`: `email*`, `password*` maks72. Respons kegagalan generik.
- `Forgot`: `email*`. Respons sama untuk email terdaftar/tidak.
- `Reset`: `token*` string, `password*` 10–72. Token di-hash, satu kali, 30 menit. Reset membatalkan semua sesi.
- `Verify`: `token*` string; token satu kali, 24 jam.
- `Profile`: `name*` 1–120, `bio` maks3000. `role`/`status` ditolak.
- `Password`: `current_password*`, `password*` baru 10–72.
- `AdminUserCreate`: Register + `role` enum (default STUDENT).
- `AdminUserPatch`: `role` opsional, `status` opsional enum ACTIVE/INACTIVE/BLOCKED. Admin tidak dapat menonaktifkan/menurunkan dirinya.

### Kursus dan kurikulum

- `CourseInput`: `title*` maks200, `category_id*` UUID kategori aktif, `summary` maks500, `description` maks30000, `objectives` maks5000 (satu tujuan per baris), `level` Pemula/Menengah/Lanjutan (default Pemula), `language` maks40 (default Bahasa Indonesia), `duration` integer1–100000 menit (default60), `price` integer0–1.000.000.000 IDR (default0), `min_score` integer0–100 (default70), `sequential` bool (defaultfalse), `thumbnail_id` nullable UUID file PNG/JPEG kursus itu. Create otomatis Draft dan pemilik dari sesi; client tidak dapat mengubah kepemilikan.
- `CourseStatus`: `status` DRAFT/PENDING_REVIEW/PUBLISHED/REJECTED/ARCHIVED, `reason` maks2000 (wajib untuk REJECTED). Publish/review memvalidasi metadata, kategori, minimal satu pelajaran, dan total bobot evaluasi+tugas 100% bila ada evaluasi. Publikasi pengajar hanya jika require_review=false.
- `Prerequisites`: `ids` array UUID kursus Published, maks20, tanpa diri sendiri/siklus.
- `ModuleInput`: `title*` maks200, `position` integer0–10000, `archived` boolean pada PUT.
- `LessonInput`: `title*` maks200, `kind` TEXT/VIDEO/DOCUMENT/PRESENTATION/LINK (defaultTEXT), `content` maks100000 (wajib untuk TEXT), `url` http/https maks2000, `file_id` nullable UUID kursus terkait, `duration` integer1–10000 (default10), `required` bool defaulttrue, `downloadable` bool defaulttrue, `position` integer0–10000, `archived` bool defaultfalse. Non-text memerlukan URL atau file. Arsip tidak menghapus ID/progres/enrollment item.
- `EnrollmentInput`: `course_id*`. Published+gratis+prasyarat selesai; pemanggilan berulang mengembalikan enrollment yang sama.

### Evaluasi

- `Question`: `text*` maks5000, `type` SINGLE/MULTIPLE/BOOLEAN/SHORT (defaultSINGLE), `weight` integer1–100 (default1), `options` array2–10 string maks1000 (kecuali SHORT), `correct` array indeks opsi berbasis0 (satu untuk SINGLE/BOOLEAN, satu atau lebih untuk MULTIPLE), `explanation` maks5000. ID soal selalu dibuat server. SHORT diabaikan untuk auto-score dan masuk review manual.
- `AssessmentInput`: `title*` maks200, `instructions` maks10000, `kind` QUIZ/EXAM, `duration` integer1–240 menit (default20), `max_attempts` integer1–100 (default3), `min_score` integer0–100 (default70), `required` bool defaulttrue, `weight` integer0–100 (default50), `opens_at`/`closes_at` nullable ISO datetime (akhir setelah awal), `randomize` bool defaultfalse, `reveal` IMMEDIATE/AFTER_END/NEVER, `questions*` array1–100 Question.
- `Answers`: `{ "answers": { "question-uuid": [0], "other-question": [0,2], "short-id": "Jawaban teks" } }`. Semua ID/tipe/indeks divalidasi. Maks serialized100000. Attempt InProgress dikembalikan saat start berulang; snapshot soal/opsi disimpan. Setelah submitted, request save/submit mengembalikan hasil lama tanpa mengubah jawaban.
- `AttemptGrade`: `score` integer0–100, `feedback` maks10000, `reason*` maks2000. Hanya setelah submit; hasil subjektif/manual menjadi Submitted dengan nilai. Audit menyimpan nilai lama/baru dan alasan.

### Tugas

- `AssignmentInput`: `title*` maks200, `instructions*` maks30000, `attachment_id` nullable UUID kursus, `due_at` nullable ISO datetime, `allow_late` bool defaultfalse, `penalty` integer0–100 poin default0, `format` TEXT/FILE/BOTH defaultBOTH, `required` bool defaulttrue, `weight` integer0–100 default50, `min_score` integer0–100 default70, `max_size` integer1–52428800 default10485760 bytes, `extensions` string dipisah koma (default `pdf,docx,pptx,txt,zip`). Jenis yang didukung: pdf/docx/pptx/txt/zip/png/jpg/mp4.
- `SubmissionInput`: `content` maks100000, `file_id` nullable UUID milik peserta dalam kursus. TEXT memerlukan teks, FILE memerlukan berkas, BOTH memerlukan keduanya. Tidak menerima identitas peserta dari request.
- `SubmissionGrade`: AttemptGrade + `status` GRADED/RETURNED. Jika late, penalti poin otomatis dikurangi, minimal0. GRADED langsung dipublikasikan. RETURNED mengizinkan revisi menurut tenggat. Revisi menyimpan snapshot versi sebelumnya.

### Diskusi, admin, notifikasi

- `ThreadInput`: `title*` maks200, `content*` maks20000.
- `PostInput`: `content*` maks20000.
- `ThreadPatch`: judul+isi untuk edit, atau `hidden`/`pinned`/`locked` boolean + `reason*` maks2000 untuk moderator. Posting sendiri tidak memberi hak moderasi.
- `PostPatch`: isi untuk edit, atau `hidden` + `reason*` bagi moderator.
- `ReportInput` / `RevokeInput`: `reason*` maks2000.
- `CategoryInput`: `name*` maks100; PATCH juga `archived` boolean.
- `EnrollmentPatch`: `status` ACTIVE/SUSPENDED/CANCELLED, `reason*`. Riwayat Completed tidak diubah lewat endpoint ini.
- `SettingsInput`: `require_review` boolean.

## Endpoint dan response

### Akun

| Method + path | Izin | Request → response |
|---|---|---|
| GET /health | Publik | `{status:"UP",service:"EduSphere"}`; memeriksa DB |
| POST /auth/register | Publik | Register → User + Set-Cookie |
| POST /auth/login | Publik | Login → User + Set-Cookie |
| POST /auth/logout | Sesi opsional | — → message; hapus sesi/cookie |
| POST /auth/forgot-password | Publik | Forgot → message generik |
| POST /auth/reset-password | Publik | Reset → message |
| POST /auth/verify-email | Publik | Verify → message |
| POST /auth/resend-verification | Login | — → message; email token baru |
| GET /users/me | Login, termasuk belum terverifikasi | User |
| PATCH /users/me | Login/terverifikasi bila diwajibkan | Profile → User |
| POST /users/me/password | Login | Password → message + hapus cookie |

User response: `id,name,email,role,status,bio,verified,created_at,last_active`; tidak ada hash password/session.

### Kursus

| Method + path | Izin | Request/query → response |
|---|---|---|
| GET /categories | Publik | Array Category aktif: id,name,archived |
| GET /courses | Publik | q,category,sort=newest/relevance,page=1,size=9 (maks50) → page Course dengan instructor_name,category_name,students |
| GET /courses/{cid} | Published publik atau manager | Course + modules/lessons metadata,prerequisites,students. Isi/file/URL materi tidak ada untuk publik/peserta pada route katalog. |
| GET /instructor/courses | Instructor/Admin | page=1,size tetap20 → page Course milik sendiri / semua untuk admin |
| POST /instructor/courses | Instructor/Admin | CourseInput → Course |
| PUT /instructor/courses/{cid} | Manager | CourseInput → Course |
| POST /instructor/courses/{cid}/status | Manager, dengan aturan review | CourseStatus → Course |
| PUT /instructor/courses/{cid}/prerequisites | Manager | Prerequisites → message |
| POST /courses/{cid}/modules | Manager | ModuleInput → Module |
| PUT /modules/{mid} | Manager | ModuleInput → message |
| POST /modules/{mid}/lessons | Manager | LessonInput → Lesson |
| PUT /lessons/{lid} | Manager | LessonInput → Lesson |
| GET /courses/{cid}/participants | Manager | page=1,size20 → page Enrollment + name,email,summary |
| GET /courses/{cid}/analytics | Manager | from,to ISO; csv=true opsional → total,completed,completion_rate,average_score,by_status,recent_activity; atau CSV peserta maks5000 |

Course response berisi semua metadata input ditambah `id,instructor_id,status,review_note,created_at,updated_at,instructor_name,category_name`. Module: id,course_id,title,position,archived,lessons (pada detail). Lesson: id,module_id dan properti LessonInput. CoursePublished dapat diarsipkan; history tetap ada.

### Pembelajaran, evaluasi dan tugas

| Method + path | Izin | Request/query → response |
|---|---|---|
| POST /enrollments | Student | EnrollmentInput → Enrollment |
| GET /enrollments | Login | Array enrollment milik sendiri + metadata kursus + Summary |
| GET /learning/{cid} | Anggota | Course + enrollment, modules,completed_lessons,summary,assessments,assignments,submissions,attempts. Locked lesson tidak mengembalikan content/url/file_id. Manager mendapat preview tanpa enrollment. |
| POST /learning/{cid}/lessons/{lid}/complete | Student anggota | — → Summary; idempoten |
| GET /courses/{cid}/grades | Anggota/manager | user_id opsional; peserta hanya dirinya; manager tanpa user_id → array peserta+summary (maks100) |
| POST /courses/{cid}/assessments | Manager | AssessmentInput → `{id}` |
| DELETE /assessments/{aid} | Manager | — → message; arsip untuk enrollment baru |
| POST /assessments/{aid}/attempts | Student anggota | — → AttemptView |
| GET /attempts/{tid} | Pemilik aktif atau manager | AttemptView |
| PUT /attempts/{tid}/answers | Student pemilik | Answers → AttemptView |
| POST /attempts/{tid}/submit | Student pemilik | Answers → AttemptView; jawaban terlambat diabaikan, simpan terakhir dipakai |
| POST /attempts/{tid}/grade | Manager | AttemptGrade → message |
| POST /courses/{cid}/assignments | Manager | AssignmentInput → Assignment |
| DELETE /assignments/{aid} | Manager | — → message; arsip untuk enrollment baru |
| POST /assignments/{aid}/submissions | Student anggota | SubmissionInput → Submission |
| GET /courses/{cid}/review-queue | Manager | `{submissions:[...],attempts:[...]}` maks100 masing-masing, termasuk identitas peserta |
| POST /submissions/{sid}/grade | Manager | SubmissionGrade → message |

Enrollment: id,user_id,course_id,status,created_at,last_lesson_id,passing_score,sequential. Daftar aktivitas saat pendaftaran disimpan terpisah; bukan berdasarkan kurikulum terbaru secara diam-diam.

Summary: `{progress:integer, completed_items:integer, required_items:integer, final_score:number|null, eligible:boolean, status:string, grades:[{id,title,kind,weight,min_score,required,score:number|null,feedback,passed:boolean|null}]}`. Progres berdasarkan seluruh item wajib; penilaian selesai dan kelulusan dibedakan. Nilai yang tidak dipublikasikan juga disembunyikan dari gradebook/final_score peserta.

AttemptView: id,assessment_id,user_id,number,started_at,expires_at,submitted_at,status,answers,score,feedback,title,questions. Snapshot mentah tidak dikirim. `correct`/`explanation` hanya ada bagi manager atau setelah submit saat aturan reveal mengizinkan. Definisi assessment di ruang belajar peserta tidak membawa kunci/soal sebelum attempt. Waktu expiry final ditentukan server; scheduler mengakhiri attempt max sekitar15 detik setelah expiry. Jumlah attempt dan enrollment dicek backend.

Submission: id,assignment_id,user_id,content,file_id,submitted_at,status,late,score,feedback,graded_by,published. Published false berarti nilai belum dapat dilihat peserta di ruang belajar.

### Berkas dan sertifikat

| Method + path | Izin | Request → response |
|---|---|---|
| POST /files | Anggota | Multipart `course_id*`, `file*` → FileAsset |
| GET /files/{fid} | Pemilik/manager/peserta yang berhak | download=true opsional → binary Resource + Content-Type/Content-Disposition. Thumbnail gambar kursus Published publik. Materi privat memerlukan lesson enrollment, urutan, dan izin unduh. Lampiran tugas pengajar dapat diakses anggota tugas. |
| DELETE /files/{fid} | Manager | — → message; semua referensi materi/tugas/thumbnail harus dilepas |
| GET /certificates | Login | Array sertifikat milik sendiri |
| POST /certificates/issue/{eid} | Pemilik/admin | — → Certificate; memeriksa semua syarat, idempoten |
| GET /certificates/verify/{code} | Publik | code,student_name,course_title,instructor_name,issued_at,status; tanpa email/ID peserta |
| GET /certificates/{cid}/download | Pemilik/admin | PDF jika Valid; Revoked ditolak |

FileAsset: id,owner_id,course_id,name,mime,size,extension,created_at. Nama file bukan storage path. Tipe didukung pdf/docx/pptx/txt/zip/png/jpg/jpeg/mp4/webm. Dokumen Office diperiksa struktur ZIP; file tidak dieksekusi. Private file tidak disajikan sebagai folder static.

Certificate: id,enrollment_id,code,student_name,course_title,instructor_name,issued_at,status,reason. Nama/kursus merupakan snapshot terbit; unique enrollment mencegah sertifikat ganda. Kelulusan otomatis dapat memicu penerbitan tanpa pemanggilan issue manual.

### Komunitas dan notifikasi

| Method + path | Izin | Request/query → response |
|---|---|---|
| GET /courses/{cid}/discussions | Anggota | page=1,size20 → page Thread + author,posts (maks100/topik). Konten hidden hanya untuk moderator. |
| POST /courses/{cid}/discussions | Anggota | ThreadInput → `{id}` |
| POST /discussions/{tid}/posts | Anggota, topik unlocked/visible | PostInput → `{id}` |
| PATCH /discussions/{tid} | Penulis atau manager | ThreadPatch → message |
| PATCH /posts/{pid} | Penulis atau manager | PostPatch → message |
| POST /discussions/{tid}/report | Anggota | ReportInput → message |
| GET /notifications | Login | page=1,size20 → page Notification |
| POST /notifications/{nid}/read | Pemilik | — → message; tidak mengubah notifikasi user lain |

Thread: id,course_id,user_id,title,content,pinned,locked,hidden,created_at,author,posts. Post: id,thread_id,user_id,content,hidden,created_at,author. Penulis dan waktu ditetapkan server. Notification: id,user_id,message,link,is_read,created_at.

### Operasional admin

| Method + path | Izin | Request/query → response |
|---|---|---|
| GET /dashboard | Login | `{stats:{label:number},notifications:[...],deadlines:[...],unread:number}` sesuai peran |
| GET /admin/users | Admin | q,page=1,size20 → page User |
| POST /admin/users | Admin | AdminUserCreate → User |
| PATCH /admin/users/{uid} | Admin | AdminUserPatch → User; semua sesi target dibatalkan |
| GET /admin/categories | Admin | Array Category + courses count |
| POST /admin/categories | Admin | CategoryInput → Category |
| PATCH /admin/categories/{cid} | Admin | CategoryInput → message |
| DELETE /admin/categories/{cid} | Admin | — → message; hanya kategori tak digunakan |
| GET /admin/audit | Admin | q(aktor/tindakan),from,to,page=1,size30 → page AuditLog + actor |
| GET /admin/certificates | Admin | Array Certificate terbaru maks100 |
| POST /admin/certificates/{cid}/revoke | Admin | RevokeInput → message |
| PATCH /admin/enrollments/{eid} | Admin | EnrollmentPatch → message |
| GET /admin/settings | Admin | require_review,payments_enabled:false |
| PUT /admin/settings | Admin | SettingsInput → message |
| GET /admin/moderation | Admin | Array report + topik/pelapor, terbaru maks100 |
| GET /admin/reports | Admin | from,to ISO,course,category,status,user(nama/email),page=1,size20; csv=true → CSV maks5000 |
| GET /payments | Login | `{enabled:false,items:[],message}`; gateway belum dipilih |

AuditLog: id,actor_id,action,object_id,detail (serialized JSON),created_at,actor. CSV mengutip sel dan menetralkan prefix formula. Endpoint pembayaran sukses/webhook tidak tersedia; client tidak dapat menyetel Paid atau mengaktifkan enrollment berbayar.

## Contoh client

```javascript
await fetch('/api/auth/login', {
  method: 'POST', credentials: 'same-origin',
  headers: {'Content-Type':'application/json','X-EduSphere':'1'},
  body: JSON.stringify({email:'peserta@edusphere.local',password:'EduSphere!2026'})
});
await fetch('/api/enrollments', {
  method:'POST', credentials:'same-origin',
  headers:{'Content-Type':'application/json','X-EduSphere':'1'},
  body:JSON.stringify({course_id:'uuid-kursus-published'})
});
```

Definisi endpoint otoritatif berada pada controller domain di `backend/src/main/java/id/edusphere/`. Dokumentasi ini mencakup request, response, validasi, status dan otorisasi; belum ada endpoint Swagger/OpenAPI otomatis.
