package id.edusphere.course;

import static id.edusphere.common.Data.*;

import id.edusphere.common.*;
import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class CourseService {
  public final Data d;

  public CourseService(Data d) {
    this.d = d;
  }

  public Map<String, Object> course(String id) {
    return d.one(
        "SELECT c.*,u.name AS instructor_name,cat.name AS category_name FROM courses c JOIN users u"
            + " ON c.instructor_id=u.id JOIN categories cat ON c.category_id=cat.id WHERE c.id=?",
        id);
  }

  public boolean manages(Map<String, Object> u, Map<String, Object> c) {
    return u != null
        && (u.get("role").equals("ADMIN")
            || (u.get("role").equals("INSTRUCTOR") && u.get("id").equals(c.get("instructor_id"))));
  }

  public Map<String, Object> manage(Map<String, Object> u, String id) {
    var c = course(id);
    Problem.check(manages(u, c), 403, "Anda hanya dapat mengelola kursus milik sendiri.");
    return c;
  }

  public Map<String, Object> access(Map<String, Object> u, String cid) {
    var c = course(cid);
    if (manages(u, c)) return c;
    enrollment(u, cid);
    return c;
  }

  public void lessonAccess(Map<String, Object> u, String cid, String lid) {
    var course = course(cid);
    if (manages(u, course)) return;
    var e = enrollment(u, cid);
    d.one(
        "SELECT item_id FROM enrollment_items WHERE enrollment_id=? AND kind='LESSON' AND"
            + " item_id=?",
        e.get("id"),
        lid);
    if (!(boolean) e.get("sequential")) return;
    for (var m : modules(cid, true, e.get("id").toString()))
      for (var lesson : (List<Map<String, Object>>) m.get("lessons")) {
        if (lesson.get("id").equals(lid)) return;
        if ((boolean) lesson.get("required"))
          Problem.check(
              d.exists(
                  "SELECT lesson_id FROM lesson_progress WHERE enrollment_id=? AND lesson_id=?",
                  e.get("id"),
                  lesson.get("id")),
              403,
              "Materi terkunci. Selesaikan pelajaran sebelumnya.");
      }
  }

  public Map<String, Object> enrollment(Map<String, Object> u, String cid) {
    var e =
        d.list(
            "SELECT * FROM enrollments WHERE user_id=? AND course_id=? AND status IN"
                + " ('ACTIVE','COMPLETED')",
            u.get("id"),
            cid);
    Problem.check(!e.isEmpty(), 403, "Enrollment aktif diperlukan untuk mengakses kursus.");
    return e.getFirst();
  }

  public void url(String url) {
    if (url.isBlank()) return;
    try {
      var uri = URI.create(url);
      Problem.check(
          Set.of("https", "http").contains(uri.getScheme())
              && uri.getHost() != null
              && uri.getUserInfo() == null,
          400,
          "Tautan harus menggunakan http/https.");
    } catch (IllegalArgumentException e) {
      throw new Problem(400, "Tautan tidak valid.");
    }
  }

  public List<Map<String, Object>> modules(String cid, boolean content, String eid) {
    var mods =
        d.list(
            "SELECT * FROM modules WHERE course_id=? "
                + (eid == null ? "AND archived=false" : "")
                + " ORDER BY position,id",
            cid);
    for (var m : mods) {
      List<Map<String, Object>> ls =
          eid == null
              ? d.list(
                  "SELECT * FROM lessons WHERE module_id=? AND archived=false ORDER BY position,id",
                  m.get("id"))
              : d.list(
                  "SELECT l.*,ei.required AS required FROM lessons l JOIN enrollment_items ei ON"
                      + " ei.item_id=l.id AND ei.kind='LESSON' WHERE l.module_id=? AND"
                      + " ei.enrollment_id=? ORDER BY l.position,l.id",
                  m.get("id"),
                  eid);
      if (!content)
        for (var l : ls) {
          l.remove("content");
          l.remove("url");
          l.remove("file_id");
        }
      m.put("lessons", ls);
    }
    return mods.stream()
        .filter(m -> !(boolean) m.get("archived") || !((List<?>) m.get("lessons")).isEmpty())
        .toList();
  }

  public void validPublish(String cid) {
    var c = course(cid);
    Problem.check(
        !c.get("title").toString().isBlank()
            && !c.get("description").toString().isBlank()
            && !c.get("objectives").toString().isBlank(),
        400,
        "Lengkapi judul, deskripsi, dan tujuan kursus.");
    Problem.check(
        d.exists(
            "SELECT l.id FROM lessons l JOIN modules m ON m.id=l.module_id WHERE m.course_id=? AND"
                + " m.archived=false AND l.archived=false",
            cid),
        400,
        "Tambahkan setidaknya satu modul dan pelajaran.");
    Problem.check(
        !d.exists("SELECT id FROM categories WHERE id=? AND archived=true", c.get("category_id")),
        400,
        "Kategori telah diarsipkan.");
    var weights =
        d.db.queryForObject(
            "SELECT COALESCE(SUM(weight),0) FROM (SELECT weight FROM assessments WHERE course_id=?"
                + " AND archived=false UNION ALL SELECT weight FROM assignments WHERE course_id=?"
                + " AND archived=false) x",
            Double.class,
            cid,
            cid);
    boolean has =
        d.exists("SELECT id FROM assessments WHERE course_id=? AND archived=false", cid)
            || d.exists("SELECT id FROM assignments WHERE course_id=? AND archived=false", cid);
    Problem.check(
        !has || Math.abs(weights - 100) < 0.01,
        400,
        "Jumlah bobot kuis/ujian/tugas harus 100% (saat ini " + weights + "%).");
  }

  public String save(Map<String, Object> b, Map<String, Object> u, String cid) {
    boolean create = cid == null;
    var old = create ? null : manage(u, cid);
    if (create) cid = id();
    String category = required(b, "category_id", 36);
    d.one("SELECT id FROM categories WHERE id=? AND archived=false", category);
    String thumbnail = text(b, "thumbnail_id", 36);
    if (!thumbnail.isBlank())
      d.one(
          "SELECT id FROM files WHERE id=? AND course_id=? AND mime IN ('image/png','image/jpeg')",
          thumbnail,
          cid);
    Object[] args = {
      category,
      required(b, "title", 200),
      text(b, "summary", 500),
      text(b, "description", 30000),
      text(b, "objectives", 5000),
      choice(b, "level", "Pemula", "Pemula", "Menengah", "Lanjutan"),
      text(b, "language", 40).isBlank() ? "Bahasa Indonesia" : text(b, "language", 40),
      num(b, "duration", 60, 1, 100000),
      num(b, "price", 0, 0, 1000000000),
      num(b, "min_score", 70, 0, 100),
      bool(b, "sequential", false),
      thumbnail.isBlank() ? null : thumbnail,
      now()
    };
    var params = new ArrayList<>(Arrays.asList(args));
    if (create) {
      params.addFirst(u.get("id"));
      params.addFirst(cid);
      params.add(now());
      d.db.update(
          "INSERT INTO"
              + " courses(id,instructor_id,category_id,title,summary,description,objectives,level,language,duration,price,min_score,sequential,thumbnail_id,updated_at,created_at)"
              + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
          params.toArray());
    } else {
      params.add(cid);
      d.db.update(
          "UPDATE courses SET"
              + " category_id=?,title=?,summary=?,description=?,objectives=?,level=?,language=?,duration=?,price=?,min_score=?,sequential=?,thumbnail_id=?,updated_at=?"
              + " WHERE id=?",
          params.toArray());
    }
    d.audit(
        u.get("id").toString(),
        create ? "COURSE_CREATED" : "COURSE_UPDATED",
        cid,
        Map.of("title", b.get("title")));
    return cid;
  }
}
