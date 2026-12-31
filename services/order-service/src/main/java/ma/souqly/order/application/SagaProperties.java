package ma.souqly.order.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("souqly.saga")
public record SagaProperties(Duration replyTimeout, int maxRetries) {}
