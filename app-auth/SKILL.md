---
name: app-auth
description: "Plan and build sign-in, user accounts, roles and access checks in the apps that Kodly generates (Spring Boot API and React web). Use when a story needs sign-in, an Admin or other role, per-user or per-team data access, or a change to existing sign-in code, and before you trust sign-in code that the project already has."
---

# Authentication in generated apps

Read this file first. Then read the reference file for the step that you are at.

## The rules that always apply

1. **Find the real identity source before you design anything.** Template code is not evidence.
   The old React template shipped sign-in pages and calls to `/api/v1/auth/user/*`. Those calls
   work only when an API in this project serves those routes. Read
   [identity-source.md](identity-source.md).
2. **Keep sign-in that works.** Change it only as far as the approved change needs.
3. **Decide in the plan, not in Build.** When a story needs sign-in or a role, the plan records one
   decision for the API and the web: who the caller is, where the API gets the role, who assigns
   the role, and how the API checks it. Record it as an ADR. Ask with grill if the decision blocks
   the plan. Do not leave it open for Build.
4. **The API decides.** Deny by default: list every route with its rule, and refuse any route that
   has none. Check the role in the API for each action. Check the owner or the team of each record.
   Never trust a role, a user id or a flag that the browser sends.
5. **Identify the caller by token issuer and subject.** Role grants and record owners point at an
   internal user keyed by both. Never key a grant by email; a mailbox can change owners.
6. **No secret values in chat.** Never ask the user to type a password, a client secret or a signing
   key. Ask which saved secret name to use. `list-project-secrets` (or the secret names in your
   context) gives the names. Public provider settings, such as an issuer URL or a client id, are not
   secret.
7. **No session in `localStorage`.** Keep the browser session in memory, or in an httpOnly cookie
   that the server sets.
8. **Never turn off authentication to make QA pass.** Plan how tests get a signed-in caller instead.
   Read [sandbox-testing.md](sandbox-testing.md).

## Choose the pattern

| Who signs in | Pattern | Read |
|---|---|---|
| Company staff | An outside identity provider through OpenID Connect. Worked example: Microsoft Entra ID | [entra-id.md](entra-id.md), [patterns.md](patterns.md), [spring-resource-server.md](spring-resource-server.md), [react-pkce.md](react-pkce.md) |
| Outside users (customers) | A hosted account service (for example Auth0 or Amazon Cognito) through OpenID Connect | the provider notes in [patterns.md](patterns.md), then the Spring and React files |
| Outside users, and the project must own the accounts | Accounts in the app's own database | [app-owned-accounts.md](app-owned-accounts.md) |
| Nobody | No sign-in. Say so in the plan | — |

For outside users, prefer a hosted account service. It handles passwords, MFA, email checks and
lockout, which an app-owned account system must build and keep correct itself.

## Steps

**Blueprint (plan):**
1. Read [identity-source.md](identity-source.md) and find the identity and role source.
2. Choose the pattern above with the user. Record the ADR: pattern, provider, role source, who
   assigns roles, how the API checks them, and how QA gets a signed-in caller.
3. Put the auth work in the plan steps for both the API and the web codebase.

**Forge or Touchup (build):**
1. Read the approved ADR. If none exists and the change needs sign-in or a role, ask with grill.
2. API: follow [spring-resource-server.md](spring-resource-server.md) or
   [app-owned-accounts.md](app-owned-accounts.md).
3. Web: follow [react-pkce.md](react-pkce.md). Regenerate the SDK after the API changes.
4. Add the tests in [sandbox-testing.md](sandbox-testing.md).
