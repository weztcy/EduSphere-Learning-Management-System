-- The caller provides operational_scope with the imported course IDs.
DO $check$
BEGIN
  IF (SELECT count(*) FROM operational_scope) < 60 THEN
    RAISE EXCEPTION 'Operational course scope is incomplete';
  END IF;

  IF EXISTS (
    SELECT c.id FROM operational_scope sc JOIN courses c ON c.id = sc.id
    JOIN users u ON c.instructor_id=u.id
    LEFT JOIN files f ON (f.id, f.course_id, f.owner_id) = (c.thumbnail_id, c.id, c.instructor_id)
    WHERE f.id IS NULL OR c.title = '' OR c.description = '' OR c.objectives = ''
       OR c.created_at::timestamptz<u.created_at::timestamptz
       OR c.updated_at::timestamptz>now()
       OR NOT EXISTS (SELECT 1 FROM modules m JOIN lessons l ON l.module_id=m.id WHERE m.course_id=c.id)
       OR (SELECT sum(x.weight) FROM (
              SELECT weight FROM assessments a WHERE a.course_id=c.id AND NOT archived
              UNION ALL SELECT weight FROM assignments a WHERE a.course_id=c.id AND NOT archived
            ) x) IS DISTINCT FROM 100
  ) THEN RAISE EXCEPTION 'Incomplete course material or incorrect evaluation weights'; END IF;

  IF EXISTS (
    SELECT 1 FROM files f JOIN operational_scope sc ON sc.id=f.course_id
    JOIN users u ON u.id=f.owner_id
    WHERE f.created_at::timestamptz<u.created_at::timestamptz
  ) THEN RAISE EXCEPTION 'File creation predates its owner'; END IF;

  IF EXISTS (
    SELECT c.id FROM courses c JOIN operational_scope sc ON sc.id=c.id
    JOIN enrollments e ON e.course_id=c.id JOIN users u ON u.id=e.user_id
    WHERE c.price<>0 OR c.status NOT IN ('PUBLISHED','ARCHIVED') OR u.role<>'STUDENT'
       OR e.created_at<c.created_at OR e.created_at<u.created_at
       OR (e.last_lesson_id IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM lesson_progress p WHERE p.enrollment_id=e.id AND p.lesson_id=e.last_lesson_id))
       OR EXISTS (
            SELECT 1 FROM prerequisites p WHERE p.course_id=e.course_id AND NOT EXISTS (
              SELECT 1 FROM enrollments prior JOIN certificates cert ON cert.enrollment_id=prior.id
              WHERE prior.course_id=p.required_course_id AND prior.user_id=e.user_id AND prior.status='COMPLETED'
                AND cert.issued_at<e.created_at))
       OR (SELECT count(*) FROM enrollment_items ei WHERE ei.enrollment_id=e.id) <> 9
  ) THEN RAISE EXCEPTION 'Invalid enrollment or prerequisite chronology'; END IF;

  IF EXISTS (
    SELECT 1 FROM enrollment_items ei JOIN enrollments e ON e.id=ei.enrollment_id
    JOIN operational_scope sc ON sc.id=e.course_id
    LEFT JOIN lessons l ON l.id=ei.item_id AND ei.kind='LESSON'
    LEFT JOIN modules m ON m.id=l.module_id
    LEFT JOIN assessments a ON a.id=ei.item_id AND ei.kind='ASSESSMENT'
    LEFT JOIN assignments s ON s.id=ei.item_id AND ei.kind='ASSIGNMENT'
    WHERE coalesce(m.course_id,a.course_id,s.course_id) IS DISTINCT FROM e.course_id
       OR coalesce(l.required,a.required,s.required) IS DISTINCT FROM ei.required
  ) OR EXISTS (
    SELECT 1 FROM lesson_progress p JOIN enrollments e ON e.id=p.enrollment_id
    JOIN operational_scope sc ON sc.id=e.course_id
    WHERE p.completed_at::timestamptz < e.created_at::timestamptz OR p.completed_at::timestamptz > now()
       OR NOT EXISTS (SELECT 1 FROM enrollment_items ei WHERE ei.enrollment_id=e.id
                      AND ei.kind='LESSON' AND ei.item_id=p.lesson_id)
  ) THEN RAISE EXCEPTION 'Invalid enrollment snapshot or progress'; END IF;

  IF EXISTS (
    SELECT 1 FROM attempts t JOIN assessments a ON a.id=t.assessment_id
    JOIN operational_scope sc ON sc.id=a.course_id
    LEFT JOIN enrollments e ON e.course_id=a.course_id AND e.user_id=t.user_id
    WHERE e.id IS NULL OR t.started_at::timestamptz < e.created_at::timestamptz
       OR t.number>a.max_attempts OR t.started_at<a.opens_at
       OR (a.closes_at IS NOT NULL AND t.expires_at::timestamptz>a.closes_at::timestamptz)
       OR (t.status <> 'IN_PROGRESS' AND (t.submitted_at::timestamptz<t.started_at::timestamptz
                   OR t.submitted_at::timestamptz>t.expires_at::timestamptz))
       OR (t.status='SUBMITTED') IS DISTINCT FROM (t.score IS NOT NULL)
       OR EXISTS (SELECT 1 FROM jsonb_each(t.answers::jsonb) ans
                  WHERE NOT EXISTS (SELECT 1 FROM jsonb_array_elements(t.snapshot::jsonb) q
                                    WHERE q->>'id'=ans.key))
       OR (t.status='SUBMITTED'
           AND NOT EXISTS (SELECT 1 FROM jsonb_array_elements(t.snapshot::jsonb) q WHERE q->>'type'='SHORT')
           AND t.score IS DISTINCT FROM (
             SELECT round(100 * sum(CASE WHEN t.answers::jsonb -> (q->>'id') = q->'correct'
                                         THEN (q->>'weight')::numeric ELSE 0 END)
                          / sum((q->>'weight')::numeric), 2)
             FROM jsonb_array_elements(t.snapshot::jsonb) q))
  ) THEN RAISE EXCEPTION 'Invalid exam or quiz result'; END IF;

  IF EXISTS (
    SELECT 1 FROM submissions s JOIN assignments a ON a.id=s.assignment_id
    JOIN operational_scope sc ON sc.id=a.course_id JOIN courses c ON c.id=sc.id
    LEFT JOIN enrollments e ON e.course_id=a.course_id AND e.user_id=s.user_id
    LEFT JOIN files f ON f.id=s.file_id
    WHERE e.id IS NULL OR s.submitted_at::timestamptz<e.created_at::timestamptz
       OR (a.format IN ('TEXT','BOTH') AND s.content='')
       OR (a.format IN ('FILE','BOTH') AND (f.id IS NULL OR f.owner_id<>s.user_id OR f.course_id<>a.course_id))
       OR s.late IS DISTINCT FROM (a.due_at IS NOT NULL AND s.submitted_at::timestamptz>a.due_at::timestamptz)
       OR (s.late AND NOT a.allow_late)
       OR (s.status='GRADED' AND (s.score IS NULL OR NOT s.published OR s.graded_by<>c.instructor_id))
       OR (s.status<>'GRADED' AND (s.score IS NOT NULL OR s.published))
  ) OR EXISTS (
    SELECT 1 FROM submission_versions v JOIN submissions s ON s.id=v.submission_id
    JOIN assignments a ON a.id=s.assignment_id JOIN operational_scope sc ON sc.id=a.course_id
    WHERE v.snapshot::jsonb->>'id'<>s.id
       OR (v.snapshot::jsonb->>'submitted_at')::timestamptz >= v.created_at::timestamptz
  ) THEN RAISE EXCEPTION 'Invalid assignment submission or revision'; END IF;

  IF EXISTS (
    WITH grades AS (
      SELECT e.id, e.passing_score, e.status, c.id AS certificate_id,
        count(*) FILTER (WHERE items.required AND items.score IS NULL) AS missing,
        count(*) FILTER (WHERE items.required AND items.score < items.minimum) AS failed,
        sum(items.score*items.weight) FILTER (WHERE items.weight > 0)
          / nullif(sum(items.weight) FILTER (WHERE items.weight > 0),0) AS final_score
      FROM enrollments e JOIN operational_scope sc ON sc.id=e.course_id
      LEFT JOIN certificates c ON c.enrollment_id=e.id
      CROSS JOIN LATERAL (
        SELECT ei.required, 0::numeric AS minimum, 0::numeric AS weight,
          CASE WHEN p.lesson_id IS NOT NULL THEN 100::numeric END AS score
        FROM enrollment_items ei LEFT JOIN lesson_progress p ON p.enrollment_id=e.id AND p.lesson_id=ei.item_id
        WHERE ei.enrollment_id=e.id AND ei.kind='LESSON'
        UNION ALL
        SELECT a.required, a.min_score, a.weight,
               (SELECT max(t.score) FROM attempts t
                WHERE t.assessment_id=a.id AND t.user_id=e.user_id AND t.status='SUBMITTED')
        FROM assessments a WHERE a.course_id=e.course_id
        UNION ALL
        SELECT a.required, a.min_score, a.weight,
               (SELECT s.score FROM submissions s
                WHERE s.assignment_id=a.id AND s.user_id=e.user_id AND s.published AND s.status='GRADED')
        FROM assignments a WHERE a.course_id=e.course_id
      ) items
      GROUP BY e.id, c.id
    )
    SELECT 1 FROM grades
    WHERE (status='COMPLETED') IS DISTINCT FROM (certificate_id IS NOT NULL)
       OR ((status='COMPLETED') IS DISTINCT FROM (missing=0 AND failed=0 AND coalesce(final_score>=passing_score,false))
          AND status IN ('ACTIVE','COMPLETED'))
  ) THEN RAISE EXCEPTION 'Certificate, course progress, or weighted score is inconsistent'; END IF;
END
$check$;
