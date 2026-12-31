package ma.nexmart.catalog.domain;

import java.math.BigDecimal;

/** Ce que le vendeur peut modifier sur un produit. */
public record ProductDetails(
    Long categoryId, String name, String description, String imageUrl, BigDecimal price) {}
