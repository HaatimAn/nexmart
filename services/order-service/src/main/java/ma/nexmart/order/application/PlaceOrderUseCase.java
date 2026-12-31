package ma.nexmart.order.application;

import java.util.List;
import java.util.Map;
import ma.nexmart.order.application.PlaceOrderCommand.Item;
import ma.nexmart.order.domain.InvalidOrderException;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderLine;
import ma.nexmart.order.domain.OrderRepository;
import ma.nexmart.order.domain.ProductSnapshot;
import org.springframework.stereotype.Service;

/** Passe une commande. L'appel réseau au catalogue se fait hors de toute transaction SQL. */
@Service
public class PlaceOrderUseCase {

  private final OrderRepository orders;
  private final IdempotencyStore idempotency;
  private final CatalogPort catalog;
  private final OrderRegistrar registrar;

  public PlaceOrderUseCase(
      OrderRepository orders,
      IdempotencyStore idempotency,
      CatalogPort catalog,
      OrderRegistrar registrar) {
    this.orders = orders;
    this.idempotency = idempotency;
    this.catalog = catalog;
    this.registrar = registrar;
  }

  public Order place(PlaceOrderCommand command) {
    return idempotency
        .findOrderId(command.idempotencyKey(), command.customer().id())
        .flatMap(orders::findById)
        .orElseGet(() -> placeNew(command));
  }

  private Order placeNew(PlaceOrderCommand command) {
    List<Long> productIds = command.items().stream().map(Item::productId).distinct().toList();
    Map<Long, ProductSnapshot> products = catalog.snapshot(productIds);
    List<OrderLine> lines =
        command.items().stream().map(item -> toLine(item, products)).toList();
    Order order = Order.place(command.customer(), lines, command.shippingAddress());
    return registrar.register(command.idempotencyKey(), order, command.paymentToken());
  }

  private static OrderLine toLine(Item item, Map<Long, ProductSnapshot> products) {
    ProductSnapshot product = products.get(item.productId());
    if (product == null) {
      throw new InvalidOrderException("Produit indisponible : " + item.productId());
    }
    return new OrderLine(product, item.quantity());
  }
}
