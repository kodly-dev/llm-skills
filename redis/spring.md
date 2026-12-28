# Redis with Spring Boot

For the Kodly Spring Boot skeleton 1.0.6 or later (Spring Boot 4).

## 1. Add the connection and the test guard

Redis is installed only when the app has all three:

- `RedisTestConfiguration.java` in `src/test/java/<package>/testsupport`. The template in
  `.agents/skills/redis` does not count;
- the starter `spring-boot-starter-data-redis` in `build.gradle`;
- `spring.data.redis.url` in `application.yml`, with a value that reads `REDIS_URL`. A comment does
  not count.

If all three are there, go to step 2. If not, do this step, also when an earlier run stopped early.

Run the script from this skill's folder on the disk. In a Kodly codebase that is
`.agents/skills/redis`:

```sh
node .agents/skills/redis/scripts/add-spring.mjs . --dry-run
node .agents/skills/redis/scripts/add-spring.mjs .
sh gradlew spotlessApply
```

The script adds the starter, the `spring.data.redis` settings and five test files. It uses the
package and the class prefix of the codebase. It refuses to replace a file that has other content.
Exit code 3 means that it printed a step for you to do by hand. Do that step, then run the script
again before `spotlessApply`. Exit code 0 confirms the step. If the script cannot read the form of
your YAML, it prints the step again. Then check the settings yourself.

**If the skill is not on the disk**, read these five files with your skill tool. They are in
`templates/spring/src/test/java/com/template/base/testsupport/`:

- `RedisConnectionTest.java`
- `RedisDnsIsolationTest.java`
- `RedisDynamicProviderTest.java`
- `RedisTestConfiguration.java`
- `RedisTestConfigurationTest.java`

If you cannot read all five, stop and report it. Do not add only some of them. Without the guard,
the tests write to the Redis of the app.

Write each file with the same content. Change only `com.template.base` to the package of the codebase
and the `Base` class prefix to its prefix. Then add the starter and the settings yourself:

```groovy
implementation 'org.springframework.boot:spring-boot-starter-data-redis'
```

```yaml
spring:
  data:
    redis:
      url: ${REDIS_URL:redis://localhost:6379/0}
      timeout: 2s
```

`RedisTestConfiguration` is the guard. It stops the tests when `REDIS_URL_TEST` is missing or selects
the same database as the app. The skeleton finds it by its name and package, so do not rename or
move it. It supports one standalone server. It refuses cluster, sentinel and replica settings.

## 2. Add a cache, only when the story needs one

```groovy
implementation 'org.springframework.boot:spring-boot-starter-cache'
```

Put the configuration in `shared/config`. Name each cache and give it a type and a time to live. The
default format is Java serialization, which fails for a record that is not `Serializable`.

```java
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
        .withCacheConfiguration("order-summary", RedisCacheConfiguration.defaultCacheConfig()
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
```

- `RedisCacheManagerBuilderCustomizer` is in `org.springframework.boot.cache.autoconfigure`.
- Keep `immediateWrites()`. Without it, a user can save a change and still read the old value.
- Use the `Jackson...` serializers (Jackson 3). The `Jackson2...` serializers are deprecated.
- Put `@Cacheable("order-summary")` on the service method that reads, and `@CacheEvict` on each
  method that changes the record. A call inside the same class does not use the cache.
- `LoggingCacheErrorHandler` also hides a failed `@CacheEvict`. The old value then stays until its
  time to live ends. Choose a time to live that the user can accept.

When Redis is only a cache, keep it out of the health check. Otherwise a Redis failure makes
`/actuator/health` report `DOWN`, and the deployment can replace an app that still works:

```yaml
management:
  health:
    redis:
      enabled: false
```

## 3. Test

Extend the `*IntegrationTest` base class of the codebase. Cover:

- a second read returns the same value without a second database read;
- a change to the record removes the cached value;
- two tenants or users with the same record number get their own values;
- the cached key has a time to live.

Run `sh gradlew build`. It includes the integration tests and needs `REDIS_URL_TEST`.

Gradle does not see a changed environment variable. After you add or change `REDIS_URL_TEST`, run
`sh gradlew cleanIntegrationTest build`. Otherwise Gradle can report an old result as `UP-TO-DATE`.

## Run Redis on your own computer

```sh
docker run --rm -p 6379:6379 redis:8-alpine
```

Use `REDIS_URL=redis://localhost:6379/0` and `REDIS_URL_TEST=redis://localhost:6379/1`. The Kodly
sandbox has no Docker.
