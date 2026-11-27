package id.edusphere.auth;

import static id.edusphere.common.Data.*;

import id.edusphere.common.*;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
  private final AuthService a;
  private final Data d;

  public AuthController(AuthService a, Data d) {
    this.a = a;
    this.d = d;
  }

  @GetMapping("/health")
  Object health() {
    d.db.queryForObject("SELECT 1", Integer.class);
    return Map.of("status", "UP", "service", "EduSphere");
  }

  @PostMapping("/auth/register")
  @Transactional
  Object register(@RequestBody Map<String, Object> b, HttpServletResponse res) {
    String uid = a.createUser(b, "STUDENT");
    var u = d.one("SELECT * FROM users WHERE id=?", uid);
    a.sendToken(uid, u.get("email").toString(), "VERIFY");
    a.session(u, res);
    return a.safe(u);
  }

  @PostMapping("/auth/login")
  Object login(@RequestBody Map<String, Object> b, HttpServletResponse res) {
    String email = a.email(b);
    String pass = required(b, "password", 72);
    var rows = d.list("SELECT * FROM users WHERE email=?", email);
    String dummy = "$2a$12$S1Vl2UjsDscCo9mMAjn.Q.pEog12pM8uPBcX5nMS37ndMjtAtY.dK";
    boolean ok =
        a.matches(pass, rows.isEmpty() ? dummy : rows.getFirst().get("password").toString());
    Problem.check(
        ok && !rows.isEmpty() && rows.getFirst().get("status").equals("ACTIVE"),
        401,
        "Email atau kata sandi tidak valid.");
    var u = rows.getFirst();
    a.session(u, res);
    return a.safe(u);
  }

  @PostMapping("/auth/logout")
  Object logout(HttpServletRequest req, HttpServletResponse res) {
    d.db.update("DELETE FROM sessions WHERE token=?", a.hash(a.cookieToken(req)));
    a.cookie(res, "", 0);
    return Map.of("message", "Anda telah keluar.");
  }

  @PostMapping("/auth/forgot-password")
  @Transactional
  Object forgot(@RequestBody Map<String, Object> b) {
    var rows = d.list("SELECT * FROM users WHERE email=? AND status='ACTIVE'", a.email(b));
    if (!rows.isEmpty())
      a.sendToken(
          rows.getFirst().get("id").toString(), rows.getFirst().get("email").toString(), "RESET");
    return Map.of("message", "Jika email terdaftar, tautan reset akan dikirim.");
  }

  @PostMapping("/auth/reset-password")
  Object reset(@RequestBody Map<String, Object> b) {
    a.consume(required(b, "token", 100), "RESET", b);
    return Map.of("message", "Kata sandi diperbarui. Silakan masuk kembali.");
  }

  @PostMapping("/auth/verify-email")
  Object verify(@RequestBody Map<String, Object> b) {
    a.consume(required(b, "token", 100), "VERIFY", b);
    return Map.of("message", "Email berhasil diverifikasi.");
  }

  @PostMapping("/auth/resend-verification")
  Object resend(HttpServletRequest req) {
    var u = a.optional(req);
    Problem.check(u != null, 401, "Silakan masuk.");
    a.sendToken(u.get("id").toString(), u.get("email").toString(), "VERIFY");
    return Map.of("message", "Email verifikasi dikirim.");
  }

  @GetMapping("/users/me")
  Object me(HttpServletRequest req) {
    var u = a.optional(req);
    Problem.check(u != null, 401, "Silakan masuk.");
    return a.safe(u);
  }

  @PatchMapping("/users/me")
  Object profile(HttpServletRequest req, @RequestBody Map<String, Object> b) {
    var u = a.require(req);
    Problem.check(
        !b.containsKey("role") && !b.containsKey("status"),
        403,
        "Peran dan status hanya dapat diubah administrator.");
    d.db.update(
        "UPDATE users SET name=?,bio=? WHERE id=?",
        required(b, "name", 120),
        text(b, "bio", 3000),
        u.get("id"));
    return a.safe(d.one("SELECT * FROM users WHERE id=?", u.get("id")));
  }

  @PostMapping("/users/me/password")
  @Transactional
  Object change(
      HttpServletRequest req, @RequestBody Map<String, Object> b, HttpServletResponse res) {
    var u = a.require(req);
    Problem.check(
        a.matches(required(b, "current_password", 72), u.get("password").toString()),
        400,
        "Kata sandi saat ini salah.");
    d.db.update("UPDATE users SET password=? WHERE id=?", a.password(b), u.get("id"));
    d.db.update("DELETE FROM sessions WHERE user_id=?", u.get("id"));
    a.cookie(res, "", 0);
    return Map.of("message", "Kata sandi diubah. Silakan masuk kembali.");
  }
}
