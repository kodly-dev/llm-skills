package com.template.base.shared.config;

import com.template.base.order.OrderSummary;
import java.time.Duration;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

/** Cache settings for an application that uses Redis only as a cache. */
@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfig implements CachingConfigurer {

  /** One entry for each cache: its name, its value type and its time to live. */
  @Bean
  RedisCacheManagerBuilderCustomizer caches(RedisConnectionFactory connection) {
    return builder -> builder
        // Wait for each write. By default an eviction can finish after the method returns.
        .cacheWriter(RedisCacheWriter.create(connection, writer -> writer.immediateWrites()))
        .disableCreateOnMissingCache()
        .withCacheConfiguration("orders:summary", RedisCacheConfiguration.defaultCacheConfig()
            // Gives the key orders:summary:<tenant>:<id>.
            .computePrefixWith(name -> name + ":")
            .entryTtl(Duration.ofMinutes(10))
            .disableCachingNullValues()
            .serializeValuesWith(SerializationPair.fromSerializer(
                new JacksonJsonRedisSerializer<>(OrderSummary.class))));
  }

  /** A Redis failure is logged, and the call continues with the main database. */
  @Override
  public CacheErrorHandler errorHandler() {
    return new LoggingCacheErrorHandler();
  }
}
