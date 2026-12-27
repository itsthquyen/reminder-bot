ALTER TABLE reminder ADD COLUMN duration_minutes INTEGER;
ALTER TABLE reminder ADD COLUMN buffer_minutes INTEGER;
CREATE TABLE planner_board (
    workspace_id BIGINT PRIMARY KEY REFERENCES workspace(id) ON DELETE CASCADE,
    revision BIGINT NOT NULL,
    payload TEXT NOT NULL
);
CREATE TABLE planner_draft (
    account_id BIGINT NOT NULL REFERENCES channel_account(id) ON DELETE CASCADE,
    workspace_id BIGINT NOT NULL REFERENCES workspace(id) ON DELETE CASCADE,
    expires BIGINT NOT NULL,
    payload TEXT NOT NULL,
    PRIMARY KEY (account_id,workspace_id)
);
CREATE TABLE planner_device (
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    device_hash VARCHAR(64) NOT NULL,
    token_hash VARCHAR(64) UNIQUE NOT NULL,
    PRIMARY KEY(user_id,device_hash)
);
CREATE TABLE planner_closed_month (
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    first_day DATE NOT NULL,
    PRIMARY KEY(user_id,first_day)
);
CREATE TABLE planner_break (
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    exception_enc TEXT NOT NULL,
    PRIMARY KEY(user_id,starts_at)
);
