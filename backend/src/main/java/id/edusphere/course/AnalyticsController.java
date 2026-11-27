package id.edusphere.course;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courses/{cid}/analytics")
public class AnalyticsController {
  final Data d;
  final AuthService a;
  final CourseService c;

  public AnalyticsController(Data d, AuthService a, CourseService c) {
    this.d = d;
    this.a = a;
    this.c = c;
  }

  @GetMapping
  Object analytics(
      HttpServletRequest req,
      @PathVariable String cid,
      @RequestParam(defaultValue = "") String from,
      @RequestParam(defaultValue = "") String to,
      @RequestParam(defaultValue = "false") boolean csv) {
    c.manage(a.require(req), cid);
    String where = " WHERE course_id=? AND (?='' OR created_at>=?) AND (?='' OR created_at<=?)";
    Object[] args = {cid, from, from, to, to};
    if (csv) {
      var rows =
          d.list(
              "SELECT u.name,u.email,e.status,e.created_at FROM enrollments e JOIN users u ON"
                  + " u.id=e.user_id WHERE e.course_id=? AND (?='' OR e.created_at>=?) AND (?='' OR"
                  + " e.created_at<=?) ORDER BY u.name LIMIT 5000",
              args);
      var out = new StringBuilder("\uFEFFNama,Email,Status,Terdaftar\r\n");
      for (var row : rows) {
        out.append(
                String.join(
                    ",",
                    List.of("name", "email", "status", "created_at").stream()
                        .map(k -> cell(Objects.toString(row.get(k), "")))
                        .toList()))
            .append("\r\n");
      }
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=peserta-kursus.csv")
          .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
          .body(out.toString());
    }
    long total = d.db.queryForObject("SELECT count(*) FROM enrollments" + where, Long.class, args);
    long completed =
        d.db.queryForObject(
            "SELECT count(*) FROM enrollments" + where + " AND status='COMPLETED'",
            Long.class,
            args);
    var averages =
        d.one(
            "SELECT AVG(score) AS average FROM (SELECT t.score FROM attempts t JOIN assessments a"
                + " ON a.id=t.assessment_id WHERE a.course_id=? AND t.status='SUBMITTED' UNION ALL"
                + " SELECT s.score FROM submissions s JOIN assignments a ON a.id=s.assignment_id"
                + " WHERE a.course_id=? AND s.status='GRADED') g",
            cid,
            cid);
    var result = new LinkedHashMap<String, Object>();
    result.put("total", total);
    result.put("completed", completed);
    result.put("completion_rate", total == 0 ? 0 : Math.round(100.0 * completed / total));
    result.put("average_score", averages.get("average"));
    result.put(
        "by_status",
        d.list(
            "SELECT status,count(*) AS total FROM enrollments" + where + " GROUP BY status", args));
    result.put(
        "recent_activity",
        d.list(
            "SELECT u.name,l.title,p.completed_at FROM lesson_progress p JOIN enrollments e ON"
                + " e.id=p.enrollment_id JOIN users u ON u.id=e.user_id JOIN lessons l ON"
                + " l.id=p.lesson_id WHERE e.course_id=? ORDER BY p.completed_at DESC LIMIT 10",
            cid));
    return result;
  }

  String cell(String s) {
    if (s.matches("^[=+@\\-\\t\\r].*")) s = "'" + s;
    return "\"" + s.replace("\"", "\"\"") + "\"";
  }
}
