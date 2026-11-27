package id.edusphere;

import static id.edusphere.common.Data.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.*;

@SpringBootTest
@AutoConfigureMockMvc
class IntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired Data d;
  @Autowired AuthService auth;
  Cookie admin, teacher, student, otherTeacher, otherStudent;
  String adminId, teacherId, studentId, category;

  @BeforeEach
  void setup() {
    adminId = user("ADMIN");
    teacherId = user("INSTRUCTOR");
    studentId = user("STUDENT");
    admin = cookie(adminId);
    teacher = cookie(teacherId);
    student = cookie(studentId);
    otherTeacher = cookie(user("INSTRUCTOR"));
    otherStudent = cookie(user("STUDENT"));
    category = id();
    d.db.update("INSERT INTO categories(id,name) VALUES(?,?)", category, "Test " + id());
  }

  String user(String role) {
    return auth.createUser(
        Map.of("name", "Test " + role, "email", id() + "@test.local", "password", "Password!2026"),
        role);
  }

  Cookie cookie(String uid) {
    var response = new MockHttpServletResponse();
    auth.session(d.one("SELECT * FROM users WHERE id=?", uid), response);
    return new Cookie("edu_session", response.getHeader("Set-Cookie").split("[=;]")[1]);
  }

  ResultActions call(String method, String path, Cookie cookie, Object body) throws Exception {
    var r =
        request(org.springframework.http.HttpMethod.valueOf(method), "/api" + path)
            .header("X-EduSphere", "1")
            .header("Origin", "http://localhost:5173")
            .contentType("application/json");
    if (cookie != null) r.cookie(cookie);
    if (body != null) r.content(d.stringify(body));
    return mvc.perform(r);
  }

  Map<String, Object> ok(String method, String path, Cookie cookie, Object body) throws Exception {
    var result = call(method, path, cookie, body).andReturn();
    assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
    return d.object(result.getResponse().getContentAsString());
  }

  String course(boolean sequential) throws Exception {
    String cid =
        ok(
                "POST",
                "/instructor/courses",
                teacher,
                Map.of(
                    "title",
                    "Kursus Uji",
                    "description",
                    "Materi uji",
                    "objectives",
                    "Tujuan uji",
                    "category_id",
                    category,
                    "sequential",
                    sequential))
            .get("id")
            .toString();
    String mid =
        ok("POST", "/courses/" + cid + "/modules", teacher, Map.of("title", "Modul"))
            .get("id")
            .toString();
    for (int i = 0; i < 2; i++)
      ok(
          "POST",
          "/modules/" + mid + "/lessons",
          teacher,
          Map.of("title", "Pelajaran " + i, "content", "Isi materi", "position", i));
    return cid;
  }

  void publish(String cid) throws Exception {
    ok("POST", "/instructor/courses/" + cid + "/status", admin, Map.of("status", "PUBLISHED"));
  }

  Map<String, Object> enroll(String cid) throws Exception {
    return ok("POST", "/enrollments", student, Map.of("course_id", cid));
  }

  String assessment(String cid, String type, String reveal) throws Exception {
    return ok(
            "POST",
            "/courses/" + cid + "/assessments",
            teacher,
            Map.of(
                "title",
                "Kuis",
                "weight",
                100,
                "reveal",
                reveal,
                "questions",
                List.of(
                    Map.of(
                        "text",
                        "Pertanyaan?",
                        "type",
                        type,
                        "options",
                        List.of("Benar", "Salah"),
                        "correct",
                        List.of(0)))))
        .get("id")
        .toString();
  }

  void lessons(String cid) throws Exception {
    for (var row :
        d.list(
            "SELECT l.id FROM lessons l JOIN modules m ON m.id=l.module_id WHERE m.course_id=?"
                + " ORDER BY l.position",
            cid))
      ok("POST", "/learning/" + cid + "/lessons/" + row.get("id") + "/complete", student, null);
  }

  @Test
  void duplicateEmailAndRoleEscalation() throws Exception {
    var u = d.one("SELECT email FROM users WHERE id=?", studentId);
    assertEquals(
        409,
        call(
                "POST",
                "/auth/register",
                null,
                Map.of(
                    "name",
                    "Duplicate",
                    "email",
                    u.get("email"),
                    "password",
                    "Password!2026",
                    "role",
                    "ADMIN"))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        call("PATCH", "/users/me", student, Map.of("name", "Hacker", "role", "ADMIN"))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403, call("GET", "/admin/users", student, null).andReturn().getResponse().getStatus());
  }

  @Test
  void realRegistrationLoginLogoutAndVerification() throws Exception {
    String email = id() + "@test.local";
    var registration =
        call(
                "POST",
                "/auth/register",
                null,
                Map.of(
                    "name",
                    "Peserta Baru",
                    "email",
                    email,
                    "password",
                    "Password!2026",
                    "role",
                    "ADMIN"))
            .andReturn()
            .getResponse();
    assertEquals(200, registration.getStatus(), registration.getContentAsString());
    var registered = d.object(registration.getContentAsString());
    assertEquals("STUDENT", registered.get("role"));
    assertFalse(registered.containsKey("password"));
    String token = "verify" + id();
    d.db.update(
        "INSERT INTO account_tokens VALUES(?,?,?,?)",
        auth.hash(token),
        registered.get("id"),
        "VERIFY",
        Instant.now().plusSeconds(60).toString());
    ok("POST", "/auth/verify-email", null, Map.of("token", token));
    var login =
        call("POST", "/auth/login", null, Map.of("email", email, "password", "Password!2026"))
            .andReturn()
            .getResponse();
    assertEquals(200, login.getStatus(), login.getContentAsString());
    Cookie logged = new Cookie("edu_session", login.getHeader("Set-Cookie").split("[=;]")[1]);
    assertEquals(email, ok("GET", "/users/me", logged, null).get("email"));
    ok("POST", "/auth/logout", logged, null);
    assertEquals(401, call("GET", "/users/me", logged, null).andReturn().getResponse().getStatus());
  }

  @Test
  void enrollmentRequiredAndDraftHidden() throws Exception {
    String cid = course(false);
    assertEquals(
        404, call("GET", "/courses/" + cid, null, null).andReturn().getResponse().getStatus());
    publish(cid);
    assertEquals(
        403, call("GET", "/learning/" + cid, student, null).andReturn().getResponse().getStatus());
  }

  @Test
  void ownershipAndReviewPolicy() throws Exception {
    String cid = course(false);
    assertEquals(
        403,
        call("PUT", "/instructor/courses/" + cid, otherTeacher, Map.of())
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        call(
                "POST",
                "/instructor/courses/" + cid + "/status",
                teacher,
                Map.of("status", "PUBLISHED"))
            .andReturn()
            .getResponse()
            .getStatus());
    ok(
        "POST",
        "/instructor/courses/" + cid + "/status",
        teacher,
        Map.of("status", "PENDING_REVIEW"));
    publish(cid);
  }

  @Test
  void instructorCanPublishWhenReviewDisabled() throws Exception {
    String cid=course(false);
    try {
      ok("PUT","/admin/settings",admin,Map.of("require_review",false));
      assertEquals(true,ok("GET","/courses/"+cid,teacher,null).get("can_publish"));
      ok("POST","/instructor/courses/"+cid+"/status",teacher,Map.of("status","PUBLISHED"));
    } finally {
      d.db.update("UPDATE settings SET value='true' WHERE key='require_review'");
    }
  }

  @Test
  void duplicateEnrollmentAndCompletionCertificatePdfRevocation() throws Exception {
    String cid = course(false);
    publish(cid);
    var e = enroll(cid);
    assertEquals(e.get("id"), enroll(cid).get("id"));
    assertEquals(
        409,
        call("POST", "/certificates/issue/" + e.get("id"), student, null)
            .andReturn()
            .getResponse()
            .getStatus());
    lessons(cid);
    var cert = ok("POST", "/certificates/issue/" + e.get("id"), student, null);
    assertEquals(
        cert.get("id"), ok("POST", "/certificates/issue/" + e.get("id"), student, null).get("id"));
    var pdf =
        call("GET", "/certificates/" + cert.get("id") + "/download", student, null)
            .andReturn()
            .getResponse();
    assertEquals(200, pdf.getStatus());
    assertTrue(pdf.getContentAsByteArray().length > 500);
    assertEquals(
        403,
        call("GET", "/certificates/" + cert.get("id") + "/download", otherStudent, null)
            .andReturn()
            .getResponse()
            .getStatus());
    ok(
        "POST",
        "/admin/certificates/" + cert.get("id") + "/revoke",
        admin,
        Map.of("reason", "Koreksi administratif"));
    assertEquals(
        "REVOKED", ok("GET", "/certificates/verify/" + cert.get("code"), null, null).get("status"));
    assertEquals(
        404,
        call("GET", "/certificates/verify/EDU-UNKNOWN", null, null)
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void sequentialAccessAndArchiveKeepsSnapshot() throws Exception {
    String cid = course(true);
    publish(cid);
    var e = enroll(cid);
    var ls =
        d.list(
            "SELECT l.* FROM lessons l JOIN modules m ON m.id=l.module_id WHERE m.course_id=? ORDER"
                + " BY l.position",
            cid);
    String second = ls.get(1).get("id").toString();
    var room = ok("GET", "/learning/" + cid, student, null);
    var mods = (List<Map<String, Object>>) room.get("modules");
    var lesson = ((List<Map<String, Object>>) mods.getFirst().get("lessons")).get(1);
    assertEquals(true, lesson.get("locked"));
    assertFalse(lesson.containsKey("content"));
    assertEquals(
        409,
        call("POST", "/learning/" + cid + "/lessons/" + second + "/complete", student, null)
            .andReturn()
            .getResponse()
            .getStatus());
    var first = ls.getFirst();
    ok("POST", "/learning/" + cid + "/lessons/" + first.get("id") + "/complete", student, null);
    var edit = new HashMap<>(first);
    edit.put("archived", true);
    ok("PUT", "/lessons/" + first.get("id"), teacher, edit);
    var progress =
        ok("POST", "/learning/" + cid + "/lessons/" + second + "/complete", student, null);
    assertEquals(100, progress.get("progress"));
    assertEquals(
        2,
        d.db.queryForObject(
            "SELECT count(*) FROM lesson_progress WHERE enrollment_id=?",
            Integer.class,
            e.get("id")));
  }

  @Test
  void timedAttemptIdempotenceAndAnswerPrivacy() throws Exception {
    String cid = course(false), aid = assessment(cid, "SINGLE", "IMMEDIATE");
    publish(cid);
    enroll(cid);
    var attempt = ok("POST", "/assessments/" + aid + "/attempts", student, null);
    assertEquals(
        attempt.get("id"),
        ok("POST", "/assessments/" + aid + "/attempts", student, null).get("id"));
    var q = ((List<Map<String, Object>>) attempt.get("questions")).getFirst();
    assertFalse(q.containsKey("correct"));
    String tid = attempt.get("id").toString(), qid = q.get("id").toString();
    ok("PUT", "/attempts/" + tid + "/answers", student, Map.of("answers", Map.of(qid, List.of(0))));
    d.db.update(
        "UPDATE attempts SET expires_at=? WHERE id=?",
        Instant.now().minusSeconds(1).toString(),
        tid);
    var result =
        ok(
            "POST",
            "/attempts/" + tid + "/submit",
            student,
            Map.of("answers", Map.of(qid, List.of(1))));
    assertEquals(100.0, ((Number) result.get("score")).doubleValue());
    assertEquals(
        result.get("score"),
        ok("POST", "/attempts/" + tid + "/submit", student, Map.of("answers", Map.of()))
            .get("score"));
    assertEquals(
        403,
        call("GET", "/attempts/" + tid, otherStudent, null).andReturn().getResponse().getStatus());
  }

  @Test
  void unpublishedGradesCannotLeakThroughGradebook() throws Exception {
    String cid = course(false), aid = assessment(cid, "SINGLE", "NEVER");
    publish(cid);
    var e = enroll(cid);
    var t = ok("POST", "/assessments/" + aid + "/attempts", student, null);
    String q = ((List<Map<String, Object>>) t.get("questions")).getFirst().get("id").toString();
    assertNull(
        ok(
                "POST",
                "/attempts/" + t.get("id") + "/submit",
                student,
                Map.of("answers", Map.of(q, List.of(0))))
            .get("score"));
    var grades = ok("GET", "/courses/" + cid + "/grades", student, null);
    assertNull(grades.get("final_score"));
    assertNull(((List<Map<String, Object>>) grades.get("grades")).getFirst().get("score"));
    assertEquals(
        403,
        call("GET", "/courses/" + cid + "/grades?user_id=" + teacherId, student, null)
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void manualQuestionsDoNotAutoPass() throws Exception {
    String cid = course(false), aid = assessment(cid, "SHORT", "IMMEDIATE");
    publish(cid);
    enroll(cid);
    lessons(cid);
    var t = ok("POST", "/assessments/" + aid + "/attempts", student, null);
    var result =
        ok("POST", "/attempts/" + t.get("id") + "/submit", student, Map.of("answers", Map.of()));
    assertEquals("NEEDS_REVIEW", result.get("status"));
    assertNull(result.get("score"));
    ok(
        "POST",
        "/attempts/" + t.get("id") + "/grade",
        teacher,
        Map.of("score", 85, "reason", "Rubrik penilaian", "feedback", "Baik"));
    assertEquals(
        1,
        d.db.queryForObject(
            "SELECT count(*) FROM certificates c JOIN enrollments e ON e.id=c.enrollment_id WHERE"
                + " e.course_id=?",
            Integer.class,
            cid));
  }

  @Test
  void assignmentDeadlineRevisionGradingAndAudit() throws Exception {
    String cid = course(false);
    String aid =
        ok(
                "POST",
                "/courses/" + cid + "/assignments",
                teacher,
                Map.of(
                    "title",
                    "Tugas",
                    "instructions",
                    "Kerjakan",
                    "format",
                    "TEXT",
                    "weight",
                    100,
                    "due_at",
                    Instant.now().minusSeconds(3600).toString()))
            .get("id")
            .toString();
    publish(cid);
    enroll(cid);
    assertEquals(
        409,
        call("POST", "/assignments/" + aid + "/submissions", student, Map.of("content", "Jawaban"))
            .andReturn()
            .getResponse()
            .getStatus());
    d.db.update("UPDATE assignments SET allow_late=true,penalty=10 WHERE id=?", aid);
    var s =
        ok("POST", "/assignments/" + aid + "/submissions", student, Map.of("content", "Jawaban"));
    assertEquals("LATE", s.get("status"));
    ok(
        "POST",
        "/submissions/" + s.get("id") + "/grade",
        teacher,
        Map.of("status", "RETURNED", "reason", "Rubrik", "feedback", "Tambahkan pembanding."));
    var room = ok("GET", "/learning/" + cid, student, null);
    var returned = ((List<Map<String, Object>>) room.get("submissions")).getFirst();
    assertEquals("RETURNED", returned.get("status"));
    assertEquals("Tambahkan pembanding.", returned.get("feedback"));
    assertNull(returned.get("score"));
    ok("POST", "/assignments/" + aid + "/submissions", student, Map.of("content", "Revisi"));
    assertEquals(
        1,
        d.db.queryForObject(
            "SELECT count(*) FROM submission_versions WHERE submission_id=?",
            Integer.class,
            s.get("id")));
    assertEquals(
        403,
        call(
                "POST",
                "/submissions/" + s.get("id") + "/grade",
                otherTeacher,
                Map.of("score", 100, "reason", "Invalid"))
            .andReturn()
            .getResponse()
            .getStatus());
    ok(
        "POST",
        "/submissions/" + s.get("id") + "/grade",
        teacher,
        Map.of("score", 90, "reason", "Rubrik", "feedback", "Baik"));
    assertEquals(
        80,
        d.db.queryForObject(
            "SELECT score FROM submissions WHERE id=?", Integer.class, s.get("id")));
    assertTrue(
        d.exists(
            "SELECT id FROM audit_log WHERE object_id=? AND action='SUBMISSION_GRADE'",
            s.get("id")));
    assertEquals(
        409,
        call(
                "POST",
                "/assignments/" + aid + "/submissions",
                student,
                Map.of("content", "Ubah setelah dinilai"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void paidCourseNeverActivatesEnrollment() throws Exception {
    String cid = course(false);
    d.db.update("UPDATE courses SET price=100000 WHERE id=?", cid);
    publish(cid);
    assertEquals(
        409,
        call("POST", "/enrollments", student, Map.of("course_id", cid))
            .andReturn()
            .getResponse()
            .getStatus());
    assertFalse(
        d.exists("SELECT id FROM enrollments WHERE user_id=? AND course_id=?", studentId, cid));
  }

  @Test
  void blockedAccountLosesExistingSession() throws Exception {
    ok("PATCH", "/admin/users/" + studentId, admin, Map.of("status", "BLOCKED"));
    assertEquals(
        401, call("GET", "/users/me", student, null).andReturn().getResponse().getStatus());
    var u = d.one("SELECT email FROM users WHERE id=?", studentId);
    assertEquals(
        401,
        call(
                "POST",
                "/auth/login",
                null,
                Map.of("email", u.get("email"), "password", "Password!2026"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void passwordResetSingleUseAndExpires() throws Exception {
    String token = "test-token-" + id();
    d.db.update(
        "INSERT INTO account_tokens VALUES(?,?,?,?)",
        auth.hash(token),
        studentId,
        "RESET",
        Instant.now().plusSeconds(60).toString());
    ok(
        "POST",
        "/auth/reset-password",
        null,
        Map.of("token", token, "password", "NewPassword!2026"));
    assertEquals(
        404,
        call(
                "POST",
                "/auth/reset-password",
                null,
                Map.of("token", token, "password", "AnotherPassword!2026"))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        401, call("GET", "/users/me", student, null).andReturn().getResponse().getStatus());
    String expired = "expired" + id();
    d.db.update(
        "INSERT INTO account_tokens VALUES(?,?,?,?)",
        auth.hash(expired),
        studentId,
        "RESET",
        Instant.now().minusSeconds(1).toString());
    assertEquals(
        404,
        call(
                "POST",
                "/auth/reset-password",
                null,
                Map.of("token", expired, "password", "Password!2026"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void forbiddenFileAndPrivateFileAccess() throws Exception {
    String cid = course(false);
    publish(cid);
    enroll(cid);
    var bad =
        new MockMultipartFile(
            "file", "evil.pdf", "application/pdf", "<script>alert(1)</script>".getBytes());
    assertEquals(
        400,
        mvc.perform(
                multipart("/api/files")
                    .file(bad)
                    .param("course_id", cid)
                    .cookie(teacher)
                    .header("X-EduSphere", "1"))
            .andReturn()
            .getResponse()
            .getStatus());
    var good =
        new MockMultipartFile("file", "materi.txt", "text/plain", "Materi belajar".getBytes());
    var res =
        mvc.perform(
                multipart("/api/files")
                    .file(good)
                    .param("course_id", cid)
                    .cookie(teacher)
                    .header("X-EduSphere", "1"))
            .andReturn()
            .getResponse();
    assertEquals(200, res.getStatus(), res.getContentAsString());
    String fid = d.object(res.getContentAsString()).get("id").toString();
    assertEquals(
        401, call("GET", "/files/" + fid, null, null).andReturn().getResponse().getStatus());
    assertEquals(
        403, call("GET", "/files/" + fid, student, null).andReturn().getResponse().getStatus());
    assertEquals(
        200, call("GET", "/files/" + fid, teacher, null).andReturn().getResponse().getStatus());
    String lesson=d.one("SELECT l.id FROM lessons l JOIN modules m ON m.id=l.module_id WHERE m.course_id=? LIMIT 1",cid).get("id").toString();
    d.db.update("UPDATE lessons SET file_id=? WHERE id=?",fid,lesson);
    assertEquals(200,call("GET","/files/"+fid,student,null).andReturn().getResponse().getStatus());
    d.db.update("UPDATE lessons SET file_id=NULL WHERE id=?",lesson);
    assertEquals(409,call("DELETE","/files/"+fid,teacher,null).andReturn().getResponse().getStatus());
  }

  @Test
  void discussionPermissionsLockAndModeration() throws Exception {
    String cid = course(false);
    publish(cid);
    enroll(cid);
    String tid =
        ok(
                "POST",
                "/courses/" + cid + "/discussions",
                student,
                Map.of("title", "Pertanyaan", "content", "Bagaimana?", "user_id", teacherId))
            .get("id")
            .toString();
    assertEquals(studentId, d.one("SELECT user_id FROM threads WHERE id=?", tid).get("user_id"));
    assertEquals(
        403,
        call("POST", "/discussions/" + tid + "/posts", otherStudent, Map.of("content", "Invalid"))
            .andReturn()
            .getResponse()
            .getStatus());
    ok("POST", "/discussions/" + tid + "/posts", teacher, Map.of("content", "Jawaban"));
    ok("PATCH", "/discussions/" + tid, teacher, Map.of("locked", true, "reason", "Selesai"));
    assertEquals(
        409,
        call("POST", "/discussions/" + tid + "/posts", student, Map.of("content", "Terlambat"))
            .andReturn()
            .getResponse()
            .getStatus());
    ok("PATCH", "/discussions/" + tid, teacher, Map.of("hidden", true, "reason", "Moderasi"));
    assertTrue(d.exists("SELECT id FROM threads WHERE id=? AND hidden=true", tid));
  }

  @Test
  void csrfAndPublicationValidation() throws Exception {
    assertEquals(
        403,
        mvc.perform(post("/api/auth/logout").cookie(student))
            .andReturn()
            .getResponse()
            .getStatus());
    String cid = course(false);
    assessment(cid, "SINGLE", "IMMEDIATE");
    ok(
        "POST",
        "/courses/" + cid + "/assignments",
        teacher,
        Map.of("title", "Tugas", "instructions", "Baca", "weight", 50));
    assertEquals(
        400,
        call("POST", "/instructor/courses/" + cid + "/status", admin, Map.of("status", "PUBLISHED"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void adminReportsAndCsv() throws Exception {
    String cid = course(false);
    publish(cid);
    enroll(cid);
    var r = ok("GET", "/admin/reports?course=" + cid, admin, null);
    assertEquals(1, ((Number) r.get("total")).intValue());
    var csv =
        call("GET", "/admin/reports?course=" + cid + "&csv=true", admin, null)
            .andReturn()
            .getResponse();
    assertEquals(200, csv.getStatus());
    assertTrue(csv.getContentAsString().contains("Kursus Uji"));
    assertEquals(
        403, call("GET", "/admin/reports", teacher, null).andReturn().getResponse().getStatus());
  }
}
