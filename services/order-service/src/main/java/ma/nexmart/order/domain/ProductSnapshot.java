package ma.nexmart.order.domain;

import java.math.BigDecimal;

/** Produit tel qu'il était au moment de la commande : prix et nom sont figés (RG-02). */
public record ProductSnapshot(Long productId, Long vendorId, String name, BigDecimal unitPrice) {}
