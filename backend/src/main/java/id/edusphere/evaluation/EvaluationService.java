package id.edusphere.evaluation;

import static id.edusphere.common.Data.*;

import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import id.edusphere.learning.LearningService;
import java.time.Instant;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvaluationService {
  final Data d;
  final CourseService c;
  final LearningService l;

  public EvaluationService(Data d, CourseService c, LearningService l) {
    this.d = d;
    this.c = c;
    this.l = l;
  }

  public boolean reveal(Map<String, Object> a) {
    return a.get("reveal").equals("IMMEDIATE")
        || (a.get("reveal").equals("AFTER_END")
            && a.get("closes_at") != null
            && Instant.parse(a.get("closes_at").toString()).isBefore(Instant.now()));
  }

  public List<Map<String, Object>> publicQuestions(Object json, boolean keys) {
    var qs = d.array(json);
    if (!keys)
      for (var q : qs) {
        q.remove("correct");
        q.remove("explanation");
      }
    return qs;
  }

  public List<Map<String, Object>> definitions(String cid, String eid, boolean manager) {
    var rows =
        eid == null
            ? d.list("SELECT * FROM assessments WHERE course_id=? AND archived=false", cid)
            : d.list(
                "SELECT a.* FROM assessments a JOIN enrollment_items ei ON ei.item_id=a.id AND"
                    + " ei.kind='ASSESSMENT' WHERE ei.enrollment_id=?",
                eid);
    for (var a : rows) {
      a.put("question_count", d.array(a.get("questions")).size());
      if (!manager) a.remove("questions");
      else a.put("questions", d.array(a.get("questions")));
    }
    return rows;
  }

  public List<Map<String, Object>> myAttempts(Map<String, Object> u, String cid) {
    return d.list(
        "SELECT"
            + " t.id,t.assessment_id,t.number,t.status,t.started_at,t.expires_at,t.submitted_at,CASE"
            + " WHEN a.reveal='IMMEDIATE' OR (a.reveal='AFTER_END' AND a.closes_at<?) THEN t.score"
            + " ELSE NULL END AS score,CASE WHEN a.reveal='IMMEDIATE' OR (a.reveal='AFTER_END' AND"
            + " a.closes_at<?) THEN t.feedback ELSE '' END AS feedback FROM attempts t JOIN"
            + " assessments a ON a.id=t.assessment_id WHERE t.user_id=? AND a.course_id=? ORDER BY"
            + " t.started_at DESC",
        now(),
        now(),
        u.get("id"),
        cid);
  }

  public String assessment(Map<String, Object> u, String cid, Map<String, Object> b) {
    c.manage(u, cid);
    String aid = id();
    var qs = d.array(d.stringify(b.getOrDefault("questions", List.of())));
    Problem.check(!qs.isEmpty() && qs.size() <= 100, 400, "Isi 1–100 soal.");
    for (var q : qs) {
      q.put("id", id());
      required(q, "text", 5000);
      String kind = choice(q, "type", "SINGLE", "SINGLE", "MULTIPLE", "BOOLEAN", "SHORT");
      q.put("type", kind);
      q.put("weight", num(q, "weight", 1, 1, 100));
      var options = q.get("options") instanceof List<?> opts ? opts : List.of();
      if (!kind.equals("SHORT")) {
        Problem.check(
            options.size() >= 2
                && options.size() <= 10
                && options.stream()
                    .allMatch(x -> x instanceof String && x.toString().length() <= 1000),
            400,
            "Opsi jawaban tidak valid.");
        var correct = q.get("correct") instanceof List<?> keys ? keys : List.of();
        Problem.check(
            !correct.isEmpty() && (kind.equals("MULTIPLE") || correct.size() == 1),
            400,
            "Kunci jawaban wajib diisi.");
        for (var key : correct) {
          int n = Integer.parseInt(key.toString());
          Problem.check(n >= 0 && n < options.size(), 400, "Indeks kunci jawaban tidak valid.");
        }
      } else q.put("correct", List.of());
      q.put("explanation", text(q, "explanation", 5000));
    }
    String open = date(b, "opens_at"), close = date(b, "closes_at");
    Problem.check(
        open == null || close == null || Instant.parse(open).isBefore(Instant.parse(close)),
        400,
        "Jadwal akhir harus setelah jadwal awal.");
    d.db.update(
        "INSERT INTO"
            + " assessments(id,course_id,title,instructions,kind,duration,max_attempts,min_score,required,weight,opens_at,closes_at,randomize,reveal,questions)"
            + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
        aid,
        cid,
        required(b, "title", 200),
        text(b, "instructions", 10000),
        choice(b, "kind", "QUIZ", "QUIZ", "EXAM"),
        num(b, "duration", 20, 1, 240),
        num(b, "max_attempts", 3, 1, 100),
        num(b, "min_score", 70, 0, 100),
        bool(b, "required", true),
        num(b, "weight", 50, 0, 100),
        open,
        close,
        bool(b, "randomize", false),
        choice(b, "reveal", "IMMEDIATE", "IMMEDIATE", "AFTER_END", "NEVER"),
        d.stringify(qs));
    d.audit(u.get("id").toString(), "ASSESSMENT_CREATED", aid, Map.of("course_id", cid));
    return aid;
  }

  @Transactional
  public Map<String, Object> start(Map<String, Object> u, String aid) {
    var def = d.one("SELECT * FROM assessments WHERE id=?", aid);
    String cid = def.get("course_id").toString();
    var e = c.enrollment(u, cid);
    d.one("SELECT id FROM enrollments WHERE id=? FOR UPDATE", e.get("id"));
    d.one(
        "SELECT item_id FROM enrollment_items WHERE enrollment_id=? AND kind='ASSESSMENT' AND"
            + " item_id=?",
        e.get("id"),
        aid);
    Instant now = Instant.now();
    Problem.check(
        def.get("opens_at") == null || !now.isBefore(Instant.parse(def.get("opens_at").toString())),
        409,
        "Evaluasi belum dibuka.");
    Problem.check(
        def.get("closes_at") == null
            || now.isBefore(Instant.parse(def.get("closes_at").toString())),
        409,
        "Evaluasi sudah ditutup.");
    var current =
        d.list(
            "SELECT * FROM attempts WHERE assessment_id=? AND user_id=? AND status='IN_PROGRESS'",
            aid,
            u.get("id"));
    if (!current.isEmpty()) {
      var t = current.getFirst();
      if (Instant.parse(t.get("expires_at").toString()).isBefore(now)) finish(t);
      else return view(t, u, false);
    }
    int n =
        d.db.queryForObject(
                "SELECT count(*) FROM attempts WHERE assessment_id=? AND user_id=?",
                Integer.class,
                aid,
                u.get("id"))
            + 1;
    Problem.check(
        n <= ((Number) def.get("max_attempts")).intValue(), 409, "Batas percobaan telah tercapai.");
    var qs = d.array(def.get("questions"));
    if ((boolean) def.get("randomize")) {
      Collections.shuffle(qs);
      for (var q : qs)
        if (!q.get("type").equals("SHORT")) {
          var options = (List<?>) q.get("options");
          var order = new ArrayList<Integer>();
          for (int i = 0; i < options.size(); i++) order.add(i);
          Collections.shuffle(order);
          List<?> keys = (List<?>) q.get("correct");
          var newKeys = new ArrayList<Integer>();
          for (int i = 0; i < order.size(); i++) {
            int oldIndex = order.get(i);
            if (keys.stream().anyMatch(k -> Integer.parseInt(k.toString()) == oldIndex))
              newKeys.add(i);
          }
          q.put("options", order.stream().map(options::get).toList());
          q.put("correct", newKeys);
        }
    }
    Instant expiry = now.plusSeconds(((Number) def.get("duration")).longValue() * 60);
    if (def.get("closes_at") != null
        && Instant.parse(def.get("closes_at").toString()).isBefore(expiry))
      expiry = Instant.parse(def.get("closes_at").toString());
    String tid = id();
    d.db.update(
        "INSERT INTO attempts(id,assessment_id,user_id,number,started_at,expires_at,snapshot)"
            + " VALUES(?,?,?,?,?,?,?)",
        tid,
        aid,
        u.get("id"),
        n,
        now.toString(),
        expiry.toString(),
        d.stringify(qs));
    return view(d.one("SELECT * FROM attempts WHERE id=?", tid), u, false);
  }

  public Map<String, Object> view(Map<String, Object> t, Map<String, Object> u, boolean manager) {
    var def = d.one("SELECT * FROM assessments WHERE id=?", t.get("assessment_id"));
    Problem.check(
        manager || u.get("id").equals(t.get("user_id")), 403, "Attempt ini bukan milik Anda.");
    var out = new LinkedHashMap<>(t);
    out.remove("snapshot");
    out.put(
        "questions",
        publicQuestions(
            t.get("snapshot"), manager || (!t.get("status").equals("IN_PROGRESS") && reveal(def))));
    out.put("answers", d.object(t.get("answers")));
    out.put("title", def.get("title"));
    if (!manager && !reveal(def)) {
      out.put("score", null);
      out.put("feedback", "");
    }
    return out;
  }

  @Transactional
  public Map<String, Object> save(
      Map<String, Object> u, String tid, Map<String, Object> b, boolean submit) {
    var t = d.one("SELECT * FROM attempts WHERE id=? FOR UPDATE", tid);
    Problem.check(u.get("id").equals(t.get("user_id")), 403, "Attempt ini bukan milik Anda.");
    var def = d.one("SELECT * FROM assessments WHERE id=?", t.get("assessment_id"));
    c.enrollment(u, def.get("course_id").toString());
    if (!t.get("status").equals("IN_PROGRESS")) return view(t, u, false);
    if (Instant.parse(t.get("expires_at").toString()).isBefore(Instant.now())) {
      finish(t);
      return view(d.one("SELECT * FROM attempts WHERE id=?", tid), u, false);
    }
    var answers = d.object(d.stringify(b.getOrDefault("answers", Map.of())));
    Problem.check(d.stringify(answers).length() < 100000, 400, "Jawaban terlalu panjang.");
    var qs = d.array(t.get("snapshot"));
    for (var entry : answers.entrySet()) {
      var q =
          qs.stream()
              .filter(x -> x.get("id").equals(entry.getKey()))
              .findFirst()
              .orElseThrow(() -> new Problem(400, "ID soal tidak dikenal."));
      if (q.get("type").equals("SHORT"))
        Problem.check(
            entry.getValue() instanceof String && entry.getValue().toString().length() <= 10000,
            400,
            "Jawaban singkat tidak valid.");
      else {
        Problem.check(entry.getValue() instanceof List<?>, 400, "Jawaban harus berupa pilihan.");
        var values = (List<?>) entry.getValue();
        Problem.check(
            q.get("type").equals("MULTIPLE") || values.size() <= 1, 400, "Pilih satu jawaban.");
        for (var x : values) {
          int n = Integer.parseInt(x.toString());
          Problem.check(
              n >= 0 && n < ((List<?>) q.get("options")).size(), 400, "Pilihan tidak valid.");
        }
      }
    }
    d.db.update("UPDATE attempts SET answers=? WHERE id=?", d.stringify(answers), tid);
    t.put("answers", d.stringify(answers));
    if (submit) finish(t);
    return view(d.one("SELECT * FROM attempts WHERE id=?", tid), u, false);
  }

  public void finish(Map<String, Object> t) {
    if (!t.get("status").equals("IN_PROGRESS")) return;
    var qs = d.array(t.get("snapshot"));
    var answers = d.object(t.get("answers"));
    double total = 0, points = 0;
    boolean manual = false;
    for (var q : qs) {
      double w = ((Number) q.get("weight")).doubleValue();
      total += w;
      if (q.get("type").equals("SHORT")) {
        manual = true;
        continue;
      }
      var chosen = answers.get(q.get("id").toString()) instanceof List<?> x ? x : List.of();
      var keys = (List<?>) q.get("correct");
      if (new HashSet<>(chosen.stream().map(Object::toString).toList())
          .equals(new HashSet<>(keys.stream().map(Object::toString).toList()))) points += w;
    }
    d.db.update(
        "UPDATE attempts SET submitted_at=?,status=?,score=? WHERE id=? AND status='IN_PROGRESS'",
        now(),
        manual ? "NEEDS_REVIEW" : "SUBMITTED",
        manual ? null : Math.round(points / total * 10000) / 100.0,
        t.get("id"));
    var def = d.one("SELECT course_id FROM assessments WHERE id=?", t.get("assessment_id"));
    var es =
        d.list(
            "SELECT id FROM enrollments WHERE course_id=? AND user_id=?",
            def.get("course_id"),
            t.get("user_id"));
    if (!es.isEmpty()) l.check(es.getFirst().get("id").toString());
  }

  @Scheduled(fixedDelay = 15000)
  @Transactional
  public void expire() {
    for (var t :
        d.list(
            "SELECT * FROM attempts WHERE status='IN_PROGRESS' AND expires_at<? FOR UPDATE SKIP"
                + " LOCKED",
            now())) finish(t);
  }
}
