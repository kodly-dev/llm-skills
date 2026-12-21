# Find the identity and role source

Do this before you plan or build any sign-in or role check.

## Where to look

1. **API dependencies.** In `build.gradle`, look for `spring-boot-starter-security`,
   `spring-boot-starter-oauth2-resource-server`, `spring-boot-starter-oauth2-client`, a JWT library,
   or the Six-Sprints `auth-service` (V1 projects).
2. **API configuration.** In `application*.yml` or `application*.properties`, look for
   `spring.security.oauth2.*`, an issuer URL, a JWKS URL, or a client id.
3. **API code.** Look for a `SecurityFilterChain`, `@PreAuthorize`, `@AppAuth`, an
   `AbstractAuthController` subclass, a filter or interceptor that reads `Authorization` or
   `x-auth-token`, session and password authentication, and a user or role entity.
4. **Served routes.** Check if an API codebase in this project serves `/api/v1/auth/user/*`. Search
   the controllers. Do not count calls in the web SDK as proof.
5. **Project documents and earlier plans.** Read them for a named identity provider, a decision
   about roles, or a decision that the app has no sign-in.
6. **Secret names.** `list-project-secrets` can show names such as `OIDC_CLIENT_ID` or
   `AUTH_ISSUER`. A name is a hint. Confirm it in code or documents.

## What you can conclude

| You find | Conclusion |
|---|---|
| Verified login, an authenticated session or validated token, and roles in the API | Sign-in works. Keep it. Add the new rule inside it |
| V1 Six-Sprints auth (`auth-service`, `@AppAuth`, `/api/v1/auth/user/*` served) | V1 sign-in works. Keep it |
| Sign-in exists, but nothing says who has a role (for example Admin) | Identity exists, the role source does not. The plan must decide where the role comes from, who assigns it, and how the API checks it |
| Web sign-in code, but no API serves its routes | Template code with no backend. The project has no authentication yet |
| Nothing | The project has no authentication yet |

## Do not

- Do not ask the user for an outside auth service, its URL or its keys unless the team chose one.
  Request only missing public configuration or saved secret names.
- Do not guess a role name such as `ADMIN`. Find it, or decide it in the plan.
- Do not write a role provider that refuses every caller "until someone configures it". That blocks
  every test. Decide the source in the plan instead.
