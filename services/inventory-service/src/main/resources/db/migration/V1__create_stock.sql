CREATE TABLE stock_items (
    product_id BIGINT PRIMARY KEY,
    vendor_id  BIGINT      NOT NULL,
    on_hand    INTEGER     NOT NULL CHECK (on_hand >= 0),
    reserved   INTEGER     NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Dernier rempart contre la survente (RG-01), meme si le code Java se trompe.
    CONSTRAINT reserved_within_stock CHECK (reserved <= on_hand)
);

CREATE TABLE reservations (
    id         UUID PRIMARY KEY,
    order_id   UUID        NOT NULL,
    product_id BIGINT      NOT NULL REFERENCES stock_items (product_id),
    quantity   INTEGER     NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    status     VARCHAR(16) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT one_reservation_per_line UNIQUE (order_id, product_id)
);
CREATE INDEX idx_reservations_expiry ON reservations (status, expires_at);
