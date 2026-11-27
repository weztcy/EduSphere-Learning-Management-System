package id.edusphere.auth;

import static id.edusphere.common.Data.*;

import id.edusphere.common.*;
import jakarta.servlet.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  public final Data d;
  public final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
  private final JavaMailSender mail;
  private final String base, from;
  private final boolean secure, verification;

  public AuthService(
      Data d,
      JavaMailSender mail,
      @Value("${app.base-url}") String base,
      @Value("${app.mail-from}") String from,
      @Value("${app.secure-cookie}") boolean secure,
      @Value("${app.email-verification}") boolean verification) {
    this.d = d;
    this.mail = mail;
    this.base = base;
    this.from = from;
    this.secure = secure;
    this.verification = verification;
  }

  public String hash(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public String random() {
    byte[] b = new byte[32];
    new SecureRandom().nextBytes(b);
    return HexFormat.of().formatHex(b);
  }

  public boolean matches(String password, String hash) {
    return encoder.matches(password, hash);
  }

  public String cookieToken(HttpServletRequest req) {
    if (req.getCookies() != null)
      for (var c : req.getCookies()) if (c.getName().equals("edu_session")) return c.getValue();
    return "";
  }

  public Map<String, Object> optional(HttpServletRequest req) {
    String token = cookieToken(req);
    if (token.isBlank()) return null;
    var rows =
        d.list(
            "SELECT u.* FROM sessions s JOIN users u ON u.id=s.user_id WHERE s.token=? AND"
                + " s.expires_at>? AND u.status='ACTIVE'",
            hash(token),
            now());
    if (rows.isEmpty()) return null;
    return rows.getFirst();
  }

  public Map<String, Object> require(HttpServletRequest req) {
    var u = optional(req);
    Problem.check(u != null, 401, "Silakan masuk untuk melanjutkan.");
    Problem.check(
        !verification || (boolean) u.get("verified"),
        403,
        "Verifikasi email Anda terlebih dahulu.");
    return u;
  }

  public Map<String, Object> role(HttpServletRequest r, String... roles) {
    var u = require(r);
    Problem.check(
        Arrays.asList(roles).contains(u.get("role")),
        403,
        "Anda tidak memiliki izin untuk tindakan ini.");
    return u;
  }

  public Map<String, Object> safe(Map<String, Object> u) {
    var m = new LinkedHashMap<>(u);
    m.remove("password");
    return m;
  }

  public void cookie(HttpServletResponse res, String token, int age) {
    res.addHeader(
        "Set-Cookie",
        "edu_session="
            + token
            + "; Path=/; HttpOnly; SameSite=Strict; Max-Age="
            + age
            + (secure ? "; Secure" : ""));
  }

  public void session(Map<String, Object> u, HttpServletResponse res) {
    String token = random();
    d.db.update(
        "INSERT INTO sessions VALUES(?,?,?)",
        hash(token),
        u.get("id"),
        Instant.now().plusSeconds(86400 * 7).toString());
    cookie(res, token, 86400 * 7);
    d.db.update("UPDATE users SET last_active=? WHERE id=?", now(), u.get("id"));
  }

  public String password(Map<String, Object> b) {
    String p = required(b, "password", 72);
    Problem.check(p.length() >= 10, 400, "Kata sandi minimal 10 karakter.");
    return encoder.encode(p);
  }

  public String email(Map<String, Object> b) {
    String e = required(b, "email", 254).toLowerCase(Locale.ROOT);
    Problem.check(e.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"), 400, "Format email tidak valid.");
    return e;
  }

  public String createUser(Map<String, Object> b, String role) {
    String uid = id();
    d.db.update(
        "INSERT INTO users(id,name,email,password,role,verified,created_at) VALUES(?,?,?,?,?,?,?)",
        uid,
        required(b, "name", 120),
        email(b),
        password(b),
        role,
        !verification,
        now());
    return uid;
  }

  public void sendToken(String uid, String email, String kind) {
    String token = random();
    d.db.update("DELETE FROM account_tokens WHERE user_id=? AND kind=?", uid, kind);
    d.db.update(
        "INSERT INTO account_tokens VALUES(?,?,?,?)",
        hash(token),
        uid,
        kind,
        Instant.now().plusSeconds(kind.equals("RESET") ? 1800 : 86400).toString());
    var m = new SimpleMailMessage();
    m.setFrom(from);
    m.setTo(email);
    m.setSubject(kind.equals("RESET") ? "Reset kata sandi EduSphere" : "Verifikasi akun EduSphere");
    m.setText(
        base
            + (kind.equals("RESET") ? "/reset?token=" : "/verify-email?token=")
            + token
            + "\n\nTautan ini hanya dapat dipakai sekali.");
    mail.send(m);
  }

  @Transactional
  public void consume(String token, String kind, Map<String, Object> b) {
    var t =
        d.one(
            "SELECT * FROM account_tokens WHERE token=? AND kind=? AND expires_at>? FOR UPDATE",
            hash(token),
            kind,
            now());
    String uid = t.get("user_id").toString();
    if (kind.equals("RESET")) {
      d.db.update("UPDATE users SET password=? WHERE id=?", password(b), uid);
      d.db.update("DELETE FROM sessions WHERE user_id=?", uid);
    } else d.db.update("UPDATE users SET verified=true WHERE id=?", uid);
    d.db.update("DELETE FROM account_tokens WHERE token=?", hash(token));
    d.audit(uid, kind, null, Map.of());
  }
}
