package com.template.base.testsupport;

import static org.assertj.core.api.Assertions.assertThat;

import com.template.base.BaseIntegrationTest;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Proves that the application can use the configured Redis test provider. */
class RedisConnectionTest
    extends
      BaseIntegrationTest {

  @Autowired
  private StringRedisTemplate redis;
  /** Without the guard, this test does not compile, so it cannot write to the Redis of the app. */
  @Autowired
  private RedisTestConfiguration guard;

  @Test
  void writesReadsAndRemovesOneKey() {
    assertThat(guard).isNotNull();
    String key = "connection-test:" + UUID.randomUUID();
    try {
      redis.opsForValue()
          .set(key, "pong", Duration.ofMinutes(1));
      assertThat(redis.opsForValue()
          .get(key)).isEqualTo("pong");
    } finally {
      redis.delete(key);
    }
  }
}
