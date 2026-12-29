package com.template.base.order;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** Counts reads in place of a database. */
@Service
public class OrderSummaryService {
  private final AtomicInteger reads = new AtomicInteger();

  /** Reads one summary. */
  @Cacheable(cacheNames = "orders:summary", key = "#tenant + ':' + #id")
  public OrderSummary read(String tenant, long id) {
    reads.incrementAndGet();
    return new OrderSummary(tenant, id, Instant.EPOCH);
  }

  /** Changes one summary. */
  @CacheEvict(cacheNames = "orders:summary", key = "#tenant + ':' + #id")
  public void change(String tenant, long id) {
    // The fixture has no database.
  }

  /** Returns the number of reads. */
  public int reads() {
    return reads.get();
  }
}
