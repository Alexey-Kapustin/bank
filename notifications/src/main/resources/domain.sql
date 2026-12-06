CREATE TABLE IF NOT EXISTS notices (
    operation uuid PRIMARY KEY, owner_id text NOT NULL, kind text NOT NULL, amount bigint NOT NULL, status text NOT NULL,
    read_at timestamptz, created_at timestamptz NOT NULL DEFAULT now()
);
