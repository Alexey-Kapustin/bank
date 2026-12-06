CREATE TABLE IF NOT EXISTS payments (
    id uuid PRIMARY KEY, owner_id text NOT NULL, source uuid NOT NULL, target uuid NOT NULL,
    amount bigint NOT NULL, status text NOT NULL, created_at timestamptz NOT NULL DEFAULT now()
);
