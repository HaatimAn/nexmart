package ma.nexmart.cart.application;

import java.util.Map;
import java.util.UUID;
import ma.nexmart.chassis.web.BusinessRuleException;
import org.springframework.stereotype.Service;

@Service
public class CartService {

  private static final int MAX_LINES = 20; // RG-04

  private final CartRepository carts;

  public CartService(CartRepository carts) {
    this.carts = carts;
  }

  public Map<Long, Integer> get(String customerId) {
    return carts.find(customerId);
  }

  public Map<Long, Integer> setQuantity(String customerId, Long productId, int quantity) {
    Map<Long, Integer> cart = carts.find(customerId);
    if (!cart.containsKey(productId) && cart.size() >= MAX_LINES) {
      throw new BusinessRuleException(
          "cart-full", "Un panier contient au plus " + MAX_LINES + " produits");
    }
    carts.put(customerId, productId, quantity);
    return carts.find(customerId);
  }

  public void remove(String customerId, Long productId) {
    carts.remove(customerId, productId);
  }

  public void onOrderConfirmed(UUID messageId, String customerId) {
    carts.clearOnce(messageId, customerId);
  }
}
