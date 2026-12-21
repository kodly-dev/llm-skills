# User ID and password

Choose this path when people should sign in with accounts managed by the app. A small team
can use admin-created usernames and passwords without an email address, a provider, a signing
key or a public registration screen. Follow existing framework conventions.

## Accounts and permissions

- Give each account an immutable internal ID. Enforce unique usernames with a defined
  normalisation rule and a database constraint. Key roles and owned data by the internal ID.
- Specify a secure first-admin setup such as a single-use, expiring invitation delivered
  privately to the designated administrator. Never promote the first public signup. Never
  ship default passwords or put credentials in chat, fixtures committed to source, or logs.
- Administrators can provision accounts and issue expiring, single-use activation or reset
  codes over a verified channel. Store only code hashes, limit attempts, invalidate on use
  and revoke old sessions after reset or disablement. Require identity verification before
  recovery. Document recovery for the first administrator too.
- Add self-registration or email only when needed. Allowlist registration fields, assign
  the least privileged role on the server and verify email before trusting it for recovery.
  Keep admin MFA and recovery controls. Enforce role and record access in the API.

## Spring and React

1. Use Spring Security's authentication manager, user details service and password encoder.
   Hash passwords with a maintained adaptive encoder such as Argon2id. With Spring and Bouncy
   Castle, `new Argon2PasswordEncoder(16, 32, 1, 19456, 2)` uses 19 MiB and two iterations.
   Use the framework's session authentication and session fixation protection.
2. Provide sign-in, current-account and sign-out operations. Return generic sign-in and
   reset errors. Rate limit by account and client, with bounded lockout and recovery.
   Expire inactive sessions and invalidate them on logout.
3. Use an HttpOnly, Secure, appropriately scoped SameSite session cookie. Keep CSRF protection
   for state changes including login and logout. Provide a CSRF token to the client and renew
   it when the session changes. Use same-origin routing where possible. With distinct web
   and API origins, use credentialed requests, exact trusted origins, matching cookie
   settings and a tested preflight. Never allow every preview host.
4. Use a simple username and password form with password-manager autocomplete. Fetch the
   current account on load, show permitted actions, handle expiry, clear cached user data
   on logout and keep the user's language settings. No provider redirects or browser token
   storage are necessary. Follow [sandbox-testing.md](sandbox-testing.md).
