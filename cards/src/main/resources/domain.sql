CREATE TABLE IF NOT EXISTS cards (
    id uuid PRIMARY KEY, owner_id text NOT NULL, account uuid NOT NULL, last_four text NOT NULL,
    blocked boolean NOT NULL DEFAULT false, purchase_limit bigint NOT NULL
);
CREATE TABLE IF NOT EXISTS purchases (
    id uuid PRIMARY KEY, card uuid NOT NULL REFERENCES cards, amount bigint NOT NULL, status text NOT NULL
);
