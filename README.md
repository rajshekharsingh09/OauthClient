# OAuth2 Client (Spring Boot SSO)

Spring Boot application that acts as an **OAuth2 / OIDC client** with a simple UI for testing SSO against any compatible Identity Provider (Keycloak, Auth0, Okta, Google, etc.).

- **Port:** 9001  
- **Login:** OAuth2 Authorization Code + OpenID Connect  
- **UI:** Thymeleaf pages for home, login, and user profile after SSO  

## Quick start

```bash
./mvnw spring-boot:run
```

Open [http://localhost:9001](http://localhost:9001). Click **Login with SSO** to start the OAuth2 flow.

## Configure your Identity Provider

### Manual endpoints (default – for non-standard IDPs)

If your IDP does **not** support standard OIDC discovery, set these in `application.yml` or as environment variables:

| Env var | Description |
|---------|-------------|
| `OAUTH_CLIENT_ID` | Client ID from your IDP |
| `OAUTH_CLIENT_SECRET` | Client secret |
| `OAUTH_AUTHORIZATION_URI` | **Authorization endpoint** (e.g. `https://idp.example.com/oauth/authorize`) |
| `OAUTH_TOKEN_URI` | **Token endpoint** (e.g. `https://idp.example.com/oauth/token`) |
| `OAUTH_USER_INFO_URI` | **User Info endpoint** (e.g. `https://idp.example.com/oauth/userinfo`) |
| `OAUTH_REDIRECT_URI` | Optional; default `http://localhost:9001/login/oauth2/code/oidc` |

Example:

```bash
export OAUTH_CLIENT_ID=my-client
export OAUTH_CLIENT_SECRET=my-secret
export OAUTH_AUTHORIZATION_URI=https://local.miniorange.in/broker/login/oauth/1/authorize
export OAUTH_TOKEN_URI=https://local.miniorange.in/broker/login/oauth/1/token
export OAUTH_USER_INFO_URI=https://local.miniorange.in/broker/login/oauth/1/userinfo
./mvnw spring-boot:run
```

Or in `application.yml`:

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          oidc:
            client-id: my-client
            client-secret: my-secret
        provider:
          oidc:
            authorization-uri: https://your-idp.com/oauth/authorize
            token-uri: https://your-idp.com/oauth/token
            user-info-uri: https://your-idp.com/oauth/userinfo
```

### Standard OIDC discovery (optional)

If your IDP supports discovery (Keycloak, Auth0, Okta), use profile `oidc` and set only the issuer:

```bash
spring.profiles.active=oidc
OAUTH_ISSUER_URI=https://your-idp.com/realms/your-realm
```

### Self-signed or internal SSL certificates (e.g. PKIX path building failed)

If your IDP uses HTTPS with a self-signed or internal CA certificate, the JVM may reject the connection when exchanging the authorization code for tokens.

**Option A – Relax SSL for OAuth2 (dev only):** set `app.oauth2.relax-ssl: true` in `application.yml` or `OAUTH_RELAX_SSL=true`. Do not use in production.

**Option B – Add the IDP certificate to the JVM truststore** (recommended for production).

### Redirect URI to register in your IDP

Register this exact redirect URI in your IdP’s client settings:

```text
http://localhost:9001/login/oauth2/code/oidc
```

## UI and SSO flow

- **`/`** – Home with “Login with SSO” button.  
- **`/login`** – Same login entry (redirects to IDP).  
- **`/user`** – After SSO: profile (name, email, subject) and ID token claims.  
- **`/api/me`** – JSON with current user (for API testing).  
- **Logout** – Form on `/user` posts to `/logout` and returns to home.

## Build

```bash
./mvnw clean package
java -jar target/oauth-client-1.0.0-SNAPSHOT.jar
```

## Requirements

- Java 17+
- Maven 3.6+
