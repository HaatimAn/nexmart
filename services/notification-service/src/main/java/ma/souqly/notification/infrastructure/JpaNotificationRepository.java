package ma.souqly.notification.infrastructure;

import java.util.UUID;
import ma.souqly.notification.application.NotificationRepository;
import ma.souqly.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaNotificationRepository
    extends JpaRepository<Notification, UUID>, NotificationRepository {

  @Override
  default void add(Notification notification) {
    save(notification);
  }
}
