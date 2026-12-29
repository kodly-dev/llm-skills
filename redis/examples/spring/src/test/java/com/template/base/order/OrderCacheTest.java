package com.template.base.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.template.base.BaseIntegrationTest;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

class OrderCacheTest extends BaseIntegrationTest {
  @Autowired
  private OrderSummaryService orders;
  @Autowired
  private StringRedisTemplate redis;

  @RepeatedTest(20)
  void cachesSeparatesTenantsExpiresAndEvicts() {
    String a = UUID.randomUUID()
        .toString();
    String b = UUID.randomUUID()
        .toString();
    int before = orders.reads();
    var first = orders.read(a, 1);
    assertThat(orders.read(a, 1)).isEqualTo(first);
    assertThat(orders.reads()).isEqualTo(before + 1);
    assertThat(orders.read(b, 1)
        .tenant()).isEqualTo(b);
    Set<String> keys = redis.keys("*" + a + "*");
    assertThat(keys).containsExactly("orders:summary:" + a + ":1");
    assertThat(redis.getExpire(keys.iterator()
        .next())).isBetween(1L, 600L);
    orders.change(a, 1);
    orders.change(b, 1);
    orders.read(a, 1);
    assertThat(orders.reads()).isEqualTo(before + 3);
    orders.change(a, 1);
  }
}
