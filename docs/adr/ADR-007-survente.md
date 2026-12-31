# ADR-007 : Empêcher la survente par une mise à jour conditionnelle

Statut : proposé · Date : 2026-12-27

## Contexte
RG-01 : le stock disponible n'est jamais négatif, même avec 500 demandes simultanées sur le même produit.

## Options étudiées
1. **Verrou optimiste (`@Version`)** : beaucoup de conflits et de nouveaux essais en vente flash.
2. **`SELECT ... FOR UPDATE`** : correct, mais deux requêtes et des attentes plus longues.
3. **`UPDATE ... WHERE on_hand - reserved >= quantité`** : vérifie et modifie en une seule requête atomique.

## Décision
Option 3, avec une contrainte `CHECK (reserved <= on_hand)` en dernier rempart.

## Conséquences
- \+ Preuve : `FlashSaleIT`, 500 commandes pour 100 unités.
- Commande de plusieurs produits : lignes triées par produit pour éviter l'interblocage. S'il manque une ligne, on rend les précédentes dans la même transaction.
- Écart avec le dossier (10.5) : il annule la transaction puis en ouvre une seconde (`REQUIRES_NEW`) pour répondre. Cela demande deux connexions SQL par message et peut épuiser le pool. Ici, une seule transaction suffit.
