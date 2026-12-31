package ma.nexmart.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class OrderTest {

  private static final ShippingAddress ADDRESS =
      new ShippingAddress("Sara Test", "1 rue A", "Oujda", "60000", "+212600000000");

  @Test
  void computes_the_total_from_the_price_snapshots() {
    Order order = order(line(1, "1200.00", 1), line(2, "150.50", 2));

    assertThat(order.getTotalAmount()).isEqualByComparingTo("1501.00");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
  }

  @Test
  void accepts_1_to_20_lines() {
    assertThat(order(lines(20)).getLines()).hasSize(20);
    assertThatThrownBy(() -> order(lines(0))).isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> order(lines(21))).isInstanceOf(InvalidOrderException.class);
  }

  @Test
  void accepts_a_quantity_from_1_to_10() {
    assertThat(line(1, "10.00", 10).getQuantity()).isEqualTo(10);
    assertThatThrownBy(() -> line(1, "10.00", 0)).isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> line(1, "10.00", 11)).isInstanceOf(InvalidOrderException.class);
  }

  @Test
  void accepts_up_to_50000_mad() {
    assertThat(order(line(1, "50000.00", 1)).getTotalAmount()).isEqualByComparingTo("50000.00");
    assertThatThrownBy(() -> order(line(1, "50000.01", 1)))
        .isInstanceOf(InvalidOrderException.class);
  }

  @Test
  void refuses_the_same_product_on_two_lines() {
    assertThatThrownBy(() -> order(line(1, "10.00", 6), line(1, "10.00", 6)))
        .isInstanceOf(InvalidOrderException.class);
  }

  @Test
  void cannot_be_confirmed_before_the_stock_is_reserved() {
    Order order = order(line(1, "10.00", 1));

    assertThatThrownBy(order::confirm).isInstanceOf(IllegalOrderTransitionException.class);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
  }

  @Test
  void a_rejected_order_cannot_come_back() {
    Order order = order(line(1, "10.00", 1));
    order.reject("OUT_OF_STOCK");

    assertThatThrownBy(order::markStockReserved)
        .isInstanceOf(IllegalOrderTransitionException.class);
    assertThatThrownBy(() -> order.cancel("X")).isInstanceOf(IllegalOrderTransitionException.class);
  }

  private static Order order(OrderLine... lines) {
    return Order.place(new Customer("client-1", "sara@example.ma"), List.of(lines), ADDRESS);
  }

  private static OrderLine[] lines(int count) {
    return LongStream.rangeClosed(1, count)
        .mapToObj(id -> line(id, "10.00", 1))
        .toArray(OrderLine[]::new);
  }

  private static OrderLine line(long productId, String price, int quantity) {
    return new OrderLine(
        new ProductSnapshot(productId, 7L, "Produit " + productId, new BigDecimal(price)),
        quantity);
  }
}
