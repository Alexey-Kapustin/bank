CREATE TABLE notices (
    operation uuid PRIMARY KEY, customer_id text NOT NULL, kind text NOT NULL, amount numeric(19,2) NOT NULL, status text NOT NULL,
    read_at timestamptz, created_at timestamptz NOT NULL DEFAULT now()
);
