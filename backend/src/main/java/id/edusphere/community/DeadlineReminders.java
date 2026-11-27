package id.edusphere.community;

import id.edusphere.common.Data;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DeadlineReminders {
  final Data d;

  public DeadlineReminders(Data d) {
    this.d = d;
  }

  @Scheduled(fixedDelay = 60000, initialDelay = 60000)
  @Transactional
  public void send() {
    var items =
        d.list(
            "SELECT e.user_id,a.id,a.title,a.course_id,a.due_at AS deadline FROM assignments a JOIN"
                + " enrollment_items ei ON ei.item_id=a.id AND ei.kind='ASSIGNMENT' JOIN"
                + " enrollments e ON e.id=ei.enrollment_id WHERE e.status='ACTIVE' AND a.due_at>?"
                + " AND a.due_at<? UNION ALL SELECT e.user_id,a.id,a.title,a.course_id,a.closes_at"
                + " AS deadline FROM assessments a JOIN enrollment_items ei ON ei.item_id=a.id AND"
                + " ei.kind='ASSESSMENT' JOIN enrollments e ON e.id=ei.enrollment_id WHERE"
                + " e.status='ACTIVE' AND a.closes_at>? AND a.closes_at<?",
            Data.now(),
            Instant.now().plusSeconds(86400).toString(),
            Data.now(),
            Instant.now().plusSeconds(86400).toString());
    for (var i : items)
      if (d.db.update(
              "INSERT INTO sent_reminders VALUES(?,?) ON CONFLICT DO NOTHING",
              i.get("user_id"),
              i.get("id"))
          > 0)
        d.notify(
            i.get("user_id").toString(),
            "Tenggat mendekat: " + i.get("title") + " (" + i.get("deadline") + ")",
            "/learn/" + i.get("course_id"));
  }
}
