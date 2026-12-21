# MarketUp Pre-Production Hardening Report

This report records production requirements, infrastructure prerequisites, and security hardening items discovered during the implementation of MarketUp Phase 2 Meta Integration.

---

## 1. Infrastructure & Deployment Prerequisites

### A. Ephemeral Media Storage on Cloud PaaS (Render / Heroku)
- **Observation**: The backend uses `ImageHostingService` to save base64-generated post images locally to `./hosted_media/` so they are publicly accessible via `GET /public/media/{filename}` for Meta Graph API container creation and photo posting.
- **Production Requirement**: On containerized PaaS platforms (such as Render standard instances), the local filesystem is ephemeral and wiped upon container restart or redeploy.
- **Hardening Action**: Prior to production launch, mount a persistent disk volume to `/app/hosted_media` (or migrate media hosting to durable cloud object storage like AWS S3 or Cloudinary).

### B. Android App Links & Digital Asset Links
- **Observation**: OAuth callback confirmation uses Android App Links (`https://marketup-api-python-i9sq.onrender.com/oauth/complete`) with `android:autoVerify="true"`.
- **Production Requirement**: `autoVerify` is only a request; actual OS verification requires hosting a valid `/.well-known/assetlinks.json` file on the backend domain (`marketup-api-python-i9sq.onrender.com`) matching the Android application package name (`in.bytespath.marketplace`) and the release signing certificate SHA-256 fingerprint.
- **Hardening Action**: Generate release signing keystore, extract SHA-256 certificate fingerprint, populate `assetlinks.json`, and deploy it to the backend server.

### C. Environment Variables
- Ensure all production environments define:
  - `TOKEN_ENCRYPTION_KEY` (Fernet AES key)
  - `META_APP_ID` & `META_APP_SECRET`
  - `MEDIA_PUBLIC_BASE_URL=https://marketup-api-python-i9sq.onrender.com`
  - `ALLOW_LOCAL_IMAGE_DEV=false`

---

## 2. Security & Compliance
- **OAuth Nonces**: Stored in DB-backed `oauth_nonces` table, ensuring replay protection across process restarts and multi-instance deployments.
- **Token Security**: Meta Page Access Tokens are encrypted at rest using Fernet AES-128-CBC. OAuth confirmation tokens are hashed using SHA-256 (`oauth_connection_tokens` table) with short expiration (5 minutes).
- **Business Ownership Verification**: Callback routing enforces strict ownership checks (`business.user_id == user_id`), rejecting cross-user access attempts with HTTP 403 Forbidden.
