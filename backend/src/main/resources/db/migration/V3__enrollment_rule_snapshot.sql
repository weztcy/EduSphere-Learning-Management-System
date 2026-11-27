ALTER TABLE enrollments ADD COLUMN passing_score numeric NOT NULL DEFAULT 70 CHECK(passing_score BETWEEN 0 AND 100);
ALTER TABLE enrollments ADD COLUMN sequential boolean NOT NULL DEFAULT false;
UPDATE enrollments e SET passing_score=c.min_score,sequential=c.sequential FROM courses c WHERE e.course_id=c.id;
