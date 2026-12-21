# Verify the selected sign-in method

Record the chosen setup in the approved plan or confirmed change. Make the relevant instructions
available to QA. Use isolated test accounts with saved TEST secret references. Keep credential
values out of prompts, reports, URLs and screenshots. Report any missing prerequisite precisely.

## Local accounts

- Use the app's supported setup, invitation or provisioning flow with disposable test users.
  Cover a member, another member and an administrator. A username-only app must work without
  an email service, OAuth provider, token issuer or signing key. For the first admin, use the
  invitation flow or, without email, the setup route with a TEST setup code. Set the trusted web origin to the web server URL under test.
- Exercise the real Spring login, session cookie and CSRF handling in integration tests.
  Check correct and incorrect passwords, activation, reset, code replay, expiration, logout
  and invalidation. Check that a wrong password returns 401 and that the session ID changes at
  login. A code for one user or purpose must fail for another. Test the form and current-account request with the app's normal client.
- Without a session, check that the health probe returns 200, SDK generation works in sandbox and
  a protected route returns 401. Check that production serves no API docs.
- Use the running preview in a browser. Sign in, reload, perform a permitted write, sign out
  and verify the session no longer works. Test reset with a second session: sign in there and read the
  current account, reset the password in another browser context, then verify that the second
  session loses access and only the new password works. Verify the actual origins, cookie and CSRF behaviour
  on the preview hosts. Exercise both phone and desktop layouts when required.

## Provider sign-in

- Test the API's token validation and access rules. For OIDC, use MockMvc with `jwt()` for
  authorisation tests, separate decoder tests for issuer and audience, and a mocked
  `userManager` for the web flow. See [Spring](spring-resource-server.md) and [React](react-pkce.md).
- For browser SSO use an approved test tenant and a registered callback matching the preview.
  If hosts rotate, arrange a stable registered redirect or record the browser test as blocked.
- If the plan permits a separate non-production issuer, keep it isolated to the test profile.
  Prove production rejects its tokens. Token-only results cover the API. They cannot establish
  successful browser SSO. Never request provider passwords in chat.

## Access checks for every protected app

Verify that anonymous calls fail, a signed-in user cannot perform an admin action or access
another person's private data, and authorised actions succeed. Check the API directly as well
as the UI. Verify that forged role or owner fields cannot grant access. Preserve existing login
behaviour on unrelated changes.

## Never

- Never turn off authentication, add a "skip auth" flag, or open routes in any profile to make QA
  pass.
- Never accept an unsigned token, `alg: none`, or a role from a request header outside unit tests.
- Never put a test key or a client secret in a `VITE_` variable or in the web code.
- Never weaken an approved acceptance test because sign-in is hard to set up. Report the blocker.
