-- Theo dõi thuốc: đơn vị, uống tới hết, cách ngày
ALTER TABLE medicine ADD COLUMN unit VARCHAR(20) DEFAULT 'viên' NOT NULL;
ALTER TABLE medicine ADD COLUMN until_empty BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE medicine ADD COLUMN every_days INT DEFAULT 1 NOT NULL;
CREATE INDEX idx_medicine_reminder ON medicine(reminder_id);
CREATE INDEX idx_medicine_dose_status ON medicine_dose_log(medicine_id, status, due_at);
