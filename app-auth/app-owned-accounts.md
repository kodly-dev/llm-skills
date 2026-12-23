# User ID and password

Choose this path when people should sign in with accounts managed by the app. A small team
can use admin-created usernames and passwords without an email address, a provider, a signing
key or a public registration screen. Follow existing framework conventions.

## Accounts and permissions

- Give each account an immutable internal ID. Enforce unique usernames with a defined
  normalisation rule and a database constraint. Key roles and owned data by the internal ID.
- Specify a secure first-admin setup. With email, use a single-use, expiring invitation to the
  designated administrator. Without email, use a one-time setup code from a saved secret, for
  example `ADMIN_SETUP_CODE`. The user saves a long random value there, never in chat. The setup
  route works only while no admin exists, creates the admin atomically and limits attempts. It
  refuses every call when the secret is missing. Set a different value for each deployment, because
  a deployment inherits project secrets. After setup, remove the secret and any inherited value.
- Never promote the first public signup. Never ship default passwords or put credentials in
  chat, fixtures committed to source, or logs.
- Administrators can provision accounts and issue expiring, single-use activation or reset
  codes over a verified channel. If an administrator types a first password instead, require
  the user to change it at first sign-in.
- Generate invitations, activation codes and reset codes with `SecureRandom`, at least 128 bits.
  Bind each code to one account and one purpose. Store only code hashes, limit attempts,
  invalidate on use and revoke old sessions after reset or disablement. Require identity
  verification before recovery. Document recovery for the first administrator too.
- Add self-registration or email only when needed. Allowlist registration fields, assign
  the least privileged role on the server and verify email before trusting it for recovery.
- Recommend MFA for administrators, but do not require it. The plan records the user's choice.
  If they choose it, use TOTP with recovery codes. Never remove MFA that already works.
- Enforce role and record access in the API.

## Spring and React

1. Add `spring-boot-starter-security`. Use its authentication manager, user details service and
   password encoder. Hash passwords with a maintained adaptive encoder such as Argon2id.
   `new Argon2PasswordEncoder(16, 32, 1, 19456, 2)` uses 19 MiB and two iterations. It needs the
   `org.bouncycastle:bcprov-jdk18on` dependency.
2. Classify the infrastructure routes before `anyRequest().denyAll()`. Permit the configured health
   probe, normally `/actuator/health`, and the `ERROR` dispatch. Kodly calls the probe without a
   session. Permit `/v3/api-docs/**` for SDK generation in dev and sandbox. Keep the docs disabled
   in production.
3. The skeleton's `@ExceptionHandler(Exception.class)` turns security exceptions into 500. Add an
   advice with the highest precedence that returns 401 for `AuthenticationException` and 403 for
   `AccessDeniedException`.
4. Spring's login filter changes the session ID and saves the security context. A login controller
   must do both itself. Apply the session authentication strategy, then save the context with
   `SecurityContextRepository`.
5. Provide sign-in, current-account and sign-out operations. Return generic sign-in and
   reset errors. Rate limit by account and client, with bounded lockout and recovery.
   Expire inactive sessions and invalidate them on logout.
6. Use an HttpOnly, Secure, appropriately scoped SameSite session cookie. Keep CSRF protection
   for state changes including login and logout. Provide a CSRF token to the client and renew
   it when the session changes. Keep the cookie host-only. Never set `Domain`, because other
   apps share the preview domain.
7. Use same-origin routing where possible. With distinct web and API origins, use credentialed
   requests, matching cookie settings and a tested preflight. Keep one CORS policy. Reuse the
   skeleton's exact origin configuration and enable Spring Security's MVC CORS integration if
   adding a security chain. For older skeletons replace a wildcard with the same exact allowlist.
   Never trust every preview host or reflect the request origin.
   - **QA** Use the API process's `APP_WEB_ORIGINS` from the test brief. If starting servers
     manually, pass the exact test web origin to the API process. Keep QA values out of saved
     configuration.
   - **Preview** Kodly supplies `APP_WEB_ORIGINS` from web codebases connected to the API in
     this preview. Keep that default unless the user needs an explicit override. Never save a
     personal preview URL in the generated source or require a secret for a connected preview.
   - **Deployment** For separate origins, the plan names the deployed web origin, for example
     `https://portal.example.com`. Set `APP_WEB_ORIGINS` on the deployed API component to the
     trusted deployed web origins only. If a proxy changes the scheme or host, include the public
     web origin even for relative requests. Omit the setting for direct same-origin access only.
     Verify preflight, sign-in and a state-changing request through the deployed address.

   Use comma-separated HTTP(S) origins including any non-default port, without a path.
8. Use a simple username and password form with password-manager autocomplete. Fetch the
   current account on load, show permitted actions, handle expiry, clear cached user data
   on logout and keep the user's language settings. No provider redirects or browser token
   storage are necessary. Follow [sandbox-testing.md](sandbox-testing.md).
