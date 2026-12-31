-- Adresse du client au moment de la commande, necessaire aux e-mails de suivi.
ALTER TABLE orders ADD COLUMN customer_email VARCHAR(254);
