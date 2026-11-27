package id.edusphere.files;

import static id.edusphere.common.Data.*;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import id.edusphere.course.CourseService;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileController {
  final Data d;
  final AuthService a;
  final CourseService c;
  final Path storage;
  final Tika tika = new Tika();

  public FileController(
      Data d, AuthService a, CourseService c, @Value("${app.storage}") String path)
      throws IOException {
    this.d = d;
    this.a = a;
    this.c = c;
    this.storage = Path.of(path).toAbsolutePath().normalize();
    Files.createDirectories(storage);
  }

  @PostMapping
  Object upload(
      HttpServletRequest req, @RequestParam String course_id, @RequestParam MultipartFile file)
      throws IOException {
    var u = a.require(req);
    c.access(u, course_id);
    String name =
        Objects.toString(file.getOriginalFilename(), "file").replaceAll("[\\\\/\\p{Cntrl}]", "_");
    if (name.length() > 180) name = name.substring(name.length() - 180);
    int dot = name.lastIndexOf('.');
    String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    Problem.check(
        Set.of("pdf", "docx", "pptx", "txt", "zip", "png", "jpg", "jpeg", "mp4", "webm")
            .contains(ext),
        400,
        "Jenis berkas tidak diizinkan.");
    Problem.check(
        file.getSize() > 0 && file.getSize() <= 52428800,
        400,
        "Berkas harus berukuran 1 byte–50 MB.");
    byte[] bytes = file.getBytes();
    String detected = tika.detect(bytes, name);
    String mime =
        switch (ext) {
          case "pdf" -> "application/pdf";
          case "png" -> "image/png";
          case "jpg", "jpeg" -> "image/jpeg";
          case "mp4" -> "video/mp4";
          case "webm" -> "video/webm";
          case "txt" -> "text/plain";
          case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
          case "pptx" ->
              "application/vnd.openxmlformats-officedocument.presentationml.presentation";
          default -> "application/zip";
        };
    boolean zip = Set.of("zip", "docx", "pptx").contains(ext);
    Problem.check(
        detected.equals(mime)
            || (zip && (detected.contains("zip") || detected.contains("openxmlformats"))),
        400,
        "Isi berkas tidak sesuai jenis yang dipilih.");
    if (ext.equals("docx") || ext.equals("pptx")) {
      boolean valid = false;
      try (var z = new ZipInputStream(new ByteArrayInputStream(bytes))) {
        int count = 0;
        ZipEntry e;
        while ((e = z.getNextEntry()) != null && count++ < 2000) {
          String n = e.getName();
          if (n.equals(ext.equals("docx") ? "word/document.xml" : "ppt/presentation.xml")) {
            valid = true;
            break;
          }
        }
      }
      Problem.check(valid, 400, "Struktur dokumen Office tidak valid.");
    }
    String fid = id();
    Path target = storage.resolve(fid);
    Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
    try {
      d.db.update(
          "INSERT INTO files(id,owner_id,course_id,name,mime,size,extension,created_at) VALUES(?,?,?,?,?,?,?,?)",
          fid,
          u.get("id"),
          course_id,
          name,
          mime,
          file.getSize(),
          ext,
          now());
    } catch (RuntimeException ex) {
      Files.deleteIfExists(target);
      throw ex;
    }
    return d.one("SELECT * FROM files WHERE id=?", fid);
  }

  @GetMapping("/{fid}")
  Object download(
      HttpServletRequest req,
      @PathVariable String fid,
      @RequestParam(defaultValue = "false") boolean download) {
    var f = d.one("SELECT * FROM files WHERE id=?", fid);
    String cid = f.get("course_id").toString();
    var course = c.course(cid);
    boolean thumbnail =
        fid.equals(course.get("thumbnail_id"))
            && course.get("status").equals("PUBLISHED")
            && f.get("mime").toString().startsWith("image/");
    if (!thumbnail) {
      var u = a.require(req);
      c.access(u, cid);
      boolean manager = c.manages(u, course);
      if (!manager && !u.get("id").equals(f.get("owner_id"))) {
        var e = c.enrollment(u, cid);
        var lessons =
            d.list(
                "SELECT l.* FROM lessons l JOIN enrollment_items ei ON ei.item_id=l.id AND"
                    + " ei.kind='LESSON' WHERE l.file_id=? AND ei.enrollment_id=?",
                fid,
                e.get("id"));
        boolean assignmentAttachment =
            d.exists(
                "SELECT a.id FROM assignments a JOIN enrollment_items ei ON ei.item_id=a.id AND"
                    + " ei.kind='ASSIGNMENT' WHERE a.attachment_id=? AND ei.enrollment_id=?",
                fid,
                e.get("id"));
        Problem.check(
            !lessons.isEmpty() || assignmentAttachment, 403, "Berkas ini tidak dapat diakses.");
        if (download && !assignmentAttachment)
          Problem.check(
              lessons.stream().anyMatch(x -> (boolean) x.get("downloadable")),
              403,
              "Unduhan materi dinonaktifkan.");
        for (var lesson : lessons) c.lessonAccess(u, cid, lesson.get("id").toString());
      }
      if (!u.get("id").equals(f.get("owner_id")))
        d.db.update("UPDATE files SET accessed_at=COALESCE(accessed_at,?) WHERE id=?", now(), fid);
    }
    Path target = storage.resolve(fid).normalize();
    Problem.check(
        target.startsWith(storage) && Files.exists(target), 404, "Berkas tidak ditemukan.");
    String disposition = download ? "attachment" : "inline";
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(f.get("mime").toString()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.builder(disposition)
                .filename(f.get("name").toString(), java.nio.charset.StandardCharsets.UTF_8)
                .build()
                .toString())
        .body(new FileSystemResource(target));
  }

  @DeleteMapping("/{fid}")
  Object delete(HttpServletRequest req, @PathVariable String fid) throws IOException {
    var u = a.require(req);
    var f = d.one("SELECT * FROM files WHERE id=?", fid);
    c.manage(u, f.get("course_id").toString());
    Problem.check(f.get("accessed_at") == null, 409, "Berkas sudah digunakan; simpan untuk retensi riwayat.");
    Problem.check(
        !d.exists("SELECT id FROM lessons WHERE file_id=?", fid)
            && !d.exists("SELECT id FROM submissions WHERE file_id=?", fid)
            && !d.exists("SELECT id FROM courses WHERE thumbnail_id=?", fid)
            && !d.exists("SELECT id FROM submission_versions WHERE snapshot::jsonb->>'file_id'=?", fid)
            && !d.exists("SELECT id FROM assignments WHERE attachment_id=?", fid),
        409,
        "Berkas masih direferensikan oleh materi atau tugas.");
    d.db.update("DELETE FROM files WHERE id=?", fid);
    Files.deleteIfExists(storage.resolve(fid));
    return Map.of("message", "Berkas dihapus.");
  }
}
