package com.template.base.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.template.base.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.test.context.TestPropertySource;

/** Nothing listens on port 1, so each Redis call fails. */
@TestPropertySource(properties = "REDIS_URL_TEST=redis://localhost:1/1")
class RedisDownTest extends BaseIntegrationTest {
  @Autowired
  private OrderSummaryService orders;
  @Autowired
  private HealthEndpoint health;

  @Test
  void readsAndChangesContinueAndHealthIsUp() {
    assertThat(orders.read("tenant", 1)
        .id()).isEqualTo(1);
    orders.change("tenant", 1);
    assertThat(health.health()
        .getStatus()
        .getCode()).isEqualTo("UP");
  }
}
