BEGIN;

-- Таблица счетов пользователей (accounts)
CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    balance BIGINT NOT NULL DEFAULT 0
);

COMMIT;