package ma.nexmart.order.application;

import ma.nexmart.order.domain.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderQueries {
  Page<Order> findByCustomerIdOrderByCreatedAtDesc(String customerId, Pageable page);
}
