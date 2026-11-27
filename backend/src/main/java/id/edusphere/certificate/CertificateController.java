package id.edusphere.certificate;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.learning.LearningService;
import jakarta.servlet.http.*;
import java.awt.Color;
import java.io.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {
  final Data d;
  final AuthService a;
  final LearningService l;

  public CertificateController(Data d, AuthService a, LearningService l) {
    this.d = d;
    this.a = a;
    this.l = l;
  }

  @GetMapping
  Object mine(HttpServletRequest req) {
    var u = a.require(req);
    return d.list(
        "SELECT c.* FROM certificates c JOIN enrollments e ON e.id=c.enrollment_id WHERE"
            + " e.user_id=? ORDER BY c.issued_at DESC",
        u.get("id"));
  }

  @PostMapping("/issue/{eid}")
  Object issue(HttpServletRequest req, @PathVariable String eid) {
    var u = a.require(req);
    var e = d.one("SELECT * FROM enrollments WHERE id=?", eid);
    Problem.check(
        u.get("role").equals("ADMIN") || u.get("id").equals(e.get("user_id")),
        403,
        "Anda tidak memiliki akses.");
    var result = l.check(eid);
    Problem.check(
        (boolean) result.get("eligible")
            && List.of("ACTIVE", "COMPLETED").contains(e.get("status")),
        409,
        "Persyaratan kelulusan belum terpenuhi.");
    return d.one("SELECT * FROM certificates WHERE enrollment_id=?", eid);
  }

  @GetMapping("/verify/{code}")
  Object verify(@PathVariable String code) {
    return d.one(
        "SELECT code,student_name,course_title,instructor_name,issued_at,status FROM certificates"
            + " WHERE code=?",
        code);
  }

  @GetMapping("/{cid}/download")
  Object download(HttpServletRequest req, @PathVariable String cid) throws IOException {
    var u = a.require(req);
    var cert =
        d.one(
            "SELECT c.*,e.user_id FROM certificates c JOIN enrollments e ON e.id=c.enrollment_id"
                + " WHERE c.id=?",
            cid);
    Problem.check(
        u.get("role").equals("ADMIN") || u.get("id").equals(cert.get("user_id")),
        403,
        "Sertifikat ini bukan milik Anda.");
    Problem.check(cert.get("status").equals("VALID"), 409, "Sertifikat telah dibatalkan.");
    try (var doc = new PDDocument();
        var bytes = new ByteArrayOutputStream()) {
      var page = new PDPage(new PDRectangle(842, 595));
      doc.addPage(page);
      try (var s = new PDPageContentStream(doc, page)) {
        s.setStrokingColor(new Color(36, 89, 211));
        s.setLineWidth(3);
        s.addRect(28, 28, 786, 539);
        s.stroke();
        write(s, "EDUSPHERE", 52, 500, 24);
        write(s, "SERTIFIKAT PENYELESAIAN", 52, 425, 30);
        write(s, "Diberikan kepada", 52, 365, 14);
        write(s, cert.get("student_name").toString(), 52, 318, 30);
        write(s, "Atas penyelesaian kursus", 52, 270, 14);
        write(s, cert.get("course_title").toString(), 52, 230, 20);
        write(s, "Pengajar: " + cert.get("instructor_name"), 52, 155, 12);
        write(
            s, "Tanggal terbit: " + cert.get("issued_at").toString().substring(0, 10), 52, 130, 12);
        write(s, "Kode verifikasi: " + cert.get("code"), 52, 92, 12);
        write(s, "Verifikasi melalui menu Verifikasi Sertifikat di EduSphere", 52, 68, 10);
      }
      doc.save(bytes);
      return ResponseEntity.ok()
          .contentType(MediaType.APPLICATION_PDF)
          .header(
              HttpHeaders.CONTENT_DISPOSITION,
              "attachment; filename=EduSphere-" + cert.get("code") + ".pdf")
          .body(bytes.toByteArray());
    }
  }

  void write(PDPageContentStream s, String text, float x, float y, int size) throws IOException {
    var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    String clean = text.replaceAll("[^\\x20-\\x7E]", "?");
    while (font.getStringWidth(clean) / 1000 * size > 735 && size > 8) size--;
    s.beginText();
    s.setNonStrokingColor(new Color(20, 39, 70));
    s.setFont(font, size);
    s.newLineAtOffset(x, y);
    s.showText(clean);
    s.endText();
  }
}
