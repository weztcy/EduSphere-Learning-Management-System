package id.edusphere.learning;

import static id.edusphere.common.Data.*;

import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LearningService {
  final Data d;
  final CourseService c;

  public LearningService(Data d, CourseService c) {
    this.d = d;
    this.c = c;
  }

  @Transactional
  public Map<String, Object> studentSummary(String eid) {
    var result = check(eid);
    boolean hidden = false;
    for (var g : (List<Map<String, Object>>) result.get("grades")) {
      if (g.get("kind").equals("ASSESSMENT")) {
        var def = d.one("SELECT reveal,closes_at FROM assessments WHERE id=?", g.get("id"));
        boolean visible =
            def.get("reveal").equals("IMMEDIATE")
                || (def.get("reveal").equals("AFTER_END")
                    && def.get("closes_at") != null
                    && java.time.Instant.parse(def.get("closes_at").toString())
                        .isBefore(java.time.Instant.now()));
        if (!visible) {
          g.put("score", null);
          g.put("passed", null);
          g.put("feedback", "");
          hidden = true;
        }
      }
    }
    if (hidden) result.put("final_score", null);
    return result;
  }

  @Transactional
  public Map<String, Object> enroll(Map<String, Object> u, String cid) {
    d.one("SELECT id FROM users WHERE id=? FOR UPDATE", u.get("id"));
    var course = c.course(cid);
    Problem.check(course.get("status").equals("PUBLISHED"), 400, "Kursus belum diterbitkan.");
    Problem.check(
        ((Number) course.get("price")).longValue() == 0,
        409,
        "Kursus berbayar belum tersedia. Integrasi gateway belum dikonfigurasi.");
    Problem.check(
        !d.exists(
            "SELECT p.required_course_id FROM prerequisites p WHERE p.course_id=? AND NOT"
                + " EXISTS(SELECT 1 FROM enrollments e WHERE e.course_id=p.required_course_id AND"
                + " e.user_id=? AND e.status='COMPLETED')",
            cid,
            u.get("id")),
        400,
        "Selesaikan kursus prasyarat terlebih dahulu.");
    var old = d.list("SELECT * FROM enrollments WHERE user_id=? AND course_id=?", u.get("id"), cid);
    if (!old.isEmpty()) return old.getFirst();
    String eid = id();
    d.db.update(
        "INSERT INTO enrollments(id,user_id,course_id,status,created_at,passing_score,sequential)"
            + " VALUES(?,?,?,'ACTIVE',?,?,?)",
        eid,
        u.get("id"),
        cid,
        now(),
        course.get("min_score"),
        course.get("sequential"));
    d.db.update(
        "INSERT INTO enrollment_items SELECT ?, 'LESSON',l.id,l.required FROM lessons l JOIN"
            + " modules m ON m.id=l.module_id WHERE m.course_id=? AND l.archived=false AND"
            + " m.archived=false",
        eid,
        cid);
    d.db.update(
        "INSERT INTO enrollment_items SELECT ?, 'ASSESSMENT',id,required FROM assessments WHERE"
            + " course_id=? AND archived=false",
        eid,
        cid);
    d.db.update(
        "INSERT INTO enrollment_items SELECT ?, 'ASSIGNMENT',id,required FROM assignments WHERE"
            + " course_id=? AND archived=false",
        eid,
        cid);
    d.notify(u.get("id").toString(), "Anda terdaftar di " + course.get("title"), "/learn/" + cid);
    d.audit(u.get("id").toString(), "ENROLLED", cid, Map.of("enrollment", eid));
    return d.one("SELECT * FROM enrollments WHERE id=?", eid);
  }

  public List<Map<String, Object>> grades(String eid) {
    var e = d.one("SELECT * FROM enrollments WHERE id=?", eid);
    String uid = e.get("user_id").toString();
    var grades = new ArrayList<Map<String, Object>>();
    for (var item :
        d.list("SELECT * FROM enrollment_items WHERE enrollment_id=? AND kind<>'LESSON'", eid)) {
      boolean quiz = item.get("kind").equals("ASSESSMENT");
      String table = quiz ? "assessments" : "assignments";
      var def =
          d.one(
              "SELECT id,title,weight,min_score FROM " + table + " WHERE id=?",
              item.get("item_id"));
      var scores =
          quiz
              ? d.list(
                  "SELECT score,status,feedback FROM attempts WHERE assessment_id=? AND user_id=?"
                      + " AND status='SUBMITTED' AND score IS NOT NULL ORDER BY score DESC LIMIT 1",
                  item.get("item_id"),
                  uid)
              : d.list(
                  "SELECT score,status,feedback FROM submissions WHERE assignment_id=? AND"
                      + " user_id=? AND published=true AND status='GRADED'",
                  item.get("item_id"),
                  uid);
      def.put("kind", item.get("kind"));
      def.put("required", item.get("required"));
      def.put("score", scores.isEmpty() ? null : scores.getFirst().get("score"));
      def.put("feedback", scores.isEmpty() ? "" : scores.getFirst().get("feedback"));
      def.put(
          "passed",
          !scores.isEmpty()
              && ((Number) scores.getFirst().get("score")).doubleValue()
                  >= ((Number) def.get("min_score")).doubleValue());
      grades.add(def);
    }
    return grades;
  }

  @Transactional
  public Map<String, Object> check(String eid) {
    var e = d.one("SELECT * FROM enrollments WHERE id=? FOR UPDATE", eid);
    var items =
        d.list("SELECT * FROM enrollment_items WHERE enrollment_id=? AND required=true", eid);
    var grades = grades(eid);
    int done = 0;
    boolean passed = true;
    for (var i : items) {
      String kind = i.get("kind").toString();
      String item = i.get("item_id").toString();
      if (kind.equals("LESSON")) {
        if (d.exists(
            "SELECT lesson_id FROM lesson_progress WHERE enrollment_id=? AND lesson_id=?",
            eid,
            item)) done++;
      } else {
        var g = grades.stream().filter(x -> x.get("id").equals(item)).findFirst().orElseThrow();
        if (g.get("score") != null) done++;
        if (!(boolean) g.get("passed")) passed = false;
      }
    }
    double totalWeight =
        grades.stream().mapToDouble(x -> ((Number) x.get("weight")).doubleValue()).sum();
    boolean allGraded =
        grades.stream()
            .filter(x -> ((Number) x.get("weight")).doubleValue() > 0)
            .allMatch(x -> x.get("score") != null);
    Double finalScore =
        grades.isEmpty()
            ? null
            : allGraded && totalWeight > 0
                ? grades.stream()
                        .mapToDouble(
                            x ->
                                x.get("score") == null
                                    ? 0
                                    : ((Number) x.get("score")).doubleValue()
                                        * ((Number) x.get("weight")).doubleValue())
                        .sum()
                    / totalWeight
                : null;
    double progress = items.isEmpty() ? 0 : 100.0 * done / items.size();
    var course = c.course(e.get("course_id").toString());
    boolean eligible =
        !items.isEmpty()
            && done == items.size()
            && passed
            && (grades.isEmpty()
                || (finalScore != null
                    && finalScore >= ((Number) e.get("passing_score")).doubleValue()));
    if (eligible && List.of("ACTIVE", "COMPLETED").contains(e.get("status"))) {
      d.db.update("UPDATE enrollments SET status='COMPLETED' WHERE id=?", eid);
      if (!d.exists("SELECT id FROM certificates WHERE enrollment_id=?", eid)) {
        var user = d.one("SELECT name FROM users WHERE id=?", e.get("user_id"));
        String code =
            "EDU-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        d.db.update(
            "INSERT INTO"
                + " certificates(id,enrollment_id,code,student_name,course_title,instructor_name,issued_at)"
                + " VALUES(?,?,?,?,?,?,?)",
            id(),
            eid,
            code,
            user.get("name"),
            course.get("title"),
            course.get("instructor_name"),
            now());
        d.notify(e.get("user_id").toString(), "Sertifikat Anda telah terbit!", "/certificates");
        d.audit(null, "CERTIFICATE_ISSUED", eid, Map.of("code", code));
      }
    }
    var result = new LinkedHashMap<String, Object>();
    result.put("progress", Math.round(progress));
    result.put("completed_items", done);
    result.put("required_items", items.size());
    result.put("final_score", finalScore);
    result.put("eligible", eligible);
    result.put("grades", grades);
    result.put(
        "status", eligible && e.get("status").equals("ACTIVE") ? "COMPLETED" : e.get("status"));
    return result;
  }

  @Transactional
  public void complete(Map<String, Object> u, String cid, String lid) {
    var e = c.enrollment(u, cid);
    d.one("SELECT id FROM enrollments WHERE id=? FOR UPDATE", e.get("id"));
    d.one(
        "SELECT item_id FROM enrollment_items WHERE enrollment_id=? AND kind='LESSON' AND"
            + " item_id=?",
        e.get("id"),
        lid);
    var course = c.course(cid);
    if ((boolean) e.get("sequential")) {
      var lessons =
          c.modules(cid, true, e.get("id").toString()).stream()
              .flatMap(m -> ((List<Map<String, Object>>) m.get("lessons")).stream())
              .toList();
      for (var l : lessons) {
        if (l.get("id").equals(lid)) break;
        if ((boolean) l.get("required"))
          Problem.check(
              d.exists(
                  "SELECT lesson_id FROM lesson_progress WHERE enrollment_id=? AND lesson_id=?",
                  e.get("id"),
                  l.get("id")),
              409,
              "Selesaikan materi sebelumnya terlebih dahulu.");
      }
    }
    d.db.update(
        "INSERT INTO lesson_progress VALUES(?,?,?) ON CONFLICT DO NOTHING",
        e.get("id"),
        lid,
        now());
    d.db.update("UPDATE enrollments SET last_lesson_id=? WHERE id=?", lid, e.get("id"));
    check(e.get("id").toString());
  }
}
