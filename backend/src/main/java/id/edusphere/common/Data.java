package id.edusphere.common;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class Data {
  public final JdbcTemplate db;
  public final ObjectMapper json;

  public Data(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  public static String id() {
    return UUID.randomUUID().toString();
  }

  public static String now() {
    return Instant.now().toString();
  }

  public static String text(Map<String, Object> b, String key, int max) {
    String s = Objects.toString(b.get(key), "").trim();
    Problem.check(s.length() <= max, 400, key + " terlalu panjang.");
    return s;
  }

  public static String required(Map<String, Object> b, String key, int max) {
    String s = text(b, key, max);
    Problem.check(!s.isBlank(), 400, key + " wajib diisi.");
    return s;
  }

  public static int num(Map<String, Object> b, String key, int def, int min, int max) {
    Object x = b.get(key);
    int n = x == null ? def : Integer.parseInt(x.toString());
    Problem.check(n >= min && n <= max, 400, key + " di luar rentang " + min + "–" + max + ".");
    return n;
  }

  public static boolean bool(Map<String, Object> b, String key, boolean def) {
    return b.containsKey(key) ? Boolean.parseBoolean(b.get(key).toString()) : def;
  }

  public static String choice(Map<String, Object> b, String key, String def, String... options) {
    String s = Objects.toString(b.get(key), def);
    Problem.check(Arrays.asList(options).contains(s), 400, key + " tidak valid.");
    return s;
  }

  public static String date(Map<String, Object> b, String key) {
    String s = text(b, key, 50);
    return s.isBlank() ? null : Instant.parse(s).toString();
  }

  public Map<String, Object> one(String sql, Object... args) {
    var rows = db.queryForList(sql, args);
    if (rows.isEmpty()) throw new Problem(404, "Data tidak ditemukan.");
    return rows.getFirst();
  }

  public boolean exists(String sql, Object... args) {
    return !db.queryForList(sql, args).isEmpty();
  }

  public List<Map<String, Object>> list(String sql, Object... args) {
    return db.queryForList(sql, args);
  }

  public String stringify(Object value) {
    try {
      return json.writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalArgumentException(e);
    }
  }

  public List<Map<String, Object>> array(Object value) {
    try {
      return json.readValue(value.toString(), new TypeReference<>() {});
    } catch (Exception e) {
      throw new Problem(400, "Format daftar tidak valid.");
    }
  }

  public Map<String, Object> object(Object value) {
    try {
      return json.readValue(value.toString(), new TypeReference<>() {});
    } catch (Exception e) {
      throw new Problem(400, "Format objek tidak valid.");
    }
  }

  public void audit(String actor, String action, String object, Object detail) {
    db.update(
        "INSERT INTO audit_log VALUES(?,?,?,?,?,?)",
        id(),
        actor,
        action,
        object,
        stringify(detail),
        now());
  }

  public void notify(String user, String message, String link) {
    db.update(
        "INSERT INTO notifications VALUES(?,?,?,?,false,?)", id(), user, message, link, now());
  }

  public Map<String, Object> page(List<Map<String, Object>> rows, long total, int page, int size) {
    return Map.of("items", rows, "total", total, "page", page, "size", size);
  }
}
