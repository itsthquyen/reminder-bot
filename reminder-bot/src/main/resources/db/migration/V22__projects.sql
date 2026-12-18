ALTER TABLE personal_item ADD COLUMN parent_id BIGINT REFERENCES personal_item(id);
ALTER TABLE personal_item ADD COLUMN stage VARCHAR(20) DEFAULT 'TODO' NOT NULL;
ALTER TABLE personal_item ADD COLUMN priority INT DEFAULT 2 NOT NULL;
ALTER TABLE personal_item ADD COLUMN blocked_by BIGINT REFERENCES personal_item(id);
CREATE INDEX personal_children ON personal_item(user_id,parent_id);
