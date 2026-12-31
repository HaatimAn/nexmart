package ma.nexmart.cart.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import ma.nexmart.chassis.web.BusinessRuleException;
import org.junit.jupiter.api.Test;

class CartServiceTest {

  private final CartService service = new CartService(new InMemoryCarts());

  @Test
  void setting_a_quantity_twice_replaces_it() {
    service.setQuantity("sara", 1L, 2);
    service.setQuantity("sara", 1L, 5);

    assertThat(service.get("sara")).isEqualTo(Map.of(1L, 5));
  }

  @Test
  void each_customer_has_a_separate_cart() {
    service.setQuantity("sara", 1L, 2);

    assertThat(service.get("ali")).isEqualTo(Map.of());
  }

  @Test
  void refuses_a_21st_product_but_still_updates_the_others() {
    for (long id = 1; id <= 20; id++) {
      service.setQuantity("sara", id, 1);
    }

    assertThatThrownBy(() -> service.setQuantity("sara", 21L, 1))
        .isInstanceOf(BusinessRuleException.class);
    assertThat(service.setQuantity("sara", 20L, 3).get(20L)).isEqualTo(3);
  }

  private static class InMemoryCarts implements CartRepository {
    private final Map<String, Map<Long, Integer>> carts = new HashMap<>();

    @Override
    public Map<Long, Integer> find(String customerId) {
      return new TreeMap<>(carts.getOrDefault(customerId, Map.of()));
    }

    @Override
    public void put(String customerId, Long productId, int quantity) {
      carts.computeIfAbsent(customerId, id -> new HashMap<>()).put(productId, quantity);
    }

    @Override
    public void remove(String customerId, Long productId) {
      carts.getOrDefault(customerId, new HashMap<>()).remove(productId);
    }

    @Override
    public void clearOnce(UUID messageId, String customerId) {
      carts.remove(customerId);
    }
  }
}
