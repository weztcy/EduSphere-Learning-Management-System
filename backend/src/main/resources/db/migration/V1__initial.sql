CREATE TABLE users (
 id varchar(36) PRIMARY KEY, name varchar(120) NOT NULL, email varchar(254) NOT NULL UNIQUE,
 password varchar(100) NOT NULL, role varchar(16) NOT NULL CHECK(role IN ('ADMIN','INSTRUCTOR','STUDENT')),
 status varchar(16) NOT NULL DEFAULT 'ACTIVE' CHECK(status IN ('ACTIVE','INACTIVE','BLOCKED')),
 bio text NOT NULL DEFAULT '', verified boolean NOT NULL DEFAULT false, created_at text NOT NULL, last_active text
);
CREATE TABLE sessions (token varchar(64) PRIMARY KEY,user_id varchar(36) NOT NULL REFERENCES users(id),expires_at text NOT NULL);
CREATE TABLE account_tokens (token varchar(64) PRIMARY KEY,user_id varchar(36) NOT NULL REFERENCES users(id),kind varchar(16) NOT NULL,expires_at text NOT NULL);
CREATE TABLE categories(id varchar(36) PRIMARY KEY,name varchar(100) NOT NULL UNIQUE,archived boolean NOT NULL DEFAULT false);
CREATE TABLE courses (
 id varchar(36) PRIMARY KEY, instructor_id varchar(36) NOT NULL REFERENCES users(id),category_id varchar(36) NOT NULL REFERENCES categories(id),
 title varchar(200) NOT NULL, summary text NOT NULL DEFAULT '',description text NOT NULL DEFAULT '',objectives text NOT NULL DEFAULT '',
 level varchar(30) NOT NULL DEFAULT 'Pemula',language varchar(40) NOT NULL DEFAULT 'Bahasa Indonesia',duration integer NOT NULL DEFAULT 60 CHECK(duration>0),
 price bigint NOT NULL DEFAULT 0 CHECK(price>=0),status varchar(20) NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','PENDING_REVIEW','PUBLISHED','REJECTED','ARCHIVED')),
 min_score numeric NOT NULL DEFAULT 70 CHECK(min_score BETWEEN 0 AND 100),sequential boolean NOT NULL DEFAULT false,
 review_note text NOT NULL DEFAULT '',thumbnail_id varchar(36),created_at text NOT NULL,updated_at text NOT NULL
);
CREATE TABLE prerequisites(course_id varchar(36) REFERENCES courses(id),required_course_id varchar(36) REFERENCES courses(id),PRIMARY KEY(course_id,required_course_id),CHECK(course_id<>required_course_id));
CREATE TABLE modules(id varchar(36) PRIMARY KEY,course_id varchar(36) NOT NULL REFERENCES courses(id),title varchar(200) NOT NULL,position integer NOT NULL DEFAULT 0,archived boolean NOT NULL DEFAULT false);
CREATE TABLE lessons (
 id varchar(36) PRIMARY KEY,module_id varchar(36) NOT NULL REFERENCES modules(id),title varchar(200) NOT NULL,
 content text NOT NULL DEFAULT '',kind varchar(20) NOT NULL DEFAULT 'TEXT' CHECK(kind IN ('TEXT','VIDEO','DOCUMENT','PRESENTATION','LINK')),
 url text NOT NULL DEFAULT '',file_id varchar(36),duration integer NOT NULL DEFAULT 10 CHECK(duration>0),required boolean NOT NULL DEFAULT true,
 downloadable boolean NOT NULL DEFAULT true,position integer NOT NULL DEFAULT 0,archived boolean NOT NULL DEFAULT false
);
CREATE TABLE enrollments(id varchar(36) PRIMARY KEY,user_id varchar(36) NOT NULL REFERENCES users(id),course_id varchar(36) NOT NULL REFERENCES courses(id),status varchar(16) NOT NULL CHECK(status IN ('PENDING','ACTIVE','COMPLETED','SUSPENDED','CANCELLED')),created_at text NOT NULL,last_lesson_id varchar(36),UNIQUE(user_id,course_id));
CREATE TABLE lesson_progress(enrollment_id varchar(36) NOT NULL REFERENCES enrollments(id),lesson_id varchar(36) NOT NULL REFERENCES lessons(id),completed_at text NOT NULL,PRIMARY KEY(enrollment_id,lesson_id));
CREATE TABLE enrollment_items(enrollment_id varchar(36) NOT NULL REFERENCES enrollments(id),kind varchar(16) NOT NULL,item_id varchar(36) NOT NULL,required boolean NOT NULL,PRIMARY KEY(enrollment_id,kind,item_id));
CREATE TABLE assessments (
 id varchar(36) PRIMARY KEY,course_id varchar(36) NOT NULL REFERENCES courses(id),title varchar(200) NOT NULL,instructions text NOT NULL DEFAULT '',kind varchar(10) NOT NULL CHECK(kind IN ('QUIZ','EXAM')),
 duration integer NOT NULL DEFAULT 20 CHECK(duration BETWEEN 1 AND 240),max_attempts integer NOT NULL DEFAULT 3 CHECK(max_attempts BETWEEN 1 AND 100),min_score numeric NOT NULL DEFAULT 70 CHECK(min_score BETWEEN 0 AND 100),
 required boolean NOT NULL DEFAULT true,weight numeric NOT NULL DEFAULT 50 CHECK(weight BETWEEN 0 AND 100),opens_at text,closes_at text,
 randomize boolean NOT NULL DEFAULT false,reveal varchar(10) NOT NULL DEFAULT 'IMMEDIATE' CHECK(reveal IN ('IMMEDIATE','AFTER_END','NEVER')),questions text NOT NULL,archived boolean NOT NULL DEFAULT false
);
CREATE TABLE attempts (
 id varchar(36) PRIMARY KEY,assessment_id varchar(36) NOT NULL REFERENCES assessments(id),user_id varchar(36) NOT NULL REFERENCES users(id),number integer NOT NULL,
 started_at text NOT NULL,expires_at text NOT NULL,submitted_at text,status varchar(16) NOT NULL DEFAULT 'IN_PROGRESS' CHECK(status IN ('IN_PROGRESS','SUBMITTED','NEEDS_REVIEW')),
 snapshot text NOT NULL,answers text NOT NULL DEFAULT '{}',score numeric CHECK(score BETWEEN 0 AND 100),feedback text NOT NULL DEFAULT '',UNIQUE(assessment_id,user_id,number)
);
CREATE TABLE assignments (
 id varchar(36) PRIMARY KEY,course_id varchar(36) NOT NULL REFERENCES courses(id),title varchar(200) NOT NULL,instructions text NOT NULL,
 due_at text,allow_late boolean NOT NULL DEFAULT false,penalty numeric NOT NULL DEFAULT 0 CHECK(penalty BETWEEN 0 AND 100),
 format varchar(10) NOT NULL DEFAULT 'BOTH' CHECK(format IN ('TEXT','FILE','BOTH')),required boolean NOT NULL DEFAULT true,weight numeric NOT NULL DEFAULT 50 CHECK(weight BETWEEN 0 AND 100),
 min_score numeric NOT NULL DEFAULT 70 CHECK(min_score BETWEEN 0 AND 100),max_size bigint NOT NULL DEFAULT 10485760 CHECK(max_size BETWEEN 1 AND 52428800),extensions text NOT NULL DEFAULT 'pdf,docx,pptx,txt,zip',archived boolean NOT NULL DEFAULT false
);
CREATE TABLE submissions (
 id varchar(36) PRIMARY KEY,assignment_id varchar(36) NOT NULL REFERENCES assignments(id),user_id varchar(36) NOT NULL REFERENCES users(id),
 content text NOT NULL DEFAULT '',file_id varchar(36),submitted_at text NOT NULL,status varchar(20) NOT NULL,late boolean NOT NULL DEFAULT false,
 score numeric CHECK(score BETWEEN 0 AND 100),feedback text NOT NULL DEFAULT '',graded_by varchar(36) REFERENCES users(id),published boolean NOT NULL DEFAULT false,UNIQUE(assignment_id,user_id)
);
CREATE TABLE submission_versions(id varchar(36) PRIMARY KEY,submission_id varchar(36) NOT NULL REFERENCES submissions(id),snapshot text NOT NULL,created_at text NOT NULL);
CREATE TABLE files (
 id varchar(36) PRIMARY KEY,owner_id varchar(36) NOT NULL REFERENCES users(id),course_id varchar(36) NOT NULL REFERENCES courses(id),name varchar(255) NOT NULL,
 mime varchar(150) NOT NULL,size bigint NOT NULL,extension varchar(10) NOT NULL,created_at text NOT NULL
);
ALTER TABLE lessons ADD CONSTRAINT lesson_file_fk FOREIGN KEY(file_id) REFERENCES files(id);
ALTER TABLE courses ADD CONSTRAINT thumbnail_file_fk FOREIGN KEY(thumbnail_id) REFERENCES files(id);
ALTER TABLE submissions ADD CONSTRAINT submission_file_fk FOREIGN KEY(file_id) REFERENCES files(id);
CREATE TABLE threads(id varchar(36) PRIMARY KEY,course_id varchar(36) NOT NULL REFERENCES courses(id),user_id varchar(36) NOT NULL REFERENCES users(id),title varchar(200) NOT NULL,content text NOT NULL,pinned boolean NOT NULL DEFAULT false,locked boolean NOT NULL DEFAULT false,hidden boolean NOT NULL DEFAULT false,created_at text NOT NULL);
CREATE TABLE posts(id varchar(36) PRIMARY KEY,thread_id varchar(36) NOT NULL REFERENCES threads(id),user_id varchar(36) NOT NULL REFERENCES users(id),content text NOT NULL,hidden boolean NOT NULL DEFAULT false,created_at text NOT NULL);
CREATE TABLE content_reports(id varchar(36) PRIMARY KEY,user_id varchar(36) NOT NULL REFERENCES users(id),thread_id varchar(36) NOT NULL REFERENCES threads(id),reason text NOT NULL,status varchar(12) NOT NULL DEFAULT 'OPEN',created_at text NOT NULL);
CREATE TABLE certificates(id varchar(36) PRIMARY KEY,enrollment_id varchar(36) NOT NULL UNIQUE REFERENCES enrollments(id),code varchar(40) NOT NULL UNIQUE,student_name varchar(120) NOT NULL,course_title varchar(200) NOT NULL,instructor_name varchar(120) NOT NULL,issued_at text NOT NULL,status varchar(10) NOT NULL DEFAULT 'VALID' CHECK(status IN ('VALID','REVOKED')),reason text NOT NULL DEFAULT '');
CREATE TABLE notifications(id varchar(36) PRIMARY KEY,user_id varchar(36) NOT NULL REFERENCES users(id),message text NOT NULL,link text NOT NULL,is_read boolean NOT NULL DEFAULT false,created_at text NOT NULL);
CREATE TABLE audit_log(id varchar(36) PRIMARY KEY,actor_id varchar(36) REFERENCES users(id),action varchar(80) NOT NULL,object_id varchar(36),detail text NOT NULL,created_at text NOT NULL);
CREATE TABLE settings(key varchar(80) PRIMARY KEY,value text NOT NULL);
INSERT INTO settings VALUES('require_review','true');
CREATE INDEX course_catalog_idx ON courses(status,category_id,created_at);
CREATE INDEX enrollment_user_idx ON enrollments(user_id,status);
CREATE INDEX notification_user_idx ON notifications(user_id,created_at);
CREATE INDEX attempt_expiry_idx ON attempts(status,expires_at);
CREATE INDEX audit_time_idx ON audit_log(created_at);
CREATE INDEX lesson_module_idx ON lessons(module_id,position);
CREATE INDEX module_course_idx ON modules(course_id,position);
