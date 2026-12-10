# Patterns and the ADR

## OpenID Connect with an outside provider (recommended)

The provider owns the accounts. The app never sees a password.

- **Web:** Authorization Code with PKCE. The browser gets an access token from the provider and
  sends it to the API as `Authorization: Bearer <token>`. See [react-pkce.md](react-pkce.md).
- **API:** an OAuth 2.0 resource server. It checks the signature, the issuer, the audience and the
  expiry of each token, against the provider's public keys. It keeps no session. See
  [spring-resource-server.md](spring-resource-server.md).
- **Company staff:** Entra ID, Google Workspace, Okta or Keycloak.
- **Outside users:** a hosted account service such as Auth0, Amazon Cognito, Firebase Auth or Clerk.
  The app code is the same. Only the issuer and the client settings change.

## Where roles come from

Choose one, and write it in the ADR:

- **Provider claims.** The provider puts groups or roles in the token (for example a `roles` or
  `groups` claim). Good when the company already manages groups in the provider.
- **An app table.** The app maps the user id (the token `sub`, or an email that the provider
  verified) to a role in its own database. Good when the app owners assign roles in the app.
  The plan must say who assigns the first Admin, for example a configured list of emails.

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
