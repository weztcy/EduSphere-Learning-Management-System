package id.edusphere.community;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DiscussionController {
  final Data d;
  final AuthService a;
  final CourseService c;

  public DiscussionController(Data d, AuthService a, CourseService c) {
    this.d = d;
    this.a = a;
    this.c = c;
  }

  @GetMapping("/courses/{cid}/discussions")
  Object threads(
      HttpServletRequest req,
      @PathVariable String cid,
      @RequestParam(defaultValue = "1") int page) {
    var u = a.require(req);
    var course = c.access(u, cid);
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    boolean manager = c.manages(u, course);
    String where = " WHERE t.course_id=?" + (manager ? "" : " AND t.hidden=false");
    var ts =
        d.list(
            "SELECT t.*,u.name AS author FROM threads t JOIN users u ON u.id=t.user_id"
                + where
                + " ORDER BY t.pinned DESC,t.created_at DESC LIMIT 20 OFFSET ?",
            cid,
            (page - 1) * 20);
    for (var t : ts)
      t.put(
          "posts",
          d.list(
              "SELECT p.*,u.name AS author FROM posts p JOIN users u ON u.id=p.user_id WHERE"
                  + " thread_id=?"
                  + (manager ? "" : " AND p.hidden=false")
                  + " ORDER BY created_at LIMIT 100",
              t.get("id")));
    return d.page(
        ts,
        d.db.queryForObject("SELECT count(*) FROM threads t" + where, Long.class, cid),
        page,
        20);
  }

  @PostMapping("/courses/{cid}/discussions")
  Object create(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    c.access(u, cid);
    String tid = id();
    d.db.update(
        "INSERT INTO threads(id,course_id,user_id,title,content,created_at) VALUES(?,?,?,?,?,?)",
        tid,
        cid,
        u.get("id"),
        required(b, "title", 200),
        required(b, "content", 20000),
        now());
    return Map.of("id", tid);
  }

  @PostMapping("/discussions/{tid}/posts")
  @Transactional
  Object reply(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var t = d.one("SELECT * FROM threads WHERE id=? FOR UPDATE", tid);
    c.access(u, t.get("course_id").toString());
    Problem.check(
        !(boolean) t.get("locked") && !(boolean) t.get("hidden"),
        409,
        "Diskusi ini dikunci atau disembunyikan.");
    String pid = id();
    d.db.update(
        "INSERT INTO posts(id,thread_id,user_id,content,created_at) VALUES(?,?,?,?,?)",
        pid,
        tid,
        u.get("id"),
        required(b, "content", 20000),
        now());
    if (!u.get("id").equals(t.get("user_id")))
      d.notify(
          t.get("user_id").toString(),
          u.get("name") + " membalas diskusi Anda",
          "/learn/" + t.get("course_id"));
    return Map.of("id", pid);
  }

  @PatchMapping("/discussions/{tid}")
  Object edit(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var t = d.one("SELECT * FROM threads WHERE id=?", tid);
    var course = c.access(u, t.get("course_id").toString());
    boolean manager = c.manages(u, course);
    Problem.check(
        manager || u.get("id").equals(t.get("user_id")),
        403,
        "Anda hanya dapat mengedit kiriman sendiri.");
    if (b.containsKey("hidden") || b.containsKey("pinned") || b.containsKey("locked")) {
      Problem.check(manager, 403, "Hanya moderator yang dapat mengubah status diskusi.");
      String reason = required(b, "reason", 2000);
      d.db.update(
          "UPDATE threads SET hidden=?,pinned=?,locked=? WHERE id=?",
          bool(b, "hidden", (boolean) t.get("hidden")),
          bool(b, "pinned", (boolean) t.get("pinned")),
          bool(b, "locked", (boolean) t.get("locked")),
          tid);
      d.audit(
          u.get("id").toString(),
          "DISCUSSION_MODERATED",
          tid,
          Map.of("reason", reason, "changes", b));
      d.db.update("UPDATE content_reports SET status='RESOLVED' WHERE thread_id=?", tid);
    } else
      d.db.update(
          "UPDATE threads SET title=?,content=? WHERE id=?",
          required(b, "title", 200),
          required(b, "content", 20000),
          tid);
    return Map.of("message", "Diskusi diperbarui.");
  }

  @PatchMapping("/posts/{pid}")
  Object post(
      HttpServletRequest req, @PathVariable String pid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var p =
        d.one(
            "SELECT p.*,t.course_id FROM posts p JOIN threads t ON t.id=p.thread_id WHERE p.id=?",
            pid);
    var course = c.access(u, p.get("course_id").toString());
    boolean manager = c.manages(u, course);
    Problem.check(
        manager || u.get("id").equals(p.get("user_id")),
        403,
        "Anda hanya dapat mengedit kiriman sendiri.");
    if (b.containsKey("hidden")) {
      Problem.check(manager, 403, "Hanya moderator yang dapat menyembunyikan balasan.");
      String reason = required(b, "reason", 2000);
      d.db.update("UPDATE posts SET hidden=? WHERE id=?", bool(b, "hidden", false), pid);
      d.audit(u.get("id").toString(), "POST_MODERATED", pid, Map.of("reason", reason));
    } else d.db.update("UPDATE posts SET content=? WHERE id=?", required(b, "content", 20000), pid);
    return Map.of("message", "Balasan diperbarui.");
  }

  @PostMapping("/discussions/{tid}/report")
  Object report(
      HttpServletRequest req, @PathVariable String tid, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    var t = d.one("SELECT course_id FROM threads WHERE id=?", tid);
    c.access(u, t.get("course_id").toString());
    d.db.update(
        "INSERT INTO content_reports(id,user_id,thread_id,reason,created_at) VALUES(?,?,?,?,?)",
        id(),
        u.get("id"),
        tid,
        required(b, "reason", 2000),
        now());
    return Map.of("message", "Laporan dikirim untuk ditinjau.");
  }

  @GetMapping("/notifications")
  Object notifications(HttpServletRequest req, @RequestParam(defaultValue = "1") int page) {
    var u = a.require(req);
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    return d.page(
        d.list(
            "SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC,id LIMIT 20 OFFSET"
                + " ?",
            u.get("id"),
            (page - 1) * 20),
        d.db.queryForObject(
            "SELECT count(*) FROM notifications WHERE user_id=?", Long.class, u.get("id")),
        page,
        20);
  }

  @PostMapping("/notifications/{nid}/read")
  Object read(HttpServletRequest req, @PathVariable String nid) {
    var u = a.require(req);
    d.db.update("UPDATE notifications SET is_read=true WHERE id=? AND user_id=?", nid, u.get("id"));
    return Map.of("message", "Notifikasi dibaca.");
  }
}
