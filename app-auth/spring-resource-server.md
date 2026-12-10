# API: Spring Security resource server

For the OpenID Connect pattern. The Kodly Java skeleton is Spring Boot 4 with Spring Security 7.
Add only the resource server module. Do not add form login, HTTP sessions or a login page to the API.

## Dependency

```groovy
implementation 'org.springframework.boot:spring-boot-starter-oauth2-resource-server'
testImplementation 'org.springframework.security:spring-security-test'
```

## Configuration

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${AUTH_ISSUER_URI}   # must equal the token "iss" claim
          audiences: ${AUTH_AUDIENCE}      # the token "aud" claim must contain it
app:
  auth:
    roles-claim: roles                     # only when roles come from provider claims
```

The issuer and the audience are settings, not secrets. Spring reads the provider metadata from the
issuer and checks the signature, issuer, audience and expiry of each token.

## Security configuration

Put it in the `shared/config` package of the skeleton, next to the web configuration.

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  SecurityFilterChain api(HttpSecurity http) throws Exception {
    http
        // Bearer tokens only. No cookie carries the session, so CSRF protection is not needed.
        .csrf(csrf -> csrf.disable())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .cors(Customizer.withDefaults())
        .authorizeHttpRequests(authorize -> authorize
            .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
            // The prod profile turns springdoc off; other profiles serve the document to the SDK.
            .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
            .anyRequest().authenticated())
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
    return http.build();
  }

  /** Roles from a provider claim, as ROLE_ authorities, so that hasRole('ADMIN') works. */
  @Bean
  JwtAuthenticationConverter jwtAuthenticationConverter(@Value("${app.auth.roles-claim:roles}") String claim) {
    JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
    roles.setAuthoritiesClaimName(claim);
    roles.setAuthorityPrefix("ROLE_");
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(roles);
    return converter;
  }
}
```

## Access errors: the skeleton's catch-all handler

The skeleton's `*GlobalExceptionHandler` has `@ExceptionHandler(Exception.class)`. It catches the
`AccessDeniedException` that `@PreAuthorize` throws, so a denied call returns 500, not 403. Add an
advice that runs first:

```java
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccessDeniedAdvice {
  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ProblemDetail> forbidden() {
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "You do not have access to this action."));
  }
}
```

A missing or invalid token never reaches the controller, so Spring Security answers 401 itself.

**Roles from an app table.** Replace the converter with one that reads the user's roles from the
database by the token subject (`jwt.getSubject()`), and returns them as `ROLE_` authorities.

## Checks in the code

- Per action: `@PreAuthorize("hasRole('ADMIN')")` on the controller or service method.
- Per record: read the caller with `@AuthenticationPrincipal Jwt jwt` (`jwt.getSubject()`), and
  check in the service that the record belongs to the caller or the caller's team. Return 404 or
  403 as the plan decides.
- Return access errors as Problem Details (see above). Do not return stack traces.

## Tests

Use `spring-security-test` with MockMvc. In the skeleton, a test that loads the Spring context
extends the project's `*IntegrationTest` base class, so it runs in `./gradlew integrationTest`, not
in `./gradlew test`. Cover each protected route:

```java
mvc.perform(post("/teams/1/members"))
    .andExpect(status().isUnauthorized());                                      // no token
mvc.perform(post("/teams/1/members").with(jwt()))
    .andExpect(status().isForbidden());                                         // signed in, no role
mvc.perform(post("/teams/1/members").contentType(APPLICATION_JSON).content(body)
        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
    .andExpect(status().isCreated());                                           // right role
```

Also test the record check with two subjects (`jwt().jwt(j -> j.subject("user-a"))`), and test
that `/actuator/health` answers without a token.
