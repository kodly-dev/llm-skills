# Redis with Spring Boot

For the Kodly Spring Boot skeleton 1.0.6 or later (Spring Boot 4).

The examples are in [examples/spring](examples/spring). They are real Java files that compile and pass
their tests. The folder `skeleton/` there holds classes that the app already has. Do not copy it.

## 1. Add the connection and the test guard

Look in the app for the guard `RedisTestConfiguration.java` in `src/test/java`, the starter in
`build.gradle` and an active `spring.data.redis.url` that reads `REDIS_URL`. If all three are there, go
to step 2. If not, add what is missing. The copy in `.agents` does not count.

Copy these five files from `examples/spring/src/test/java/com/template/base/testsupport/` to
`src/test/java/<package>/testsupport/` in the app:

- `RedisTestConfiguration.java`
- `RedisTestConfigurationTest.java`
- `RedisDnsIsolationTest.java`
- `RedisDynamicProviderTest.java`
- `RedisConnectionTest.java`

In each file, replace `com.template.base` with the package of the app. Replace the `Base` prefix of
`BaseIntegrationTest` and `BaseTestEnvironment` with the prefix of the app. Change nothing else.

`RedisTestConfiguration` is the guard. It stops the tests when `REDIS_URL_TEST` is missing or selects
the same database as the app. Without it, the tests write to the Redis of the app. Copy all five files
before you run a test. If you cannot read one of them, stop and report it. The skeleton finds the
guard by its name and package, so do not rename or move it. It supports one standalone server. It
refuses cluster, sentinel and replica settings.

Add the starter to `build.gradle`:

```groovy
implementation 'org.springframework.boot:spring-boot-starter-data-redis'
```

Merge the settings into `application.yml`. If the file has parts for single profiles, use the part
that is active for every profile:

```yaml
spring:
  data:
    redis:
      url: ${REDIS_URL:redis://localhost:6379/0}
      timeout: 2s
      connect-timeout: 2s
```

## 2. Add a cache, only when the story needs one

```groovy
implementation 'org.springframework.boot:spring-boot-starter-cache'
```

Follow [CacheConfig.java](examples/spring/src/main/java/com/template/base/shared/config/CacheConfig.java)
and [OrderSummaryService.java](examples/spring/src/main/java/com/template/base/order/OrderSummaryService.java).
Put the configuration in `shared/config` and use the names of your story.

- Name each cache for its key prefix, and give it a type and a time to live. The default format is
  Java serialization, which fails for a record that is not `Serializable`.
- Keep `immediateWrites()`. Without it, a user can save a change and still read the old value.
- Use the `Jackson...` serializers (Jackson 3). The `Jackson2...` serializers are deprecated.
- Put `@Cacheable` on the service method that reads, and `@CacheEvict` on each method that changes
  the record. A call inside the same class does not use the cache.
- The configuration does not cache `null`. For a missing record, throw an exception or add
  `unless = "#result == null"` to `@Cacheable`.
- A read that runs during a change can store the old value again after the eviction. The value then
  stays until its time to live ends. If the user cannot accept that, do not cache this read.
- `LoggingCacheErrorHandler` also hides a failed `@CacheEvict`. The old value then stays until its
  time to live ends. Choose a time to live that the user can accept.

When Redis hangs, each cache call waits for the timeout. A read that finds nothing makes two calls, so it
can wait 4 seconds with the settings above. Choose a shorter timeout if the user cannot accept that.

When Redis is only a cache, keep it out of the health check. Otherwise a Redis failure makes
`/actuator/health` report `DOWN`, and the deployment can replace an app that still works:

```yaml
management:
  health:
    redis:
      enabled: false
```

## 3. Test

Extend the `*IntegrationTest` base class of the codebase. In each test that uses Redis, inject
`RedisTestConfiguration`, as the examples do. The test then does not compile without the guard. Cover:

- a second read returns the same value without a second database read;
- a change to the record removes the cached value;
- two tenants or users with the same record number get their own values;
- the cached key has a time to live;
- reads and changes continue when Redis is down.

[OrderCacheTest.java](examples/spring/src/test/java/com/template/base/order/OrderCacheTest.java) and
[RedisDownTest.java](examples/spring/src/test/java/com/template/base/order/RedisDownTest.java) show how.

Run `sh gradlew spotlessApply build`. It includes the integration tests and needs `REDIS_URL_TEST`.

Gradle does not see a changed environment variable. After you add or change `REDIS_URL_TEST`, run
`sh gradlew cleanIntegrationTest build`. Otherwise Gradle can report an old result as `UP-TO-DATE`.

## Run Redis on your own computer

```sh
docker run --rm -p 6379:6379 redis:8-alpine
```

Use `REDIS_URL=redis://localhost:6379/0` and `REDIS_URL_TEST=redis://localhost:6379/1`. The Kodly
sandbox has no Docker.
