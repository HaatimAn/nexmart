-- Pas d'adresse e-mail ici : l'historique n'en a pas besoin (minimisation, loi 09-08).
CREATE TABLE notifications (
    id          UUID PRIMARY KEY,
    customer_id VARCHAR(64)  NOT NULL,
    order_id    UUID         NOT NULL,
    subject     VARCHAR(120) NOT NULL,
    sent_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_notifications_customer ON notifications (customer_id, sent_at DESC);
