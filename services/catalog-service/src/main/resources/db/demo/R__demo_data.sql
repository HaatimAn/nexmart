-- Donnees fictives, chargees seulement avec le profil "demo".
-- keycloak_id : identifiants de vendeur1 et vendeur2 dans infra/keycloak/realm-nexmart.json
INSERT INTO vendors (id, keycloak_id, shop_name, status) VALUES
    (1, '00000000-0000-4000-8000-000000000011', 'Atelier Atlas', 'ACTIVE'),
    (2, '00000000-0000-4000-8000-000000000012', 'Cuivre et Cuir', 'ACTIVE')
ON CONFLICT DO NOTHING;
INSERT INTO categories (id, slug, name) VALUES
    (1, 'maison', 'Maison'),
    (2, 'mode', 'Mode')
ON CONFLICT DO NOTHING;
INSERT INTO categories (id, slug, name, parent_id) VALUES (3, 'tapis', 'Tapis', 1)
ON CONFLICT DO NOTHING;
INSERT INTO products (id, vendor_id, category_id, name, description, price, status) VALUES
    (1, 1, 3, 'Tapis berbère 120x80', 'Laine tissée à la main', 1200.00, 'ACTIVE'),
    (2, 1, 1, 'Théière en argent', 'Pour six verres', 150.50, 'ACTIVE'),
    (3, 2, 2, 'Babouches en cuir', 'Cuir naturel', 220.00, 'ACTIVE'),
    (42, 2, 1, 'Lanterne en cuivre (vente flash)', 'Série limitée', 99.00, 'ACTIVE')
ON CONFLICT (id) DO UPDATE SET category_id = EXCLUDED.category_id;
SELECT setval(pg_get_serial_sequence('vendors', 'id'), (SELECT max(id) FROM vendors));
SELECT setval(pg_get_serial_sequence('categories', 'id'), (SELECT max(id) FROM categories));
SELECT setval(pg_get_serial_sequence('products', 'id'), (SELECT max(id) FROM products));
