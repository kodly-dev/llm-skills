# Accounts that the app owns

Use this only when the plan records why a hosted account service is not possible. The app then
builds and owns every protection below. Each one is a plan step with a test.

## Required

1. **Password hashing:** Argon2id with at least 19 MiB of memory, 2 iterations and 1 degree of
   parallelism (OWASP Password Storage Cheat Sheet). With Spring, add only
   `spring-security-crypto` and Bouncy Castle, and use
   `new Argon2PasswordEncoder(16, 32, 1, 19456, 2)`. Its preset
   `defaultsForSpringSecurity_v5_8()` uses less memory than OWASP asks for.
2. **No chosen role at sign-up.** The sign-up request accepts only the name, the email and the
   password. The server sets the default role. Never bind a sign-up request to an entity or a
   create DTO that has a role field.
3. **Rate limits and lockout** on sign-in, sign-up, code requests and code checks, per account and
   per client address.
4. **Email check** before the account can do anything that matters.
5. **Reset codes:** random from `SecureRandom`, single use, with an expiry (for example 15 minutes)
   and an attempt limit. Store only a hash of the code. Give the same answer whether the email
   exists or not.
6. **MFA for admins** (TOTP), with recovery codes.
7. **Session:** a short-lived signed token or a server session. In the browser, keep it in memory or
   in an httpOnly, Secure, SameSite cookie set by the server. With a cookie, turn on CSRF
   protection.
8. **No passwords or codes in logs**, error messages or analytics.

## The first Admin

The plan says how the first Admin is created, for example a configured invitation for one email.
The invitation binds once, when that person verifies the email, to the internal user id. Role grants
point at the user id, never at the email. Never "the first account to sign up".
