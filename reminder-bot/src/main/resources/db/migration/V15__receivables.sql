ALTER TABLE personal_debt ADD COLUMN receivable BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX debt_direction ON personal_debt(user_id,receivable,closed);
