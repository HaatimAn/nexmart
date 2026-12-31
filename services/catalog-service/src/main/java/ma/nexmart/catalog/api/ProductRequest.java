package ma.nexmart.catalog.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import ma.nexmart.catalog.domain.ProductDetails;

record ProductRequest(
    @NotNull Long categoryId,
    @NotBlank @Size(max = 160) String name,
    @NotNull @Size(max = 2000) String description,
    @Size(max = 500) @Pattern(regexp = "https://.+") String imageUrl,
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price) {

  ProductDetails toDetails() {
    return new ProductDetails(categoryId, name, description, imageUrl, price);
  }
}
