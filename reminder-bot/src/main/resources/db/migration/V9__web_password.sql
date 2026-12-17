CREATE TABLE web_password (
    user_id BIGINT PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    login_name VARCHAR(40) UNIQUE NOT NULL,
    password_hash VARCHAR(256) NOT NULL
);
ALTER TABLE web_session ADD COLUMN remember_device BOOLEAN NOT NULL DEFAULT FALSE;
