CREATE TABLE personal_document (
 item_id BIGINT PRIMARY KEY REFERENCES personal_item(id) ON DELETE CASCADE,
 data_enc TEXT NOT NULL,
 file_size BIGINT NOT NULL,
 media_type VARCHAR(100) NOT NULL
);
