package com.template.base.order;

import java.time.Instant;

/** A cached value that is not Serializable. */
public record OrderSummary(String tenant, long id, Instant created) {
}
