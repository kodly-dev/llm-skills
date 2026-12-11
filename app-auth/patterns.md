# Patterns and the ADR

## OpenID Connect with an outside provider (recommended)

The provider owns the accounts. The app never sees a password.

- **Web:** Authorization Code with PKCE. The browser gets an access token from the provider and
  sends it to the API as `Authorization: Bearer <token>`. See [react-pkce.md](react-pkce.md).
- **API:** an OAuth 2.0 resource server. It checks the signature, the issuer, the audience and the
  expiry of each token, against the provider's public keys. It keeps no session. See
  [spring-resource-server.md](spring-resource-server.md).
- **Worked example:** Microsoft Entra ID, in [entra-id.md](entra-id.md): both app registrations, the
  API scope that the web must request, roles, and the matching Spring and web settings.

### Providers that need different steps

The browser must get an **access token for the API**, not only an ID token. Each provider does this
in its own way. Record the provider's steps in the ADR, and check them in the provider's docs.

| Provider | What is different |
|---|---|
| Microsoft Entra ID | The web requests the API scope `api://<api-client-id>/<scope>`, and the API requires that scope (`scp` claim) on every staff route. Role values are case-sensitive. See [entra-id.md](entra-id.md) |
| Auth0 | The web sends an `audience` parameter with the API identifier; the token audience is that identifier |
| Okta | A custom authorization server issues tokens for your own API audience |
| Keycloak | An audience mapper puts the API client in the token audience |
| Amazon Cognito | An access token without a resource-server binding has `client_id` and no `aud`; the API then checks `client_id` and `token_use` = `access` with its own validator. A token bound to a resource server has that server's identifier as `aud` |
| Firebase Authentication | No access token for your API. The web sends the Firebase ID token; the API checks issuer `https://securetoken.google.com/<project-id>` and audience `<project-id>` |
| Google sign-in | Google access tokens are not JWTs for your API. Use a broker such as Firebase or Identity Platform, or one of the providers above |

## Where roles come from

Choose one, and write it in the ADR:

- **Provider claims.** The provider puts groups or roles in the token (for example a `roles` or
  `groups` claim). Good when the company already manages groups in the provider.
- **An app table.** The app keeps its own users, keyed by the token issuer and subject together
  (a subject is unique only within its issuer), and maps the internal user id to roles. Good when the
  app owners assign roles in the app. Never key a role by email: a mailbox can change owners. An
  email invitation binds once, at the first sign-in with that verified email, to the issuer and
  subject. The plan must say who assigns the first Admin, for example a configured invitation.

Roles alone are not enough. Also check the owner or the team of each record (for example: "a Member
sees only tasks of teams that they belong to").

## The ADR

Record these points in the plan decision. Keep it short.

1. Context: who signs in, and what the story needs (sign-in, roles, data scope).
2. The identity source that you found (see [identity-source.md](identity-source.md)).
3. Options considered, and the chosen pattern and provider.
4. The role source, who assigns roles, and the first Admin.
5. How the API checks access: deny by default, the role per action, the owner or team per record.
6. The settings by name: issuer, audience, client id, secret names. No values for secrets.
7. How QA gets a signed-in caller (see [sandbox-testing.md](sandbox-testing.md)).
8. How to confirm the choice: the tests that must pass.

## Not now

- **Backend-for-Frontend (server-side sign-in with an httpOnly cookie).** More secure for browsers,
  but it needs server sessions and CSRF protection. Use it only when a customer requires it, and
  then record it as its own ADR.
- **SAML.** Only when the company provider offers nothing else.
