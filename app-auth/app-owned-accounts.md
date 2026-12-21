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
   requests, matching cookie settings and a tested preflight. Read the exact trusted web origins
   from one named setting, for example `APP_WEB_ORIGINS`. Replace the skeleton's `*` CORS rule,
   which refuses credentials. Never allow every preview host. Kodly does not give the API its web
   origin, so the plan names the value for each environment:
   - **QA:** the web server URL from the test brief, for example `http://127.0.0.1:4311`.
   - **Preview:** the web preview address, saved as the only value.
   - **Deployment:** the web app's exact origin, for example `https://portal.example.com`, set on
     the API component. It replaces the preview value.

   Each value is a full origin: the scheme, the host and any non-default port, with no path or
   trailing slash. A bare hostname blocks sign-in.
8. Use a simple username and password form with password-manager autocomplete. Fetch the
   current account on load, show permitted actions, handle expiry, clear cached user data
   on logout and keep the user's language settings. No provider redirects or browser token
   storage are necessary. Follow [sandbox-testing.md](sandbox-testing.md).
