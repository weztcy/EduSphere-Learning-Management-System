package id.edusphere.admin;

import id.edusphere.auth.AuthService;
import id.edusphere.common.*;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class BootstrapAdmin implements CommandLineRunner {
  final Data d;
  final AuthService a;
  final String email, password;

  public BootstrapAdmin(
      Data d,
      AuthService a,
      @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
      @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
    this.d = d;
    this.a = a;
    this.email = email;
    this.password = password;
  }

  public void run(String... args) {
    if (email.isBlank() || d.exists("SELECT id FROM users LIMIT 1")) return;
    String uid =
        a.createUser(
            Map.of("name", "Administrator", "email", email, "password", password), "ADMIN");
    d.db.update("UPDATE users SET verified=true WHERE id=?", uid);
    d.audit(uid, "ADMIN_BOOTSTRAPPED", uid, Map.of());
  }
}
