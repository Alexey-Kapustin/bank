CREATE TABLE outbox (
    id uuid PRIMARY KEY,
    topic text NOT NULL,
    message_key uuid NOT NULL,
    payload text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    published_at timestamptz
);
CREATE INDEX outbox_pending ON outbox (created_at, id) WHERE published_at IS NULL;
CREATE TABLE inbox (id uuid PRIMARY KEY);
CREATE TABLE request_keys (
    customer_id text NOT NULL,
    request_key uuid NOT NULL,
    fingerprint text NOT NULL,
    resource_id uuid NOT NULL,
    PRIMARY KEY (customer_id, request_key)
);

CREATE TABLE accounts (id uuid PRIMARY KEY, customer_id text NOT NULL, balance numeric(19,2) NOT NULL DEFAULT 0, reserved numeric(19,2) NOT NULL DEFAULT 0);
INSERT INTO accounts(id,customer_id,balance) VALUES ('00000000-0000-0000-0000-000000000001','system',0);
CREATE TABLE welcome_grants (customer_id text PRIMARY KEY);
CREATE TABLE entries (
    operation uuid NOT NULL, account uuid NOT NULL REFERENCES accounts, delta numeric(19,2) NOT NULL,
    kind text NOT NULL, created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(operation,account)
);
CREATE INDEX account_history ON entries(account,created_at);

CREATE TABLE holds (product uuid PRIMARY KEY, account uuid NOT NULL REFERENCES accounts, amount numeric(19,2) NOT NULL);
