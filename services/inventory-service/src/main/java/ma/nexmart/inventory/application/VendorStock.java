package ma.nexmart.inventory.application;

/** Modifications du stock physique par son vendeur. Même principe : une requête, 1 si réussie. */
public interface VendorStock {

  /** Sans effet si la ligne existe déjà : l'événement ProductCreated peut arriver deux fois. */
  int createIfAbsent(Long productId, Long vendorId, String ownerId);

  boolean existsByProductIdAndOwnerId(Long productId, String ownerId);

  /** Refuse de descendre sous la quantité déjà réservée par des commandes. */
  int setOnHand(Long productId, String ownerId, int onHand);

  int adjustOnHand(Long productId, String ownerId, int delta);
}
