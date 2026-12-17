-- V4: đăng nhập web dashboard. Chỉ lưu MÃ BĂM của token, không lưu token gốc.

-- Link đăng nhập dùng 1 lần, bot gửi qua chat (/dangnhap)
CREATE TABLE web_login (
    token_hash VARCHAR(64) PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES app_user(id),
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Phiên đăng nhập của trình duyệt
CREATE TABLE web_session (
    token_hash   VARCHAR(64) PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES app_user(id),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_web_session_user ON web_session (user_id);
