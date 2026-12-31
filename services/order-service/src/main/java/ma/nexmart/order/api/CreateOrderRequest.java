package ma.nexmart.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import ma.nexmart.order.application.PlaceOrderCommand;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.ShippingAddress;

/** Aucun prix ici : le serveur le lit dans le catalogue (RG-02). */
record CreateOrderRequest(
    @NotEmpty @Size(max = 20) List<@NotNull @Valid Line> lines,
    @NotBlank @Pattern(regexp = "tok_[a-z0-9_]{2,40}") String paymentToken,
    @NotNull @Valid Address shippingAddress) {

  record Line(@NotNull Long productId, @Min(1) @Max(10) int quantity) {}

  record Address(
      @NotBlank @Size(max = 120) String fullName,
      @NotBlank @Size(max = 200) String street,
      @NotBlank @Size(max = 80) String city,
      @NotNull @Pattern(regexp = "\\d{5}") String postalCode,
      @NotNull @Pattern(regexp = "\\+212[5-7]\\d{8}") String phone) {}

  PlaceOrderCommand toCommand(UUID idempotencyKey, Customer customer) {
    return new PlaceOrderCommand(
        idempotencyKey,
        customer,
        lines.stream()
            .map(line -> new PlaceOrderCommand.Item(line.productId(), line.quantity()))
            .toList(),
        paymentToken,
        new ShippingAddress(
            shippingAddress.fullName(),
            shippingAddress.street(),
            shippingAddress.city(),
            shippingAddress.postalCode(),
            shippingAddress.phone()));
  }
}
