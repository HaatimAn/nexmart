-- Aucun numero de carte ici, ni meme le jeton (RG-09).
CREATE TABLE payments (
    id            UUID PRIMARY KEY,
    order_id      UUID          NOT NULL UNIQUE, -- un seul paiement par commande, garanti en base
    amount        NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    status        VARCHAR(16)   NOT NULL,
    psp_reference VARCHAR(80),
    created_at    TIMESTAMPTZ   NOT NULL
);
