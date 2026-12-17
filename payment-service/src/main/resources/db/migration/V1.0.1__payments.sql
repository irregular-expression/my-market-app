CREATE TABLE payments (
    id          BIGSERIAL PRIMARY KEY,
    attempt_id  UUID NOT NULL,
    account_id  BIGINT NOT NULL,
    sum         BIGINT NOT NULL,
    status      VARCHAR(16) NOT NULL,      -- PENDING / SUCCESS / ERROR
    message     VARCHAR(255),
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_payments_attempt UNIQUE (attempt_id)
);
