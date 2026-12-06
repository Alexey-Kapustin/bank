CREATE TABLE IF NOT EXISTS accounts (id uuid PRIMARY KEY, owner_id text NOT NULL, balance bigint NOT NULL DEFAULT 0, reserved bigint NOT NULL DEFAULT 0);
INSERT INTO accounts(id,owner_id,balance) VALUES ('00000000-0000-0000-0000-000000000001','system',0) ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS welcome_grants (owner_id text PRIMARY KEY);
CREATE TABLE IF NOT EXISTS entries (
    operation uuid NOT NULL, account uuid NOT NULL REFERENCES accounts, delta bigint NOT NULL,
    kind text NOT NULL, created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(operation,account)
);
CREATE INDEX IF NOT EXISTS account_history ON entries(account,created_at);

CREATE TABLE IF NOT EXISTS holds (product uuid PRIMARY KEY, account uuid NOT NULL REFERENCES accounts, amount bigint NOT NULL);
