package ma.nexmart.catalog.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import ma.nexmart.catalog.domain.Product;

record ProductResponse(
    Long id,
    Long vendorId,
    Long categoryId,
    String name,
    String description,
    String imageUrl,
    Money price) {

  record Money(
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount, String currency) {}

  static ProductResponse from(Product product) {
    return new ProductResponse(
        product.getId(),
        product.getVendorId(),
        product.getCategoryId(),
        product.getName(),
        product.getDescription(),
        product.getImageUrl(),
        new Money(product.getPrice(), "MAD"));
  }
}
