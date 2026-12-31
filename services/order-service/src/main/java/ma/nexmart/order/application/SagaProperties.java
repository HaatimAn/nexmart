package ma.nexmart.order.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("nexmart.saga")
public record SagaProperties(Duration replyTimeout, int maxRetries) {}
