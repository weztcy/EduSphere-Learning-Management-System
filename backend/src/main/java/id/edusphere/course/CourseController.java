package id.edusphere.course;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CourseController {
  final Data d;
  final AuthService a;
  final CourseService c;

  public CourseController(Data d, AuthService a, CourseService c) {
    this.d = d;
    this.a = a;
    this.c = c;
  }

  @GetMapping("/categories")
  Object categories() {
    return d.list("SELECT * FROM categories WHERE archived=false ORDER BY name");
  }

  @GetMapping("/courses")
  Object catalog(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "") String category,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "9") int size,
      @RequestParam(defaultValue = "newest") String sort) {
    Problem.check(
        page > 0 && page < 100000 && size > 0 && size <= 50 && q.length() <= 200,
        400,
        "Parameter pencarian tidak valid.");
    String where =
        " WHERE c.status='PUBLISHED' AND (c.title ILIKE ? OR c.summary ILIKE ?) AND (?='' OR"
            + " c.category_id=?)";
    String term = "%" + q.replace("%", "\\%").replace("_", "\\_") + "%";
    var rows =
        d.list(
            "SELECT c.*,u.name AS instructor_name,cat.name AS category_name,(SELECT count(*) FROM"
                + " enrollments e WHERE e.course_id=c.id) AS students FROM courses c JOIN users u"
                + " ON c.instructor_id=u.id JOIN categories cat ON cat.id=c.category_id"
                + where
                + " ORDER BY "
                + (sort.equals("relevance") ? "CASE WHEN c.title ILIKE ? THEN 0 ELSE 1 END," : "")
                + " c.created_at DESC,c.id LIMIT ? OFFSET ?",
            sort.equals("relevance")
                ? new Object[] {term, term, category, category, q + "%", size, (page - 1) * size}
                : new Object[] {term, term, category, category, size, (page - 1) * size});
    return d.page(
        rows,
        d.db.queryForObject(
            "SELECT count(*) FROM courses c" + where, Long.class, term, term, category, category),
        page,
        size);
  }

  @GetMapping("/courses/{cid}")
  Object detail(@PathVariable String cid, HttpServletRequest req) {
    var course = c.course(cid);
    var u = a.optional(req);
    Problem.check(
        course.get("status").equals("PUBLISHED") || c.manages(u, course),
        404,
        "Kursus tidak ditemukan.");
    course.put("modules", c.modules(cid, c.manages(u, course), null));
    course.put("can_publish", c.manages(u, course) && (u.get("role").equals("ADMIN") || d.one("SELECT value FROM settings WHERE key='require_review'").get("value").equals("false")));
    course.put(
        "prerequisites",
        d.list(
            "SELECT c.id,c.title FROM courses c JOIN prerequisites p ON p.required_course_id=c.id"
                + " WHERE p.course_id=?",
            cid));
    course.put(
        "students",
        d.db.queryForObject("SELECT count(*) FROM enrollments WHERE course_id=?", Long.class, cid));
    return course;
  }

  @GetMapping("/instructor/courses")
  Object own(HttpServletRequest req, @RequestParam(defaultValue = "1") int page) {
    var u = a.role(req, "ADMIN", "INSTRUCTOR");
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    String where = u.get("role").equals("ADMIN") ? "" : " WHERE c.instructor_id=?";
    Object[] p = where.isEmpty() ? new Object[] {} : new Object[] {u.get("id")};
    var args = new ArrayList<>(Arrays.asList(p));
    args.add(20);
    args.add((page - 1) * 20);
    return d.page(
        d.list(
            "SELECT c.*,cat.name AS category_name,u.name AS instructor_name,(SELECT count(*) FROM"
                + " enrollments e WHERE e.course_id=c.id) AS students FROM courses c JOIN"
                + " categories cat ON cat.id=c.category_id JOIN users u ON u.id=c.instructor_id"
                + where
                + " ORDER BY c.updated_at DESC,c.id LIMIT ? OFFSET ?",
            args.toArray()),
        d.db.queryForObject("SELECT count(*) FROM courses c" + where, Long.class, p),
        page,
        20);
  }

  @PostMapping("/instructor/courses")
  @Transactional
  Object create(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    return c.course(c.save(b, a.role(req, "INSTRUCTOR", "ADMIN"), null));
  }

  @PutMapping("/instructor/courses/{cid}")
  @Transactional
  Object update(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    return c.course(c.save(b, a.role(req, "INSTRUCTOR", "ADMIN"), cid));
  }

  @PostMapping("/instructor/courses/{cid}/status")
  @Transactional
  Object status(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var course = c.manage(u, cid);
    String status =
        choice(
            b,
            "status",
            "PENDING_REVIEW",
            "DRAFT",
            "PENDING_REVIEW",
            "PUBLISHED",
            "REJECTED",
            "ARCHIVED");
    String note = text(b, "reason", 2000);
    boolean admin = u.get("role").equals("ADMIN");
    boolean review =
        d.one("SELECT value FROM settings WHERE key='require_review'").get("value").equals("true");
    Problem.check(
        admin || (!status.equals("REJECTED") && (!status.equals("PUBLISHED") || !review)),
        403,
        "Kursus harus ditinjau administrator.");
    if (status.equals("REJECTED"))
      Problem.check(!note.isBlank(), 400, "Alasan penolakan wajib diisi.");
    if (status.equals("PUBLISHED") || status.equals("PENDING_REVIEW")) c.validPublish(cid);
    d.db.update(
        "UPDATE courses SET status=?,review_note=?,updated_at=? WHERE id=?",
        status,
        note,
        now(),
        cid);
    d.audit(
        u.get("id").toString(),
        "COURSE_STATUS",
        cid,
        Map.of("from", course.get("status"), "to", status, "reason", note));
    d.notify(course.get("instructor_id").toString(), "Status kursus: " + status, "/manage/" + cid);
    return c.course(cid);
  }

  @PutMapping("/instructor/courses/{cid}/prerequisites")
  @Transactional
  Object prerequisites(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    c.manage(u, cid);
    List<?> ids = (List<?>) b.getOrDefault("ids", List.of());
    Problem.check(ids.size() <= 20, 400, "Maksimal 20 prasyarat.");
    d.db.update("DELETE FROM prerequisites WHERE course_id=?", cid);
    for (Object rid : ids) {
      Problem.check(!cid.equals(rid), 400, "Prasyarat tidak boleh kursus sendiri.");
      d.one("SELECT id FROM courses WHERE id=? AND status='PUBLISHED'", rid);
      Problem.check(
          !d.exists(
              "WITH RECURSIVE paths(id) AS (SELECT required_course_id FROM prerequisites WHERE"
                  + " course_id=? UNION SELECT p.required_course_id FROM prerequisites p JOIN paths"
                  + " ON p.course_id=paths.id) SELECT id FROM paths WHERE id=?",
              rid,
              cid),
          400,
          "Prasyarat membentuk siklus.");
      d.db.update("INSERT INTO prerequisites VALUES(?,?)", cid, rid);
    }
    return Map.of("message", "Prasyarat disimpan.");
  }

  @PostMapping("/courses/{cid}/modules")
  @Transactional
  Object module(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    c.manage(u, cid);
    String mid = id();
    d.db.update(
        "INSERT INTO modules(id,course_id,title,position) VALUES(?,?,?,?)",
        mid,
        cid,
        required(b, "title", 200),
        num(b, "position", 0, 0, 10000));
    return d.one("SELECT * FROM modules WHERE id=?", mid);
  }

  @PutMapping("/modules/{mid}")
  Object editModule(
      HttpServletRequest req, @PathVariable String mid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var m = d.one("SELECT * FROM modules WHERE id=?", mid);
    c.manage(u, m.get("course_id").toString());
    d.db.update(
        "UPDATE modules SET title=?,position=?,archived=? WHERE id=?",
        required(b, "title", 200),
        num(b, "position", 0, 0, 10000),
        bool(b, "archived", false),
        mid);
    d.audit(u.get("id").toString(), "MODULE_UPDATED", mid, b);
    return Map.of("message", "Modul disimpan.");
  }

  @PostMapping("/modules/{mid}/lessons")
  Object lesson(
      HttpServletRequest req, @PathVariable String mid, @RequestBody Map<String, Object> b) {
    var m = d.one("SELECT * FROM modules WHERE id=?", mid);
    c.manage(a.require(req), m.get("course_id").toString());
    return saveLesson(b, mid, null, m.get("course_id").toString());
  }

  @PutMapping("/lessons/{lid}")
  Object editLesson(
      HttpServletRequest req, @PathVariable String lid, @RequestBody Map<String, Object> b) {
    var l =
        d.one(
            "SELECT l.*,m.course_id FROM lessons l JOIN modules m ON m.id=l.module_id WHERE l.id=?",
            lid);
    var u = a.require(req);
    c.manage(u, l.get("course_id").toString());
    var result = saveLesson(b, l.get("module_id").toString(), lid, l.get("course_id").toString());
    d.audit(u.get("id").toString(), "LESSON_UPDATED", lid, b);
    return result;
  }

  Object saveLesson(Map<String, Object> b, String mid, String lid, String cid) {
    String url = text(b, "url", 2000);
    c.url(url);
    String fid = text(b, "file_id", 36);
    if (!fid.isBlank()) d.one("SELECT id FROM files WHERE id=? AND course_id=?", fid, cid);
    String kind = choice(b, "kind", "TEXT", "TEXT", "VIDEO", "DOCUMENT", "PRESENTATION", "LINK");
    String content = text(b, "content", 100000);
    Problem.check(
        kind.equals("TEXT") ? !content.isBlank() : !url.isBlank() || !fid.isBlank(),
        400,
        "Isi materi, URL, atau berkas diperlukan.");
    boolean create = lid == null;
    if (create) lid = id();
    Object[] p = {
      mid,
      required(b, "title", 200),
      content,
      kind,
      url,
      fid.isBlank() ? null : fid,
      num(b, "duration", 10, 1, 10000),
      bool(b, "required", true),
      bool(b, "downloadable", true),
      num(b, "position", 0, 0, 10000),
      bool(b, "archived", false),
      lid
    };
    if (create)
      d.db.update(
          "INSERT INTO"
              + " lessons(module_id,title,content,kind,url,file_id,duration,required,downloadable,position,archived,id)"
              + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
          p);
    else
      d.db.update(
          "UPDATE lessons SET"
              + " module_id=?,title=?,content=?,kind=?,url=?,file_id=?,duration=?,required=?,downloadable=?,position=?,archived=?"
              + " WHERE id=?",
          p);
    return d.one("SELECT * FROM lessons WHERE id=?", lid);
  }
}
