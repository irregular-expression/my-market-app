CREATE TABLE purchase_attempts (
    id          UUID PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    status      VARCHAR(16) NOT NULL,      -- PENDING / PAID / FAILED
    total_sum   BIGINT NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE attempt_items (
    attempt_id  UUID NOT NULL REFERENCES purchase_attempts(id),
    item_id     BIGINT NOT NULL,
    price       BIGINT NOT NULL,
    count       INT NOT NULL,
    PRIMARY KEY (attempt_id, item_id)
);
