CREATE INDEX personal_event_log ON personal_event(item_id,event_day);
ALTER TABLE personal_item ADD COLUMN created_on DATE NOT NULL DEFAULT CURRENT_DATE;
