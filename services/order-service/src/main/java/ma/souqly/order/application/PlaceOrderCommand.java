package ma.souqly.order.application;

import java.util.List;
import java.util.UUID;
import ma.souqly.order.domain.Customer;
import ma.souqly.order.domain.ShippingAddress;

public record PlaceOrderCommand(
    UUID idempotencyKey,
    Customer customer,
    List<Item> items,
    String paymentToken,
    ShippingAddress shippingAddress) {

  public record Item(Long productId, int quantity) {}
}
