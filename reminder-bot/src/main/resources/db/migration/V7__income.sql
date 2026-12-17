-- Existing entries were all expenses.
ALTER TABLE spending_entry ADD COLUMN is_income BOOLEAN NOT NULL DEFAULT FALSE;
