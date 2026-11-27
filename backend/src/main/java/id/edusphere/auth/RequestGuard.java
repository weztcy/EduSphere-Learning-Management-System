package id.edusphere.auth;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestGuard extends OncePerRequestFilter {
  private final String origin;
  private final ConcurrentHashMap<String, long[]> buckets = new ConcurrentHashMap<>();

  public RequestGuard(@Value("${app.base-url}") String origin) {
    this.origin = origin;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    res.setHeader("X-Content-Type-Options", "nosniff");
    res.setHeader("Cache-Control", "no-store");
    if (!java.util.Set.of("GET", "HEAD", "OPTIONS").contains(req.getMethod())) {
      if (!"1".equals(req.getHeader("X-EduSphere"))
          || (req.getHeader("Origin") != null && !origin.equals(req.getHeader("Origin")))) {
        res.setStatus(403);
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"Validasi asal permintaan gagal.\"}");
        return;
      }
    }
    if (req.getRequestURI().startsWith("/api/auth/") && !req.getMethod().equals("GET")) {
      long minute = System.currentTimeMillis() / 60000;
      String key = req.getRemoteAddr();
      if (buckets.size() > 10000) buckets.entrySet().removeIf(e -> e.getValue()[0] < minute - 2);
      var bucket =
          buckets.compute(
              key,
              (k, v) ->
                  v == null || v[0] != minute
                      ? new long[] {minute, 1}
                      : new long[] {minute, v[1] + 1});
      if (bucket[1] > 20) {
        res.setStatus(429);
        res.setHeader("Retry-After", "60");
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"Terlalu banyak percobaan. Coba lagi satu menit.\"}");
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
