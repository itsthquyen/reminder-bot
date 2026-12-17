ALTER TABLE reminder ADD COLUMN debt_id BIGINT REFERENCES personal_debt(id);
CREATE INDEX reminder_debt ON reminder(user_id,debt_id);
CREATE TABLE conversation_focus (
    account_id BIGINT NOT NULL REFERENCES channel_account(id) ON DELETE CASCADE,
    workspace_id BIGINT NOT NULL,
    payload_enc TEXT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY(account_id,workspace_id)
);
