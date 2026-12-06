CREATE TABLE IF NOT EXISTS contracts (
    id uuid PRIMARY KEY, owner_id text NOT NULL, account uuid NOT NULL, principal bigint NOT NULL,
    interest bigint NOT NULL, due_on date NOT NULL, status text NOT NULL, last_error text,
    created_at timestamptz NOT NULL DEFAULT now()
);
