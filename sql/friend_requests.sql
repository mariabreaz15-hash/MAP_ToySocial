CREATE TABLE IF NOT EXISTS friend_requests(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_id BIGINT NOT NULL,
    to_id BIGINT NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_request_from
    FOREIGN KEY (from_id)
    REFERENCES users(id)
    ON DELETE CASCADE,
    CONSTRAINT fk_requests_to
    FOREIGN KEY(to_id)
    ON DELETE CASCADE,
    CONSTRAINT chk_request_status
    CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    CONSTRAINT chk_request_users
    CHECK(from_id<>to_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_pending_request
ON friends_request(
    LEAST(from_id,to_id),
    GREATEST(from_id,to_id)
    )
WHERE status='PENDING';