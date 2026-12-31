package ma.nexmart.inventory.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.nexmart.chassis.web.NotFoundException;
import ma.nexmart.inventory.application.VendorStockService;
import ma.nexmart.inventory.domain.StockRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stock-items/{productId}")
class StockItemController {

  private final StockRepository stock;
  private final VendorStockService vendorStock;

  StockItemController(StockRepository stock, VendorStockService vendorStock) {
    this.stock = stock;
    this.vendorStock = vendorStock;
  }

  @GetMapping
  StockItemResponse get(@PathVariable Long productId) {
    return stock
        .findByProductId(productId)
        .map(item -> new StockItemResponse(item.getProductId(), item.available()))
        .orElseThrow(() -> new NotFoundException("Aucun stock pour le produit " + productId));
  }

  @PutMapping
  @PreAuthorize("hasRole('VENDOR')")
  StockItemResponse setOnHand(
      @PathVariable Long productId,
      @Valid @RequestBody OnHandRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    vendorStock.setOnHand(jwt.getSubject(), productId, request.onHand());
    return get(productId);
  }

  @PostMapping("/adjustments")
  @PreAuthorize("hasRole('VENDOR')")
  StockItemResponse adjust(
      @PathVariable Long productId,
      @Valid @RequestBody AdjustmentRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    vendorStock.adjust(jwt.getSubject(), productId, request.delta(), request.reason());
    return get(productId);
  }

  record StockItemResponse(Long productId, int available) {}

  record OnHandRequest(@NotNull @Min(0) @Max(1_000_000) Integer onHand) {}

  record AdjustmentRequest(
      @NotNull @Min(-1_000_000) @Max(1_000_000) Integer delta,
      @NotBlank @Size(max = 200) String reason) {}
}
