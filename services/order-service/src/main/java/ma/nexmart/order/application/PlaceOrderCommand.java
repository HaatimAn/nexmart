package ma.nexmart.order.application;

import java.util.List;
import java.util.UUID;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.ShippingAddress;

public record PlaceOrderCommand(
    UUID idempotencyKey,
    Customer customer,
    List<Item> items,
    String paymentToken,
    ShippingAddress shippingAddress) {

  public record Item(Long productId, int quantity) {}
}
