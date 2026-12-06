# EquipmentCare OAuth 2.0 Desktop Setup Guide

EquipmentCare uses standards-compliant direct browser loopback OAuth 2.0 / OIDC flows (`http://127.0.0.1:<ephemeral-port>/callback`) implemented in `com.equipmentcare.service.OAuthService`.

When configured, clicking **Continue with Google** or **Continue with GitHub** immediately launches your default system web browser to the official consent screen, verifies the authorization code (with PKCE and CSRF `state` validation), establishes your EquipmentCare session, and opens your role workspace.

Credentials are never hardcoded or logged. Configure either environment variables, JVM `-D` system properties, or a local `oauth.properties` file.

## Option 1: Quick Local File (`oauth.properties`)

1. Copy `oauth.properties.example` to `oauth.properties` in the project directory (or to `~/.equipmentcare/oauth.properties`).
2. Fill in your GitHub and/or Google OAuth client values (see below).
3. Restart EquipmentCare and use **Continue with Google** or **Continue with GitHub** on the login screen.

## Option 2: Environment Variables / JVM Properties

### GitHub OAuth 2.0
1. Create a GitHub OAuth App in **GitHub Settings → Developer settings → OAuth Apps**.
2. Set the Authorization callback URL to `http://127.0.0.1/callback`.
3. Set:
   - `EQUIPMENTCARE_GITHUB_CLIENT_ID` (`-Dequipmentcare.github.clientId=...`)
   - `EQUIPMENTCARE_GITHUB_CLIENT_SECRET` (`-Dequipmentcare.github.clientSecret=...`)

### Google OAuth 2.0 / OIDC (PKCE)
1. Create an **OAuth Client ID (Desktop app)** in Google Cloud Console.
2. Enable `openid email profile` scopes.
3. Set:
   - `EQUIPMENTCARE_GOOGLE_CLIENT_ID` (`-Dequipmentcare.google.clientId=...`)
   - `EQUIPMENTCARE_GOOGLE_CLIENT_SECRET` (`-Dequipmentcare.google.clientSecret=...`, optional for Desktop PKCE clients)

## Standard Email / Password Sign-In

Username/email and password authentication (`AuthService`), student self-registration (`RegisterController`), and password recovery (`PasswordResetService`) always work locally against SQLite without external OAuth configuration.
