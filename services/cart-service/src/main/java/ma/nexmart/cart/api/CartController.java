package ma.nexmart.cart.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import ma.nexmart.cart.application.CartService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** L'adresse dit "me" et jamais un identifiant : on ne peut pas demander le panier d'un autre. */
@RestController
@RequestMapping("/api/v1/carts/me")
@PreAuthorize("hasRole('CUSTOMER')")
class CartController {

  private final CartService carts;

  CartController(CartService carts) {
    this.carts = carts;
  }

  @GetMapping
  CartResponse get(@AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(carts.get(jwt.getSubject()));
  }

  @PutMapping("/items/{productId}")
  CartResponse setQuantity(
      @PathVariable Long productId,
      @Valid @RequestBody QuantityRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(
        carts.setQuantity(jwt.getSubject(), productId, request.quantity()));
  }

  @DeleteMapping("/items/{productId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void remove(@PathVariable Long productId, @AuthenticationPrincipal Jwt jwt) {
    carts.remove(jwt.getSubject(), productId);
  }

  record QuantityRequest(@NotNull @Min(1) @Max(10) Integer quantity) {}

  /** Sans prix : le catalogue les affiche, et la commande les fige. */
  record CartResponse(List<Item> items) {
    record Item(Long productId, int quantity) {}

    static CartResponse from(Map<Long, Integer> cart) {
      return new CartResponse(
          cart.entrySet().stream().map(e -> new Item(e.getKey(), e.getValue())).toList());
    }
  }
}
