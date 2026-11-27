package id.edusphere.common;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.learning.LearningService;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoData implements CommandLineRunner {
  final Data d;
  final AuthService a;
  final LearningService l;
  final boolean enabled;
  final String password;

  public DemoData(
      Data d,
      AuthService a,
      LearningService l,
      @Value("${app.demo-enabled}") boolean enabled,
      @Value("${app.demo-password}") String password) {
    this.d = d;
    this.a = a;
    this.l = l;
    this.enabled = enabled;
    this.password = password;
  }

  @Override
  @Transactional
  public void run(String... args) {
    if (!enabled || d.exists("SELECT id FROM users LIMIT 1")) return;
    Problem.check(password.length() >= 10, 500, "DEMO_PASSWORD minimal 10 karakter.");
    String admin =
        a.createUser(
            Map.of("name", "Dimas Pratama", "email", "admin@edusphere.local", "password", password),
            "ADMIN");
    String instructor =
        a.createUser(
            Map.of(
                "name", "Nadia Putri", "email", "pengajar@edusphere.local", "password", password),
            "INSTRUCTOR");
    String student =
        a.createUser(
            Map.of(
                "name", "Aditya Wijaya", "email", "peserta@edusphere.local", "password", password),
            "STUDENT");
    d.db.update("UPDATE users SET verified=true");
    String[] cats = {"Teknologi", "Desain", "Bisnis", "Pengembangan Diri"};
    var catids = new ArrayList<String>();
    for (String name : cats) {
      String id = id();
      catids.add(id);
      d.db.update("INSERT INTO categories(id,name) VALUES(?,?)", id, name);
    }
    String[] titles = {
      "Dasar Pengembangan Web Modern",
      "UI/UX Design: Dari Ide ke Prototipe",
      "Analisis Data dengan Python",
      "Komunikasi Efektif di Dunia Kerja",
      "Membangun Strategi Bisnis Digital",
      "Java & Spring Boot untuk Pemula"
    };
    String[] summaries = {
      "Bangun fondasi web yang kuat dengan HTML, CSS, dan JavaScript.",
      "Ciptakan pengalaman digital yang bermakna dan mudah digunakan.",
      "Ubah data menjadi wawasan untuk keputusan yang lebih baik.",
      "Sampaikan ide dengan jelas, percaya diri, dan berdampak.",
      "Kenali pelanggan dan rancang model bisnis yang berkelanjutan.",
      "Pelajari API, database, dan arsitektur aplikasi backend."
    };
    int[] ci = {0, 1, 0, 3, 2, 0};
    for (int i = 0; i < titles.length; i++) {
      String cid = id();
      d.db.update(
          "INSERT INTO"
              + " courses(id,instructor_id,category_id,title,summary,description,objectives,duration,status,created_at,updated_at)"
              + " VALUES(?,?,?,?,?,?,?,?,?,?,?)",
          cid,
          instructor,
          catids.get(ci[i]),
          titles[i],
          summaries[i],
          summaries[i]
              + "\n\n"
              + "Kursus ini memadukan konsep inti, contoh praktis, dan latihan mandiri. Ikuti"
              + " materi berurutan dan uji pemahaman melalui evaluasi di akhir kursus.",
          "Memahami konsep dasar\nMenerapkan melalui latihan\nMenyelesaikan proyek mandiri",
          180 + i * 45,
          "PUBLISHED",
          now(),
          now());
      String mid = id();
      d.db.update(
          "INSERT INTO modules(id,course_id,title) VALUES(?,?,?)",
          mid,
          cid,
          "01 — Mulai dari dasar");
      for (int j = 0; j < 3; j++)
        d.db.update(
            "INSERT INTO lessons(id,module_id,title,content,position) VALUES(?,?,?,?,?)",
            id(),
            mid,
            List.of(
                    "Selamat datang dan tujuan pembelajaran",
                    "Memahami konsep inti",
                    "Latihan dan rangkuman")
                .get(j),
            j == 0
                ? "Selamat datang di "
                    + titles[i]
                    + "!\n\n"
                    + summaries[i]
                    + "\n\n"
                    + "Dalam kursus ini, Anda akan mempelajari konsep, mencoba latihan, dan"
                    + " membuktikan pemahaman melalui kuis. Luangkan waktu untuk membaca setiap"
                    + " pelajaran dan catat pertanyaan di forum."
                : j == 1
                    ? "Sebuah fondasi yang kuat dimulai dari memahami masalah sebelum memilih"
                          + " solusi.\n\n"
                          + "1. Tentukan tujuan yang ingin dicapai.\n"
                          + "2. Pecah masalah menjadi langkah kecil.\n"
                          + "3. Uji setiap langkah dan catat hasilnya.\n\n"
                          + "Contoh: saat membangun aplikasi, mulailah dari kebutuhan pengguna,"
                          + " model data, lalu antarmuka. Validasi asumsi melalui umpan balik"
                          + " pengguna."
                    : "Latihan mandiri\n\n"
                          + "Pilih satu masalah sederhana dalam kegiatan sehari-hari. Tuliskan"
                          + " tujuan, tiga langkah penyelesaian, dan cara mengukur"
                          + " keberhasilannya.\n\n"
                          + "Rangkuman: pahami masalah, rancang solusi, uji hasil, dan perbaiki"
                          + " berdasarkan bukti. Setelah siap, kerjakan kuis untuk menguji"
                          + " pemahaman Anda.",
            j);
      String aid = id();
      d.db.update(
          "INSERT INTO assessments(id,course_id,title,kind,weight,questions)"
              + " VALUES(?,?,?,'QUIZ',100,?)",
          aid,
          cid,
          "Uji pemahaman dasar",
          d.stringify(
              List.of(
                  Map.of(
                      "id",
                      id(),
                      "text",
                      "Apa langkah pertama sebelum memilih solusi?",
                      "type",
                      "SINGLE",
                      "options",
                      List.of(
                          "Memahami masalah dan tujuan",
                          "Langsung menulis kode",
                          "Mengabaikan umpan balik"),
                      "correct",
                      List.of(0),
                      "weight",
                      1,
                      "explanation",
                      "Solusi yang tepat dimulai dari pemahaman masalah."),
                  Map.of(
                      "id",
                      id(),
                      "text",
                      "Pengujian membantu memvalidasi solusi.",
                      "type",
                      "BOOLEAN",
                      "options",
                      List.of("Benar", "Salah"),
                      "correct",
                      List.of(0),
                      "weight",
                      1,
                      "explanation",
                      "Pengujian memberi bukti bahwa solusi memenuhi tujuan."))));
      if (i < 2) {
        var e = l.enroll(Map.of("id", student), cid);
        if (i == 0) {
          var lesson =
              d.one(
                  "SELECT l.id FROM lessons l JOIN modules m ON m.id=l.module_id WHERE"
                      + " m.course_id=? ORDER BY l.position LIMIT 1",
                  cid);
          l.complete(Map.of("id", student), cid, lesson.get("id").toString());
        }
      }
    }
    d.notify(student, "Selamat datang! Perjalanan belajar Anda dimulai di sini.", "/dashboard");
    d.audit(admin, "DEMO_INITIALIZED", null, Map.of("environment", "development"));
  }
}
