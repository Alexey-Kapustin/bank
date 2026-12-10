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

CREATE TABLE cards (
    id uuid PRIMARY KEY, customer_id text NOT NULL, account uuid NOT NULL, last_four text NOT NULL,
    blocked boolean NOT NULL DEFAULT false, purchase_limit numeric(19,2) NOT NULL
);
CREATE TABLE purchases (
    id uuid PRIMARY KEY, card uuid NOT NULL REFERENCES cards, amount numeric(19,2) NOT NULL, status text NOT NULL
);
