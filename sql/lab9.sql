BEGIN;
ALTER TABLE users
ADD COLUMN IF NOT EXISTS username VARCHAR(100);
ALTER TABLE users
ADD COLUMN IF NOT EXISTS password VARCHAR(255);
UPDATE users
SET username=LOWER(first_name || '.' || last_name || '.' || id)
WHERE username IS NULL;
UPDATE users
SET password='1234'
WHERE password IS NULL;
ALTER TABLE users
    ADD CONSTRAINT uq_users_username UNIQUE (username);
CREATE TABLE IF NOT EXISTS messages (
                                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        from_id BIGINT NOT NULL,
                                        text TEXT NOT NULL,
                                        date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        reply_to BIGINT,

                                        CONSTRAINT fk_message_sender
                                        FOREIGN KEY (from_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_message_reply
    FOREIGN KEY (reply_to)
    REFERENCES messages(id)
    ON DELETE SET NULL,

    CONSTRAINT ck_message_text
    CHECK (LENGTH(TRIM(text)) > 0)
    );

CREATE TABLE IF NOT EXISTS message_recipients (
                                                  message_id BIGINT NOT NULL,
                                                  to_id BIGINT NOT NULL,

                                                  CONSTRAINT pk_message_recipients
                                                  PRIMARY KEY (message_id, to_id),

    CONSTRAINT fk_recipient_message
    FOREIGN KEY (message_id)
    REFERENCES messages(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_recipient_user
    FOREIGN KEY (to_id)
    REFERENCES users(id)
    ON DELETE CASCADE
    );

CREATE INDEX IF NOT EXISTS idx_messages_sender
    ON messages(from_id);

CREATE INDEX IF NOT EXISTS idx_message_recipients_user
    ON message_recipients(to_id);

COMMIT;

ALTER TABLE message_recipients
    ADD COLUMN IF NOT EXISTS is_read BOOLEAN
    NOT NULL DEFAULT FALSE;