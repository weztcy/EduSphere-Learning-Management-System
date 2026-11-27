package id.edusphere.evaluation;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import id.edusphere.learning.LearningService;
import jakarta.servlet.http.*;
import java.time.Instant;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class EvaluationController {
  final Data d;
  final AuthService a;
  final CourseService c;
  final EvaluationService v;
  final LearningService l;

  public EvaluationController(
      Data d, AuthService a, CourseService c, EvaluationService v, LearningService l) {
    this.d = d;
    this.a = a;
    this.c = c;
    this.v = v;
    this.l = l;
  }

  @DeleteMapping("/assessments/{aid}")
  Object archiveAssessment(HttpServletRequest req, @PathVariable String aid) {
    var u = a.require(req);
    var def = d.one("SELECT * FROM assessments WHERE id=?", aid);
    c.manage(u, def.get("course_id").toString());
    d.db.update("UPDATE assessments SET archived=true WHERE id=?", aid);
    d.audit(u.get("id").toString(), "ASSESSMENT_ARCHIVED", aid, Map.of());
    return Map.of("message", "Evaluasi diarsipkan.");
  }

  @DeleteMapping("/assignments/{aid}")
  Object archiveAssignment(HttpServletRequest req, @PathVariable String aid) {
    var u = a.require(req);
    var def = d.one("SELECT * FROM assignments WHERE id=?", aid);
    c.manage(u, def.get("course_id").toString());
    d.db.update("UPDATE assignments SET archived=true WHERE id=?", aid);
    d.audit(u.get("id").toString(), "ASSIGNMENT_ARCHIVED", aid, Map.of());
    return Map.of("message", "Tugas diarsipkan.");
  }

  @PostMapping("/courses/{cid}/assessments")
  Object create(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    return Map.of("id", v.assessment(a.require(req), cid, b));
  }

  @PostMapping("/assessments/{aid}/attempts")
  Object start(HttpServletRequest req, @PathVariable String aid) {
    return v.start(a.role(req, "STUDENT"), aid);
  }

  @GetMapping("/attempts/{tid}")
  Object attempt(HttpServletRequest req, @PathVariable String tid) {
    var u = a.require(req);
    var t = d.one("SELECT * FROM attempts WHERE id=?", tid);
    var def = d.one("SELECT course_id FROM assessments WHERE id=?", t.get("assessment_id"));
    boolean manager = c.manages(u, c.course(def.get("course_id").toString()));
    if (!manager) c.enrollment(u, def.get("course_id").toString());
    return v.view(t, u, manager);
  }

  @PutMapping("/attempts/{tid}/answers")
  Object save(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    return v.save(a.role(req, "STUDENT"), tid, b, false);
  }

  @PostMapping("/attempts/{tid}/submit")
  Object submit(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    return v.save(a.role(req, "STUDENT"), tid, b, true);
  }

  @PostMapping("/attempts/{tid}/grade")
  @Transactional
  Object manual(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var t =
        d.one(
            "SELECT t.*,a.course_id FROM attempts t JOIN assessments a ON a.id=t.assessment_id"
                + " WHERE t.id=? FOR UPDATE OF t",
            tid);
    c.manage(u, t.get("course_id").toString());
    Problem.check(!t.get("status").equals("IN_PROGRESS"), 409, "Attempt belum disubmit.");
    String reason = required(b, "reason", 2000);
    int score = num(b, "score", 0, 0, 100);
    d.audit(
        u.get("id").toString(),
        "ATTEMPT_GRADE",
        tid,
        Map.of(
            "previous",
            Objects.toString(t.get("score"), "ungraded"),
            "score",
            score,
            "reason",
            reason));
    d.db.update(
        "UPDATE attempts SET score=?,status='SUBMITTED',feedback=? WHERE id=?",
        score,
        text(b, "feedback", 10000),
        tid);
    l.check(
        d.one(
                "SELECT id FROM enrollments WHERE user_id=? AND course_id=?",
                t.get("user_id"),
                t.get("course_id"))
            .get("id")
            .toString());
    return Map.of("message", "Nilai dipublikasikan.");
  }

  @PostMapping("/courses/{cid}/assignments")
  Object assignment(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    c.manage(a.require(req), cid);
    String aid = id();
    String ext = text(b, "extensions", 200);
    if (ext.isBlank()) ext = "pdf,docx,pptx,txt,zip";
    for (String e : ext.split(","))
      Problem.check(
          Set.of("pdf", "docx", "pptx", "txt", "zip", "png", "jpg", "mp4").contains(e.trim()),
          400,
          "Ekstensi tugas tidak didukung.");
    d.db.update(
        "INSERT INTO"
            + " assignments(id,course_id,title,instructions,due_at,allow_late,penalty,format,required,weight,min_score,max_size,extensions)"
            + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
        aid,
        cid,
        required(b, "title", 200),
        required(b, "instructions", 30000),
        date(b, "due_at"),
        bool(b, "allow_late", false),
        num(b, "penalty", 0, 0, 100),
        choice(b, "format", "BOTH", "TEXT", "FILE", "BOTH"),
        bool(b, "required", true),
        num(b, "weight", 50, 0, 100),
        num(b, "min_score", 70, 0, 100),
        num(b, "max_size", 10485760, 1, 52428800),
        ext);
    String attachment = text(b, "attachment_id", 36);
    if (!attachment.isBlank()) {
      d.one("SELECT id FROM files WHERE id=? AND course_id=?", attachment, cid);
      d.db.update("UPDATE assignments SET attachment_id=? WHERE id=?", attachment, aid);
    }
    return d.one("SELECT * FROM assignments WHERE id=?", aid);
  }

  @PostMapping("/assignments/{aid}/submissions")
  @Transactional
  Object submission(
      HttpServletRequest req, @PathVariable String aid, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "STUDENT");
    var def = d.one("SELECT * FROM assignments WHERE id=?", aid);
    var e = c.enrollment(u, def.get("course_id").toString());
    d.one("SELECT id FROM enrollments WHERE id=? FOR UPDATE", e.get("id"));
    d.one(
        "SELECT item_id FROM enrollment_items WHERE enrollment_id=? AND kind='ASSIGNMENT' AND"
            + " item_id=?",
        e.get("id"),
        aid);
    boolean late =
        def.get("due_at") != null
            && Instant.now().isAfter(Instant.parse(def.get("due_at").toString()));
    Problem.check(!late || (boolean) def.get("allow_late"), 409, "Tenggat tugas telah berakhir.");
    String content = text(b, "content", 100000), fid = text(b, "file_id", 36);
    String format = def.get("format").toString();
    Problem.check(format.equals("FILE") || !content.isBlank(), 400, "Jawaban teks wajib diisi.");
    Problem.check(format.equals("TEXT") || !fid.isBlank(), 400, "Berkas tugas wajib diunggah.");
    if (!fid.isBlank()) {
      var f =
          d.one(
              "SELECT * FROM files WHERE id=? AND owner_id=? AND course_id=?",
              fid,
              u.get("id"),
              def.get("course_id"));
      Problem.check(
          ((Number) f.get("size")).longValue() <= ((Number) def.get("max_size")).longValue()
              && Arrays.asList(def.get("extensions").toString().split(","))
                  .contains(f.get("extension")),
          400,
          "Ukuran atau jenis berkas tidak sesuai tugas.");
    }
    var old =
        d.list("SELECT * FROM submissions WHERE assignment_id=? AND user_id=?", aid, u.get("id"));
    String sid = old.isEmpty() ? id() : old.getFirst().get("id").toString();
    if (!old.isEmpty()) {
      Problem.check(
          !old.getFirst().get("status").equals("GRADED")
              || old.getFirst().get("status").equals("RETURNED"),
          409,
          "Tugas sudah dinilai dan tidak dapat diubah.");
      d.db.update(
          "INSERT INTO submission_versions VALUES(?,?,?,?)",
          id(),
          sid,
          d.stringify(old.getFirst()),
          now());
      d.db.update(
          "UPDATE submissions SET"
              + " content=?,file_id=?,submitted_at=?,status=?,late=?,score=NULL,feedback='',published=false"
              + " WHERE id=?",
          content,
          fid.isBlank() ? null : fid,
          now(),
          late ? "LATE" : "SUBMITTED",
          late,
          sid);
    } else
      d.db.update(
          "INSERT INTO"
              + " submissions(id,assignment_id,user_id,content,file_id,submitted_at,status,late)"
              + " VALUES(?,?,?,?,?,?,?,?)",
          sid,
          aid,
          u.get("id"),
          content,
          fid.isBlank() ? null : fid,
          now(),
          late ? "LATE" : "SUBMITTED",
          late);
    d.notify(
        c.course(def.get("course_id").toString()).get("instructor_id").toString(),
        "Tugas baru menunggu penilaian",
        "/manage/" + def.get("course_id"));
    return d.one("SELECT * FROM submissions WHERE id=?", sid);
  }

  @GetMapping("/courses/{cid}/review-queue")
  Object queue(HttpServletRequest req, @PathVariable String cid) {
    c.manage(a.require(req), cid);
    return Map.of(
        "submissions",
        d.list(
            "SELECT s.*,u.name,a.title,a.penalty FROM submissions s JOIN assignments a ON"
                + " a.id=s.assignment_id JOIN users u ON u.id=s.user_id WHERE a.course_id=? ORDER"
                + " BY s.submitted_at DESC LIMIT 100",
            cid),
        "attempts",
        d.list(
            "SELECT t.id,t.assessment_id,t.user_id,t.status,t.score,t.number,u.name,a.title FROM"
                + " attempts t JOIN assessments a ON a.id=t.assessment_id JOIN users u ON"
                + " u.id=t.user_id WHERE a.course_id=? AND t.status<>'IN_PROGRESS' ORDER BY"
                + " t.started_at DESC LIMIT 100",
            cid));
  }

  @PostMapping("/submissions/{sid}/grade")
  @Transactional
  Object grade(
      HttpServletRequest req, @PathVariable String sid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var s =
        d.one(
            "SELECT s.*,a.course_id,a.penalty FROM submissions s JOIN assignments a ON"
                + " a.id=s.assignment_id WHERE s.id=? FOR UPDATE OF s",
            sid);
    c.manage(u, s.get("course_id").toString());
    String reason = required(b, "reason", 2000);
    String status = choice(b, "status", "GRADED", "GRADED", "RETURNED");
    int score = num(b, "score", 0, 0, 100);
    double finalScore =
        Math.max(
            0, score - ((boolean) s.get("late") ? ((Number) s.get("penalty")).doubleValue() : 0));
    d.db.update(
        "UPDATE submissions SET score=?,feedback=?,status=?,graded_by=?,published=? WHERE id=?",
        status.equals("RETURNED") ? null : finalScore,
        text(b, "feedback", 10000),
        status,
        u.get("id"),
        status.equals("GRADED"),
        sid);
    d.audit(
        u.get("id").toString(),
        "SUBMISSION_GRADE",
        sid,
        Map.of(
            "previous",
            Objects.toString(s.get("score"), "ungraded"),
            "raw_score",
            score,
            "score",
            finalScore,
            "reason",
            reason));
    d.notify(
        s.get("user_id").toString(),
        status.equals("RETURNED") ? "Tugas dikembalikan untuk revisi" : "Tugas Anda telah dinilai",
        "/learn/" + s.get("course_id"));
    l.check(
        d.one(
                "SELECT id FROM enrollments WHERE user_id=? AND course_id=?",
                s.get("user_id"),
                s.get("course_id"))
            .get("id")
            .toString());
    return Map.of("message", "Penilaian disimpan.");
  }
}
