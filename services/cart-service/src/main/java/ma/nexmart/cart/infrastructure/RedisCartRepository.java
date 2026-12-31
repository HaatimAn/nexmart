package ma.nexmart.cart.infrastructure;

import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import ma.nexmart.cart.application.CartRepository;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/** Un hash Redis par client : cart:{client} -> {produit: quantité}, conservé 30 jours. */
@Repository
class RedisCartRepository implements CartRepository {

  private static final Duration CART_LIFETIME = Duration.ofDays(30);
  private static final Duration MESSAGE_MEMORY = Duration.ofDays(7);

  private final StringRedisTemplate redis;
  private final HashOperations<String, String, String> carts;

  RedisCartRepository(StringRedisTemplate redis) {
    this.redis = redis;
    this.carts = redis.opsForHash();
  }

  @Override
  public Map<Long, Integer> find(String customerId) {
    Map<Long, Integer> cart = new TreeMap<>();
    carts
        .entries(key(customerId))
        .forEach(
            (productId, quantity) ->
                cart.put(Long.valueOf(productId), Integer.valueOf(quantity)));
    return cart;
  }

  @Override
  public void put(String customerId, Long productId, int quantity) {
    carts.put(key(customerId), productId.toString(), Integer.toString(quantity));
    redis.expire(key(customerId), CART_LIFETIME);
  }

  @Override
  public void remove(String customerId, Long productId) {
    carts.delete(key(customerId), productId.toString());
  }

  @Override
  public void clearOnce(UUID messageId, String customerId) {
    Boolean firstTime =
        redis.opsForValue().setIfAbsent("processed:" + messageId, "1", MESSAGE_MEMORY);
    if (Boolean.TRUE.equals(firstTime)) {
      redis.delete(key(customerId));
    }
  }

  private static String key(String customerId) {
    return "cart:" + customerId;
  }
}
