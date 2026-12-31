package ma.nexmart.catalog.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;
import ma.nexmart.catalog.domain.Product;
import ma.nexmart.catalog.domain.ProductRepository;
import ma.nexmart.catalog.domain.ProductStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Réservé aux autres services : la passerelle ne route jamais /internal. */
@RestController
@RequestMapping("/internal/v1/products")
@PreAuthorize("hasRole('INTERNAL')")
class InternalPriceController {

  private final ProductRepository products;

  InternalPriceController(ProductRepository products) {
    this.products = products;
  }

  /** Un produit inconnu ou archivé est simplement absent de la réponse. */
  @GetMapping("/prices")
  List<PriceResponse> prices(@RequestParam List<Long> ids) {
    return products.findByIdInAndStatus(ids, ProductStatus.ACTIVE).stream()
        .map(PriceResponse::from)
        .toList();
  }

  record PriceResponse(Long productId, Long vendorId, String name, Money price) {
    static PriceResponse from(Product product) {
      return new PriceResponse(
          product.getId(),
          product.getVendorId(),
          product.getName(),
          new Money(product.getPrice(), "MAD"));
    }
  }

  record Money(
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount, String currency) {}
}
