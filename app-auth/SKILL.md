---
name: app-auth
description: "Plan and build sign-in, user accounts, roles and access checks in the apps that Kodly generates (Spring Boot API and React web). Use when a story needs sign-in, an Admin or other role, per-user or per-team data access, or a change to existing sign-in code, and before you trust sign-in code that the project already has."
---

# Authentication in generated apps

## Start with the app

Read [identity-source.md](identity-source.md). Verify routes, configuration and the identity
source in the API. Starter pages and SDK calls alone prove nothing. Preserve working sign-in
and existing identities. Keep a public app public unless the requested change needs accounts.

Honour a clear choice, including simple user ID and password for staff. When an unresolved
choice matters, ask once in the user's terms.

> Should people use a user ID and password for this app, an existing company account, or another method?

| User's need | Implementation guide |
| --- | --- |
| The app manages its own accounts | [User ID and password](app-owned-accounts.md) covers the API, React and recovery. Admin-created accounts can work without email or public registration. |
| Company or hosted sign-in | Follow the provider's protocol in [patterns.md](patterns.md). For OIDC use [Spring](spring-resource-server.md) and [React](react-pkce.md). [Entra ID](entra-id.md) is one example. |
| Existing or additional methods | Preserve the existing flow. Bind each verified identity to an internal account. Require authenticated, verified linking before adding another method. |
| Public access | Skip sign-in setup and identity-provider configuration. |

## Decide once, implement consistently

- **Blueprint** records the choice in the plan decision (ADR). Cover account creation and recovery,
  who assigns the first admin and later roles, API access per action, and the signed-in tests
  for each role. Include the relevant setup from [sandbox-testing.md](sandbox-testing.md) in
  the plan so QA can use it. Resolve material ambiguity before approval.
- **Forge** follows the approved decision for both codebases. If a necessary decision is missing,
  ask before changing the authentication design.
- **Touch-up** follows the confirmed change and existing account model. Small edits can proceed
  without a separate plan. Ask if the change needs a new identity or permission decision.
- For either implementation path, inspect the existing SDK and routes. Older projects may set
  language and `x-auth-token` in `src/modules/auth/hooks/use-auth-hook.ts`. New projects may
  use `src/lib/api-client.ts`. Preserve language and base URL configuration. Replace obsolete
  starter guards, requests and stored tokens only where the approved change needs it. Regenerate
  the SDK with the project's scripts after changing the API. Run the tests for the chosen method.

## Rules for every method

1. The API verifies the caller and enforces roles, ownership and team boundaries. Deny unclassified
   routes. Never take the acting user or role from untrusted request fields.
2. Use a stable internal account ID for grants and ownership. For OIDC map issuer and subject
   together to that account. A username, email address or matching display name cannot establish
   a link to a different identity.
3. Never ask for passwords, codes, signing keys or client secrets in chat. Use saved secret names
   where needed. Never expose secrets in browser configuration, logs or evidence.
4. Keep sessions out of localStorage. Prefer same-origin requests. For separate origins allow
   only explicitly trusted web origins, including in preview. Never use a wildcard with credentials.
5. Never weaken access checks for tests. Follow [sandbox-testing.md](sandbox-testing.md).
