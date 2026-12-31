package ma.nexmart.notification.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import ma.nexmart.chassis.web.PageResponse;
import ma.nexmart.notification.application.NotificationRepository;
import ma.nexmart.notification.domain.Notification;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications/me")
class NotificationController {

  private final NotificationRepository notifications;

  NotificationController(NotificationRepository notifications) {
    this.notifications = notifications;
  }

  @GetMapping
  PageResponse<NotificationResponse> mine(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PageResponse.from(
        notifications
            .findByCustomerIdOrderBySentAtDesc(jwt.getSubject(), PageRequest.of(page, size))
            .map(NotificationResponse::from));
  }

  record NotificationResponse(UUID orderId, String subject, Instant sentAt) {
    static NotificationResponse from(Notification n) {
      return new NotificationResponse(n.getOrderId(), n.getSubject(), n.getSentAt());
    }
  }
}
