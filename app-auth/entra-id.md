# Worked example: Microsoft Entra ID

Company staff sign in with their Entra ID accounts. The web gets an access token for the API, and the
API checks it. Admins assign app roles in Entra. The values below are settings, not secrets: a
browser app has no client secret.

## 1. Register the API

In the Entra admin center, **App registrations**, register one app for the API (for example
"Tasker API"), single tenant.

1. **Expose an API:** accept the Application ID URI `api://<api-client-id>`, and add the scope
   `access_as_user` (who can consent: admins and users).
2. **Manifest:** set `requestedAccessTokenVersion` to `2`. With `null` or `1`, Entra issues v1.0
   access tokens, whose issuer and audience differ from the values below, and Spring refuses them.
3. **App roles:** add the roles that the plan names, with allowed member types Users/Groups. Type the
   **Value** field in capitals, exactly as the Spring rules use it: for example display name "Admin"
   with value `ADMIN`, and display name "Member" with value `MEMBER`. Spring compares the value with
   case: a value `Admin` becomes `ROLE_Admin`, and `hasRole("ADMIN")` refuses it. Admins assign people
   or groups to the roles in **Enterprise applications** > the API app > **Users and groups**. The
   values appear in the access token `roles` claim.

## 2. Register the web app

Register a second app for the browser (for example "Tasker Web").

1. **Authentication:** add the platform **Single-page application** with the redirect URIs of each
   environment, for example `http://localhost:3000/auth/callback` and
   `https://<production host>/auth/callback`. Entra accepts only a redirect URI that matches a
   registered one exactly.
2. **API permissions:** add the API's `access_as_user` delegated permission. Grant admin consent if
   the tenant requires it.

## 3. API settings (Spring)

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://login.microsoftonline.com/<tenant-id>/v2.0
          audiences: <api-client-id>    # a v2.0 token's aud is the API client ID (a GUID)
app:
  auth:
    roles-claim: roles
```

**Require the delegated scope.** Entra can issue a token for this API without `access_as_user`, for
example an app-only token that another app in the tenant requests. That token has the right issuer and
audience, so `authenticated()` accepts it. Staff act through the web app, so every staff route
requires the scope `access_as_user`, and also the role where the plan names one. A delegated token
carries its scopes in the `scp` claim. Change two parts of the configuration in
[spring-resource-server.md](spring-resource-server.md):

```java
// The route rules: the scope on every staff route. The public routes above them stay as they are.
.requestMatchers(HttpMethod.POST, "/teams/*/members").hasAllAuthorities("SCOPE_access_as_user", "ROLE_ADMIN")
.requestMatchers(HttpMethod.DELETE, "/teams/*/members/*").hasAllAuthorities("SCOPE_access_as_user", "ROLE_ADMIN")
.requestMatchers(HttpMethod.GET, "/users/*/teams").hasAuthority("SCOPE_access_as_user")
.anyRequest().denyAll())

/** Roles from the roles claim as ROLE_ authorities, and delegated scopes from scp as SCOPE_ authorities. */
@Bean
JwtAuthenticationConverter jwtAuthenticationConverter(@Value("${app.auth.roles-claim:roles}") String claim) {
  JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
  roles.setAuthoritiesClaimName(claim);
  roles.setAuthorityPrefix("ROLE_");
  JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
  scopes.setAuthoritiesClaimName("scp"); // the prefix stays SCOPE_
  JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
  converter.setJwtGrantedAuthoritiesConverter(jwt -> {
    List<GrantedAuthority> authorities = new ArrayList<>(roles.convert(jwt));
    authorities.addAll(scopes.convert(jwt));
    return authorities;
  });
  return converter;
}
```

Use the rest of [spring-resource-server.md](spring-resource-server.md) as written. Key users by issuer
and subject. Add a test that a token with the right audience and role, but without `access_as_user`,
gets 403 on a staff route.

## 4. Web settings

```
VITE_AUTH_AUTHORITY=https://login.microsoftonline.com/<tenant-id>/v2.0
VITE_AUTH_CLIENT_ID=<web-client-id>
VITE_AUTH_SCOPE=api://<api-client-id>/access_as_user
```

The web requests `openid profile email` plus `VITE_AUTH_SCOPE`, so that Entra issues an access token
for the API. Without the API scope, sign-in works but the token cannot call the API. See
[react-pkce.md](react-pkce.md) for where each environment's values go.

## 5. Check after setup

- Signing in redirects to the tenant and back to `/auth/callback`.
- An API call with the token returns 200 for a user with the role, and 403 for a user without it.
- A token without the `access_as_user` scope gets 403 on every staff route.
- An API call without a token returns 401.
