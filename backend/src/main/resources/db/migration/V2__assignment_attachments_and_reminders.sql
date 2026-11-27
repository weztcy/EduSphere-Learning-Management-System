ALTER TABLE assignments ADD COLUMN attachment_id varchar(36) REFERENCES files(id);
CREATE TABLE sent_reminders(user_id varchar(36) NOT NULL REFERENCES users(id),item_id varchar(36) NOT NULL,PRIMARY KEY(user_id,item_id));
