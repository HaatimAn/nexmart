-- "sub" Keycloak du vendeur, copie de l'evenement ProductCreated. Sans lui, personne ne gere la ligne.
ALTER TABLE stock_items ADD COLUMN owner_id VARCHAR(64);
