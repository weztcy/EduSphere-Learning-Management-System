package id.edusphere.common;

import org.springframework.http.HttpStatus;

public class Problem extends RuntimeException {
  public final HttpStatus status;

  public Problem(int status, String message) {
    super(message);
    this.status = HttpStatus.valueOf(status);
  }

  public static void check(boolean ok, int status, String message) {
    if (!ok) throw new Problem(status, message);
  }
}
