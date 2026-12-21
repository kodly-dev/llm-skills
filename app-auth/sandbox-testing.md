# Testing sign-in and roles in the Kodly sandbox

## Developer tests (always)

- **API:** MockMvc with `spring-security-test` and the `jwt()` request post-processor (see
  [spring-resource-server.md](spring-resource-server.md)). Cover: no token (401), a token without the
  role (403), the right role (2xx), and a record of another user or team.
- **Web:** Vitest with a mocked `userManager` (see [react-pkce.md](react-pkce.md)).

These tests need no identity provider and no network.

## QA against the running preview (Probe)

The preview runs with the `sandbox` profile. A real provider sign-in does not work there: the
preview host names change, and the provider must list each redirect URI.

Kodly has no standard test issuer yet. Until it has one, the plan must say how QA gets a signed-in
caller for each role that the acceptance criteria name. Allowed options:

1. **A test tenant or test users at the provider,** with their credentials stored as project secrets
   with TEST names. QA gets tokens with them. Name the secrets in the plan; never the values.
2. **A second trusted issuer for non-production profiles only:** the API also accepts tokens signed
   by a test key that is a TEST project secret, and a small script in the codebase signs tokens for
   named test users and roles. The production profile must not trust that issuer, and a test must
   prove it. Record this in the ADR.

If neither option is possible, ask with grill. Do not invent one.

## Never

- Never turn off authentication, add a "skip auth" flag, or open routes in any profile to make QA
  pass.
- Never accept an unsigned token, `alg: none`, or a role from a request header outside unit tests.
- Never put a test key or a client secret in a `VITE_` variable or in the web code.
- Never weaken an approved acceptance test because sign-in is hard to set up. Report the blocker.
