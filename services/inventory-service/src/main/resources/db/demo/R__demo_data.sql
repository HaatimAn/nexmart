-- Donnees fictives, chargees seulement avec le profil "demo".
INSERT INTO stock_items (product_id, vendor_id, owner_id, on_hand) VALUES
    (1, 1, '00000000-0000-4000-8000-000000000011', 3),
    (2, 1, '00000000-0000-4000-8000-000000000011', 10),
    (3, 2, '00000000-0000-4000-8000-000000000012', 0),
    (42, 2, '00000000-0000-4000-8000-000000000012', 100)
ON CONFLICT (product_id) DO UPDATE SET owner_id = EXCLUDED.owner_id;
