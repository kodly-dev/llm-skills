# Worked example: Microsoft Entra ID

Company staff sign in with their Entra ID accounts. The web gets an access token for the API, and the
API checks it. Admins assign app roles in Entra. The values below are settings, not secrets: a
browser app has no client secret.

## 1. Register the API

In the Entra admin center, **App registrations**, register one app for the API (for example
"Tasker API"), single tenant.

1. **Expose an API:** accept the Application ID URI `api://<api-client-id>`, and add the scope
   `access_as_user` (who can consent: admins and users).
2. **Manifest:** set `requestedAccessTokenVersion` to `2`. With `null` or `1`, Entra issues v1.0
   access tokens, whose issuer and audience differ from the values below, and Spring refuses them.
3. **App roles:** add the roles that the plan names, for example `Admin` and `Member`, with allowed
   member types Users/Groups. Admins assign people or groups to them in **Enterprise applications** >
   the API app > **Users and groups**. The roles appear in the access token `roles` claim.

## 2. Register the web app

Register a second app for the browser (for example "Tasker Web").

1. **Authentication:** add the platform **Single-page application** with the redirect URIs of each
   environment, for example `http://localhost:3000/auth/callback` and
   `https://<production host>/auth/callback`. Entra accepts only a redirect URI that matches a
   registered one exactly.
2. **API permissions:** add the API's `access_as_user` delegated permission. Grant admin consent if
   the tenant requires it.

## 3. API settings (Spring)

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://login.microsoftonline.com/<tenant-id>/v2.0
          audiences: <api-client-id>    # a v2.0 token's aud is the API client ID (a GUID)
app:
  auth:
    roles-claim: roles
```

Use the rest of [spring-resource-server.md](spring-resource-server.md) as written. Key users by issuer
and subject.

## 4. Web settings

```
VITE_AUTH_AUTHORITY=https://login.microsoftonline.com/<tenant-id>/v2.0
VITE_AUTH_CLIENT_ID=<web-client-id>
VITE_AUTH_SCOPE=api://<api-client-id>/access_as_user
```

The web requests `openid profile email` plus `VITE_AUTH_SCOPE`, so that Entra issues an access token
for the API. Without the API scope, sign-in works but the token cannot call the API. See
[react-pkce.md](react-pkce.md) for where each environment's values go.

## 5. Check after setup

- Signing in redirects to the tenant and back to `/auth/callback`.
- An API call with the token returns 200 for a user with the role, and 403 for a user without it.
- An API call without a token returns 401.
