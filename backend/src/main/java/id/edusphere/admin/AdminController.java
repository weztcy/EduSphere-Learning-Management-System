package id.edusphere.admin;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.learning.LearningService;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AdminController {
  final Data d;
  final AuthService a;
  final LearningService l;

  public AdminController(Data d, AuthService a, LearningService l) {
    this.d = d;
    this.a = a;
    this.l = l;
  }

  @GetMapping("/dashboard")
  Object dashboard(HttpServletRequest req) {
    var u = a.require(req);
    String uid = u.get("id").toString(), role = u.get("role").toString();
    var stats = new LinkedHashMap<String, Object>();
    if (role.equals("ADMIN")) {
      stats.put("Pengguna", d.db.queryForObject("SELECT count(*) FROM users", Long.class));
      stats.put(
          "Kursus terbit",
          d.db.queryForObject("SELECT count(*) FROM courses WHERE status='PUBLISHED'", Long.class));
      stats.put(
          "Enrollment aktif",
          d.db.queryForObject(
              "SELECT count(*) FROM enrollments WHERE status='ACTIVE'", Long.class));
      stats.put(
          "Perlu review",
          d.db.queryForObject(
              "SELECT count(*) FROM courses WHERE status='PENDING_REVIEW'", Long.class));
    } else if (role.equals("INSTRUCTOR")) {
      stats.put(
          "Kursus saya",
          d.db.queryForObject(
              "SELECT count(*) FROM courses WHERE instructor_id=?", Long.class, uid));
      stats.put(
          "Peserta",
          d.db.queryForObject(
              "SELECT count(*) FROM enrollments e JOIN courses c ON c.id=e.course_id WHERE"
                  + " c.instructor_id=?",
              Long.class,
              uid));
      stats.put(
          "Menunggu penilaian",
          d.db.queryForObject(
              "SELECT count(*) FROM submissions s JOIN assignments a ON a.id=s.assignment_id JOIN"
                  + " courses c ON c.id=a.course_id WHERE c.instructor_id=? AND s.status IN"
                  + " ('SUBMITTED','LATE')",
              Long.class,
              uid));
      stats.put(
          "Lulusan",
          d.db.queryForObject(
              "SELECT count(*) FROM enrollments e JOIN courses c ON c.id=e.course_id WHERE"
                  + " c.instructor_id=? AND e.status='COMPLETED'",
              Long.class,
              uid));
    } else {
      stats.put(
          "Kursus aktif",
          d.db.queryForObject(
              "SELECT count(*) FROM enrollments WHERE user_id=? AND status='ACTIVE'",
              Long.class,
              uid));
      stats.put(
          "Kursus selesai",
          d.db.queryForObject(
              "SELECT count(*) FROM enrollments WHERE user_id=? AND status='COMPLETED'",
              Long.class,
              uid));
      stats.put(
          "Evaluasi dikerjakan",
          d.db.queryForObject(
              "SELECT count(*) FROM attempts WHERE user_id=? AND status<>'IN_PROGRESS'",
              Long.class,
              uid));
      stats.put(
          "Sertifikat",
          d.db.queryForObject(
              "SELECT count(*) FROM certificates c JOIN enrollments e ON e.id=c.enrollment_id WHERE"
                  + " e.user_id=? AND c.status='VALID'",
              Long.class,
              uid));
    }
    var notices =
        d.list("SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 5", uid);
    var deadlines =
        role.equals("STUDENT")
            ? d.list(
                "SELECT a.id,a.course_id,a.title,a.due_at,c.title AS course_title FROM assignments"
                    + " a JOIN enrollment_items ei ON ei.item_id=a.id AND ei.kind='ASSIGNMENT' JOIN"
                    + " enrollments e ON e.id=ei.enrollment_id JOIN courses c ON c.id=a.course_id"
                    + " WHERE e.user_id=? AND e.status='ACTIVE' AND a.due_at>? AND NOT"
                    + " EXISTS(SELECT 1 FROM submissions s WHERE s.assignment_id=a.id AND"
                    + " s.user_id=e.user_id) ORDER BY a.due_at LIMIT 5",
                uid,
                now())
            : List.of();
    return Map.of(
        "stats",
        stats,
        "notifications",
        notices,
        "deadlines",
        deadlines,
        "unread",
        d.db.queryForObject(
            "SELECT count(*) FROM notifications WHERE user_id=? AND is_read=false",
            Long.class,
            uid));
  }

  @GetMapping("/admin/users")
  Object users(
      HttpServletRequest req,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "1") int page) {
    a.role(req, "ADMIN");
    Problem.check(page > 0 && q.length() < 200, 400, "Filter tidak valid.");
    String term = "%" + q + "%";
    return d.page(
        d.list(
            "SELECT id,name,email,role,status,verified,created_at,last_active FROM users WHERE name"
                + " ILIKE ? OR email ILIKE ? ORDER BY created_at DESC,id LIMIT 20 OFFSET ?",
            term,
            term,
            (page - 1) * 20),
        d.db.queryForObject(
            "SELECT count(*) FROM users WHERE name ILIKE ? OR email ILIKE ?",
            Long.class,
            term,
            term),
        page,
        20);
  }

  @PostMapping("/admin/users")
  @Transactional
  Object create(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    var admin = a.role(req, "ADMIN");
    String uid = a.createUser(b, choice(b, "role", "STUDENT", "ADMIN", "INSTRUCTOR", "STUDENT"));
    d.audit(admin.get("id").toString(), "USER_CREATED", uid, Map.of("email", b.get("email")));
    return a.safe(d.one("SELECT * FROM users WHERE id=?", uid));
  }

  @PatchMapping("/admin/users/{uid}")
  @Transactional
  Object edit(
      HttpServletRequest req, @PathVariable String uid, @RequestBody Map<String, Object> b) {
    var admin = a.role(req, "ADMIN");
    d.list("SELECT id FROM users WHERE role='ADMIN' ORDER BY id FOR UPDATE");
    var old = d.one("SELECT * FROM users WHERE id=? FOR UPDATE", uid);
    String role = choice(b, "role", old.get("role").toString(), "ADMIN", "INSTRUCTOR", "STUDENT");
    String status =
        choice(b, "status", old.get("status").toString(), "ACTIVE", "INACTIVE", "BLOCKED");
    Problem.check(
        !uid.equals(admin.get("id")) || (role.equals("ADMIN") && status.equals("ACTIVE")),
        409,
        "Anda tidak dapat menonaktifkan atau menurunkan peran akun sendiri.");
    d.db.update("UPDATE users SET role=?,status=? WHERE id=?", role, status, uid);
    d.db.update("DELETE FROM sessions WHERE user_id=?", uid);
    d.audit(
        admin.get("id").toString(),
        "USER_ACCESS_CHANGED",
        uid,
        Map.of(
            "from_role",
            old.get("role"),
            "from_status",
            old.get("status"),
            "role",
            role,
            "status",
            status));
    return a.safe(d.one("SELECT * FROM users WHERE id=?", uid));
  }

  @GetMapping("/admin/categories")
  Object categories(HttpServletRequest req) {
    a.role(req, "ADMIN");
    return d.list(
        "SELECT cat.*,(SELECT count(*) FROM courses c WHERE c.category_id=cat.id) AS courses FROM"
            + " categories cat ORDER BY name");
  }

  @PostMapping("/admin/categories")
  Object category(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "ADMIN");
    String cid = id();
    d.db.update("INSERT INTO categories(id,name) VALUES(?,?)", cid, required(b, "name", 100));
    d.audit(u.get("id").toString(), "CATEGORY_CREATED", cid, b);
    return d.one("SELECT * FROM categories WHERE id=?", cid);
  }

  @PatchMapping("/admin/categories/{cid}")
  Object categoryEdit(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "ADMIN");
    d.db.update(
        "UPDATE categories SET name=?,archived=? WHERE id=?",
        required(b, "name", 100),
        bool(b, "archived", false),
        cid);
    d.audit(u.get("id").toString(), "CATEGORY_UPDATED", cid, b);
    return Map.of("message", "Kategori diperbarui.");
  }

  @DeleteMapping("/admin/categories/{cid}")
  Object categoryDelete(HttpServletRequest req, @PathVariable String cid) {
    var u = a.role(req, "ADMIN");
    Problem.check(
        !d.exists("SELECT id FROM courses WHERE category_id=?", cid),
        409,
        "Kategori masih digunakan kursus. Gunakan arsip.");
    d.db.update("DELETE FROM categories WHERE id=?", cid);
    d.audit(u.get("id").toString(), "CATEGORY_DELETED", cid, Map.of());
    return Map.of("message", "Kategori dihapus.");
  }

  @GetMapping("/admin/audit")
  Object audit(
      HttpServletRequest req,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "") String from,
      @RequestParam(defaultValue = "") String to,
      @RequestParam(defaultValue = "1") int page) {
    a.role(req, "ADMIN");
    Problem.check(page > 0 && q.length() <= 200, 400, "Filter tidak valid.");
    String where =
        " WHERE (a.action ILIKE ? OR COALESCE(u.name,'Sistem') ILIKE ?) AND (?='' OR"
            + " a.created_at>=?) AND (?='' OR a.created_at<=?)";
    Object[] p = {"%" + q + "%", "%" + q + "%", from, from, to, to};
    var args = new ArrayList<>(Arrays.asList(p));
    args.add((page - 1) * 30);
    return d.page(
        d.list(
            "SELECT a.*,u.name AS actor FROM audit_log a LEFT JOIN users u ON u.id=a.actor_id"
                + where
                + " ORDER BY a.created_at DESC,a.id LIMIT 30 OFFSET ?",
            args.toArray()),
        d.db.queryForObject(
            "SELECT count(*) FROM audit_log a LEFT JOIN users u ON u.id=a.actor_id" + where,
            Long.class,
            p),
        page,
        30);
  }

  @GetMapping("/admin/certificates")
  Object certs(HttpServletRequest req, @RequestParam(required = false) Integer page) {
    a.role(req, "ADMIN");
    if (page == null) {
      return d.list("SELECT * FROM certificates ORDER BY issued_at DESC,id LIMIT 100");
    }
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    int size = 20;
    return d.page(
        d.list(
            "SELECT * FROM certificates ORDER BY issued_at DESC,id LIMIT ? OFFSET ?",
            size,
            (page - 1L) * size),
        d.db.queryForObject("SELECT count(*) FROM certificates", Long.class),
        page,
        size);
  }

  @PostMapping("/admin/certificates/{cid}/revoke")
  @Transactional
  Object revoke(
      HttpServletRequest req, @PathVariable String cid, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "ADMIN");
    String reason = required(b, "reason", 2000);
    d.one("SELECT id FROM certificates WHERE id=?", cid);
    d.db.update("UPDATE certificates SET status='REVOKED',reason=? WHERE id=?", reason, cid);
    d.audit(u.get("id").toString(), "CERTIFICATE_REVOKED", cid, Map.of("reason", reason));
    return Map.of("message", "Sertifikat dibatalkan.");
  }

  @PatchMapping("/admin/enrollments/{eid}")
  Object enrollment(
      HttpServletRequest req, @PathVariable String eid, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "ADMIN");
    String status = choice(b, "status", "SUSPENDED", "ACTIVE", "SUSPENDED", "CANCELLED");
    var e = d.one("SELECT * FROM enrollments WHERE id=?", eid);
    Problem.check(
        !e.get("status").equals("COMPLETED"),
        409,
        "Riwayat enrollment selesai tidak dapat diubah melalui tindakan ini.");
    d.db.update("UPDATE enrollments SET status=? WHERE id=?", status, eid);
    d.audit(
        u.get("id").toString(),
        "ENROLLMENT_STATUS",
        eid,
        Map.of("status", status, "reason", required(b, "reason", 2000)));
    return Map.of("message", "Enrollment diperbarui.");
  }

  @GetMapping("/admin/settings")
  Object settings(HttpServletRequest req) {
    a.role(req, "ADMIN");
    return Map.of(
        "require_review",
        Boolean.parseBoolean(
            d.one("SELECT value FROM settings WHERE key='require_review'").get("value").toString()),
        "payments_enabled",
        false);
  }

  @PutMapping("/admin/settings")
  Object settings(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    var u = a.role(req, "ADMIN");
    d.db.update(
        "UPDATE settings SET value=? WHERE key='require_review'",
        Boolean.toString(bool(b, "require_review", true)));
    d.audit(u.get("id").toString(), "SETTINGS_CHANGED", null, b);
    return Map.of("message", "Pengaturan disimpan.");
  }

  @GetMapping("/admin/moderation")
  Object moderation(HttpServletRequest req) {
    a.role(req, "ADMIN");
    return d.list(
        "SELECT r.*,t.title,t.content,t.course_id,u.name FROM content_reports r JOIN threads t ON"
            + " t.id=r.thread_id JOIN users u ON u.id=r.user_id ORDER BY r.created_at DESC LIMIT"
            + " 100");
  }

  @GetMapping("/admin/reports")
  Object reports(
      HttpServletRequest req,
      @RequestParam(defaultValue = "") String from,
      @RequestParam(defaultValue = "") String to,
      @RequestParam(defaultValue = "") String course,
      @RequestParam(defaultValue = "") String category,
      @RequestParam(defaultValue = "") String status,
      @RequestParam(defaultValue = "") String user,
      @RequestParam(defaultValue = "false") boolean csv,
      @RequestParam(defaultValue = "1") int page) {
    a.role(req, "ADMIN");
    Problem.check(page > 0, 400, "Halaman tidak valid.");
    String where =
        " WHERE (?='' OR e.created_at>=?) AND (?='' OR e.created_at<=?) AND (?='' OR c.id=?) AND"
            + " (?='' OR c.category_id=?) AND (?='' OR e.status=?) AND (?='' OR u.name ILIKE ? OR"
            + " u.email ILIKE ?)";
    Object[] p = {
      from,
      from,
      to,
      to,
      course,
      course,
      category,
      category,
      status,
      status,
      user,
      "%" + user + "%",
      "%" + user + "%"
    };
    var args = new ArrayList<>(Arrays.asList(p));
    args.add(csv ? 5000 : 20);
    args.add(csv ? 0 : (page - 1) * 20);
    var rows =
        d.list(
            "SELECT e.id,e.created_at,u.name,u.email,c.title,cat.name AS category,e.status FROM"
                + " enrollments e JOIN users u ON u.id=e.user_id JOIN courses c ON c.id=e.course_id"
                + " JOIN categories cat ON cat.id=c.category_id"
                + where
                + " ORDER BY e.created_at DESC,e.id LIMIT ? OFFSET ?",
            args.toArray());
    if (csv) {
      StringBuilder out = new StringBuilder("\uFEFFNama,Email,Kursus,Kategori,Status,Tanggal\r\n");
      for (var r : rows) {
        out.append(
                String.join(
                    ",",
                    List.of("name", "email", "title", "category", "status", "created_at").stream()
                        .map(k -> csvCell(Objects.toString(r.get(k), "")))
                        .toList()))
            .append("\r\n");
      }
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=edusphere-laporan.csv")
          .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
          .body(out.toString());
    }
    return d.page(
        rows,
        d.db.queryForObject(
            "SELECT count(*) FROM enrollments e JOIN users u ON u.id=e.user_id JOIN courses c ON"
                + " c.id=e.course_id"
                + where,
            Long.class,
            p),
        page,
        20);
  }

  String csvCell(String s) {
    if (s.matches("^[=+@\\-\\t\\r].*")) s = "'" + s;
    return "\"" + s.replace("\"", "\"\"") + "\"";
  }

  @GetMapping("/payments")
  Object payments(HttpServletRequest req) {
    a.require(req);
    return Map.of(
        "enabled",
        false,
        "items",
        List.of(),
        "message",
        "Pembayaran dinonaktifkan sampai penyedia gateway ditentukan.");
  }
}
