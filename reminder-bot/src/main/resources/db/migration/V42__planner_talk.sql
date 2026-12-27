-- Câu hỏi đang dở của menu /plan và bản lưu để hoàn tác. Mỗi loại giữ một bản, tự hết hạn.
CREATE TABLE planner_talk (
    account_id BIGINT NOT NULL REFERENCES channel_account(id) ON DELETE CASCADE,
    workspace_id BIGINT NOT NULL REFERENCES workspace(id) ON DELETE CASCADE,
    kind VARCHAR(10) NOT NULL,
    expires BIGINT NOT NULL,
    payload TEXT NOT NULL,
    PRIMARY KEY (account_id, workspace_id, kind)
);
CREATE INDEX planner_talk_expiry ON planner_talk(expires);
