package id.edusphere.learning;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import id.edusphere.evaluation.EvaluationService;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class LearningController {
  final Data d;
  final AuthService a;
  final CourseService c;
  final LearningService l;
  final EvaluationService v;

  public LearningController(
      Data d, AuthService a, CourseService c, LearningService l, EvaluationService v) {
    this.d = d;
    this.a = a;
    this.c = c;
    this.l = l;
    this.v = v;
  }

  @PostMapping("/enrollments")
  Object enroll(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    return l.enroll(a.role(req, "STUDENT"), Data.required(b, "course_id", 36));
  }

  @GetMapping("/enrollments")
  Object mine(HttpServletRequest req) {
    var u = a.require(req);
    var rows =
        d.list(
            "SELECT e.*,c.title,c.summary,c.level,c.duration,c.thumbnail_id,u.name AS"
                + " instructor_name,cat.name AS category_name FROM enrollments e JOIN courses c ON"
                + " c.id=e.course_id JOIN users u ON u.id=c.instructor_id JOIN categories cat ON"
                + " cat.id=c.category_id WHERE e.user_id=? ORDER BY e.created_at DESC",
            u.get("id"));
    for (var e : rows) e.putAll(l.studentSummary(e.get("id").toString()));
    return rows;
  }

  @GetMapping("/learning/{cid}")
  Object room(HttpServletRequest req, @PathVariable String cid) {
    var u = a.require(req);
    var course = c.access(u, cid);
    boolean manager = c.manages(u, course);
    Map<String, Object> e = manager ? null : c.enrollment(u, cid);
    String eid = e == null ? null : e.get("id").toString();
    course.put("modules", c.modules(cid, true, eid));
    course.put("enrollment", e);
    if (e != null) course.put("min_score", e.get("passing_score"));
    course.put("summary", eid == null ? Map.of() : l.studentSummary(eid));
    if (eid != null && (boolean) e.get("sequential")) {
      boolean locked = false;
      for (var mod : (List<Map<String, Object>>) course.get("modules"))
        for (var lesson : (List<Map<String, Object>>) mod.get("lessons")) {
          lesson.put("locked", locked);
          if (locked) {
            lesson.remove("content");
            lesson.remove("url");
            lesson.remove("file_id");
          }
          if ((boolean) lesson.get("required")
              && !d.exists(
                  "SELECT lesson_id FROM lesson_progress WHERE enrollment_id=? AND lesson_id=?",
                  eid,
                  lesson.get("id"))) locked = true;
        }
    }
    course.put(
        "completed_lessons",
        eid == null
            ? List.of()
            : d.list("SELECT lesson_id FROM lesson_progress WHERE enrollment_id=?", eid));
    course.put("assessments", v.definitions(cid, eid, manager));
    course.put(
        "assignments",
        eid == null
            ? d.list("SELECT * FROM assignments WHERE course_id=? AND archived=false", cid)
            : d.list(
                "SELECT a.* FROM assignments a JOIN enrollment_items ei ON ei.item_id=a.id AND"
                    + " ei.kind='ASSIGNMENT' WHERE ei.enrollment_id=?",
                eid));
    course.put(
        "submissions",
        manager
            ? List.of()
            : d.list(
                "SELECT id,assignment_id,content,file_id,submitted_at,status,late,CASE WHEN"
                    + " published THEN score ELSE NULL END AS score,CASE WHEN published OR"
                    + " status='RETURNED' THEN feedback ELSE '' END AS feedback FROM submissions"
                    + " WHERE user_id=? AND assignment_id IN (SELECT id FROM assignments WHERE course_id=?)",
                u.get("id"),
                cid));
    course.put("attempts", manager ? List.of() : v.myAttempts(u, cid));
    return course;
  }

  @PostMapping("/learning/{cid}/lessons/{lid}/complete")
  Object complete(HttpServletRequest req, @PathVariable String cid, @PathVariable String lid) {
    var u = a.role(req, "STUDENT");
    l.complete(u, cid, lid);
    return l.studentSummary(c.enrollment(u, cid).get("id").toString());
  }

  @GetMapping("/courses/{cid}/grades")
  Object grades(
      HttpServletRequest req,
      @PathVariable String cid,
      @RequestParam(required = false) String user_id) {
    var u = a.require(req);
    var course = c.course(cid);
    boolean manager = c.manages(u, course);
    Problem.check(
        user_id == null || u.get("id").equals(user_id) || manager,
        403,
        "Anda hanya dapat melihat nilai sendiri.");
    if (manager && user_id == null) {
      var es =
          d.list(
              "SELECT e.*,u.name,u.email FROM enrollments e JOIN users u ON u.id=e.user_id WHERE"
                  + " e.course_id=? ORDER BY u.name LIMIT 100",
              cid);
      for (var e : es) e.put("summary", l.check(e.get("id").toString()));
      return es;
    }
    String eid =
        c.enrollment(user_id == null ? u : Map.of("id", user_id), cid).get("id").toString();
    return manager ? l.check(eid) : l.studentSummary(eid);
  }

  @GetMapping("/courses/{cid}/participants")
  Object participants(
      HttpServletRequest req,
      @PathVariable String cid,
      @RequestParam(defaultValue = "1") int page) {
    c.manage(a.require(req), cid);
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    var es =
        d.list(
            "SELECT e.*,u.name,u.email FROM enrollments e JOIN users u ON u.id=e.user_id WHERE"
                + " e.course_id=? ORDER BY u.name,e.id LIMIT 20 OFFSET ?",
            cid,
            (page - 1) * 20);
    for (var e : es) e.put("summary", l.check(e.get("id").toString()));
    return d.page(
        es,
        d.db.queryForObject("SELECT count(*) FROM enrollments WHERE course_id=?", Long.class, cid),
        page,
        20);
  }
}
