package ma.souqly.notification.application;

import ma.souqly.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationRepository {

  void add(Notification notification);

  Page<Notification> findByCustomerIdOrderBySentAtDesc(String customerId, Pageable page);
}
