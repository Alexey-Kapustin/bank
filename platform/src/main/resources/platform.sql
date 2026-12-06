CREATE TABLE IF NOT EXISTS outbox (
    id uuid PRIMARY KEY,
    topic text NOT NULL,
    message_key uuid NOT NULL,
    payload text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    published_at timestamptz
);
CREATE INDEX IF NOT EXISTS outbox_pending ON outbox (created_at, id) WHERE published_at IS NULL;
CREATE TABLE IF NOT EXISTS inbox (id uuid PRIMARY KEY);
CREATE TABLE IF NOT EXISTS request_keys (
    owner_id text NOT NULL,
    request_key uuid NOT NULL,
    fingerprint text NOT NULL,
    resource_id uuid NOT NULL,
    PRIMARY KEY (owner_id, request_key)
);
