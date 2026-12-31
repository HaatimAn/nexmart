package ma.nexmart.notification.infrastructure;

import java.util.UUID;
import ma.nexmart.notification.application.NotificationRepository;
import ma.nexmart.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaNotificationRepository
    extends JpaRepository<Notification, UUID>, NotificationRepository {

  @Override
  default void add(Notification notification) {
    save(notification);
  }
}
