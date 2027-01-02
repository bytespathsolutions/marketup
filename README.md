# MarketUp — AI-Powered Social Media Marketing & Publishing Platform

[![Android](https://img.shields.io/badge/Android-Jetpack%20Compose%20%7C%20Kotlin-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Python](https://img.shields.io/badge/Backend-FastAPI%20%7C%20Python%203.12-3776AB?style=for-the-badge&logo=python&logoColor=white)](https://fastapi.tiangolo.com)
[![Node.js](https://img.shields.io/badge/Backend-Express%20%7C%20Node.js%2022-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)](https://expressjs.com)
[![Meta](https://img.shields.io/badge/Integrations-Meta%20Graph%20API%20v22.0-0668E1?style=for-the-badge&logo=meta&logoColor=white)](https://developers.facebook.com)
[![AWS Cognito](https://img.shields.io/badge/Auth-AWS%20Cognito%20OIDC-FF9900?style=for-the-badge&logo=amazon-aws&logoColor=white)](https://aws.amazon.com/cognito)

**MarketUp** is an end-to-end, AI-driven social media marketing and publishing platform tailored for small and medium-sized local businesses (SMBs) — including retail stores, restaurants, salons, gyms, real estate agencies, and service brands.

Business owners can complete a one-time brand identity setup, generate tailored captions, hashtags, CTAs, reel ideas, and visuals using **Google Gemini** and **Cloudflare Workers AI**, review/approve posts, and publish to **Instagram Professional Accounts** and **Facebook Pages** via separate OAuth 2.0 flows.

---

## 🏛️ System Architecture

```mermaid
graph TD
    subgraph Client [Android Mobile App - Jetpack Compose]
        UI[Material 3 UI & Floating Pill Nav]
        VM[ViewModels: Auth, Home, Business, Content, Publishing]
        Repo[Repositories & Jetpack DataStore]
        AppAuth[AppAuth SDK / OIDC]
    end

    subgraph Python_Backend [Python FastAPI Backend - Primary on Render]
        FastAPI[FastAPI Web Server]
        CognitoAuth[AWS Cognito RS256 JWKS Verifier]
        DB_Py[(CockroachDB / PostgreSQL via SQLAlchemy)]
        MetaOAuth[Separate Instagram & Facebook OAuth 2.0]
        PubService[Meta Publishing & Scheduler Service]
        AIService[Gemini Copy + Cloudflare Workers AI Image Pipeline]
        MediaHost[Public Media Host /public/media]
    end

    subgraph Node_Backend [Node.js Express Backend - Alternative]
        Express[Express Web Server]
        DB_JS[(better-sqlite3 / WAL Mode)]
        AIService_JS[Anthropic Claude / OpenAI / PresetEngine]
    end

    subgraph External_Services [External Cloud Platforms]
        AWS_Cognito[AWS Cognito User Pool]
        Gemini_API[Google Gemini API]
        CF_AI[Cloudflare Workers AI]
        Meta_Graph[Meta & Instagram Graph API v22.0]
    end

    UI --> VM
    VM --> Repo
    Repo --> AppAuth
    AppAuth <--> AWS_Cognito
    Repo <--> FastAPI
    Repo <--> Express
    FastAPI --> CognitoAuth
    FastAPI --> DB_Py
    FastAPI --> MetaOAuth
    FastAPI --> PubService
    FastAPI --> AIService
    AIService --> Gemini_API
    AIService --> CF_AI
    MetaOAuth <--> Meta_Graph
    PubService <--> Meta_Graph
    PubService --> MediaHost
    Express --> DB_JS
    Express --> AIService_JS
```

---

## ✨ Key Features

### 📱 Android Mobile Client (`com.bytespath.marketup`)
- **Modern Jetpack Compose UI**: Material 3 Design System with glassmorphic cards, floating pill bottom navigation, light/dark/system theme switching, and custom brand accent color selection.
- **One-Time Brand Onboarding**: Captures business details, sector/sub-sector, location, brand colors, personality, tone of voice, target audience, and preferred CTA.
- **AI Content Generation Studio**: Modal bottom sheet for entering campaign occasions, selecting post formats, choosing brand tones, and toggling hashtags, CTAs, and reel ideas.
- **Settings & API Key Management**: Dedicated Settings screen for theme, brand color, legal/security pages, and optional user-supplied Gemini API key management.
- **Post Approval & Publishing Hub**: Approve (`approved`) or reject (`rejected`) generated posts, connect **Instagram** and **Facebook** separately (displaying profile photos and usernames), publish immediately across selected channels, and inspect publishing history.
- **Guided Interactive Tour & Notification Listener**: First-time user spotlight tour (`AppTourOverlay`) and Android `NotificationListenerService`.

### 🐍 Python FastAPI Backend (`backend/backend/`)
- **AWS Cognito Integration**: RS256 JWT verification via remote JWKS (`cognito_sub` JIT user provisioning) and rate-limited account-linking challenge flows.
- **AI Content & Visual Generation (`ai_service.py`)**:
  - **Text & Art Direction**: Google Gemini (`gemini-2.5-flash`) generates multi-paragraph captions, hashtags, CTAs, reel ideas, and image prompts (with Cloudflare Llama 3.3 and template fallbacks).
  - **Image Generation**: Cloudflare Workers AI (`@cf/black-forest-labs/flux-1-schnell`) generates post visuals returned as base64 data URIs and persisted per user/business in the database.
- **Database Persistence (`db.py`)**: Supports **CockroachDB Cloud** (`sqlalchemy-cockroachdb`, auto-rewriting `postgresql://` to `cockroachdb://`), standard **PostgreSQL** (`psycopg2-binary`), and SQLite for local/in-memory testing.
- **Separate Instagram & Facebook OAuth 2.0**:
  - **Instagram Login**: `api.instagram.com` / `graph.instagram.com` (`/api/instagram/oauth/*`)
  - **Facebook Pages**: `facebook.com` / `graph.facebook.com` (`/api/facebook/oauth/*`)
  - **AES-256 Fernet Encryption**: Encrypts social access tokens at rest in `social_accounts`.
- **Meta Graph API v22.0 Publishing**:
  - **Instagram**: 3-step Container Workflow (`Create` → `Poll Status` → `Publish`).
  - **Facebook Pages**: Direct Photo Publishing API.
  - **Public Media Hosting & SSRF Validation**: Serves images at `/public/media/{filename}` and validates `https://` image URLs before sending to Meta.
- **Uptime & Diagnostics**: Supports both `GET` and `HEAD` on `/health` for uptime monitors, plus token-protected `/debug/database-check` and `/debug/gemini-check`.

### ⚡ Node.js Express Backend (`backend/backend-js/`)
- **Alternative ES Modules Stack**: Node 22, Express, and `better-sqlite3` in WAL mode with Anthropic Claude / OpenAI / `PresetEngine-v1`.

---

## 🛠️ Tech Stack & Dependencies

| Layer | Component / Tool | Details |
|---|---|---|
| **Android Client** | Kotlin, Jetpack Compose, Material 3 | `applicationId = "com.bytespath.marketup"`, Min SDK 26, Compile/Target SDK 36 |
| | Architecture & Jetpack | MVVM, Coroutines, StateFlow, Jetpack DataStore Preferences |
| | Networking & Auth | Retrofit 2, OkHttp 3, Kotlinx Serialization, AppAuth OIDC (`com.bytespath.marketup://oauth2redirect`) |
| | Image Loading | Coil Compose with SVG Decoder |
| **Python Backend** | Framework & Language | Python 3.12, FastAPI 0.115.0, Uvicorn 0.30.6 |
| | Database & ORM | SQLAlchemy 2.0.59, `sqlalchemy-cockroachdb` 2.0.4, `psycopg2-binary` 2.9.9, `aiosqlite` |
| | Security & Auth | AWS Cognito JWKS (RS256), `python-jose`, `bcrypt`, `cryptography` (Fernet AES-256) |
| | AI & Integrations | Google Gemini (`gemini-2.5-flash`), Cloudflare Workers AI (`flux-1-schnell` / `llama-3.3-70b`), Meta Graph API v22.0 |
| **Node.js Backend** | Runtime & Framework | Node.js 22 (ES Modules), Express 4, `better-sqlite3` |

---

## 📁 Repository Structure

```
marketup/
├── app/                                  # Android Application Codebase
│   ├── src/main/java/com/bytespath/marketplace/
│   │   ├── data/                         # Local DataStore, Repositories, Remote Retrofit APIs
│   │   ├── ui/                           # Compose Screens, ViewModels, Theme, Components
│   │   ├── MainActivity.kt               # Edge-to-Edge Shell & Floating Pill Bottom Nav
│   │   ├── MarketplaceApplication.kt     # Application Dependency Container
│   │   └── PhoneNotificationListener.kt  # Notification Listener Service
│   └── build.gradle.kts                  # Android Gradle Build Configuration
│
├── backend/                              # Python FastAPI Backend Implementation
│   └── backend/
│       ├── app/
│       │   ├── core/                     # Config, Cognito Auth, Deps, Meta Config, Token Encryption
│       │   ├── routers/                  # Auth, Business, AI Content, Meta OAuth, Publishing, Media
│       │   ├── services/                 # AI Service, Meta OAuth/Publishing, Scheduler, Image Hosting
│       │   ├── workers/                  # PublishingWorker (queue polling & execution)
│       │   ├── main.py                   # FastAPI Entrypoint, /health & /debug routes
│       │   ├── db.py                     # SQLAlchemy Engine (CockroachDB / PostgreSQL / SQLite)
│       │   ├── models.py                 # Core SQLAlchemy Models
│       │   └── meta_models.py            # SocialAccount, PublishJob, PublishingLog, OAuthNonce
│       ├── tests/                        # Pytest Suite
│       ├── requirements.txt              # Python Dependencies
│       └── README.md                     # Python Backend Setup Guide
│
├── backend-js/                           # Alternative Node.js Express Implementation
│   ├── src/                              # Express Routers, Services, SQLite Migrations
│   ├── package.json                      # Node.js Dependencies
│   └── README.md                         # Node.js Backend Setup Guide
│
└── render.yaml                           # Render Deployment Blueprint
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2) or higher with JDK 17+.
- **Python** 3.12 or higher (for Python backend).
- **Node.js** 22+ & npm (for Node.js backend, optional).

---

### 1. Running the Android Application

1. Open the repository root in **Android Studio**.
2. Sync Gradle and build (`./gradlew :app:assembleDebug`).
3. Launch an Android Emulator or connect a physical device (Android 8.0+).
4. Run the `:app` configuration.

> **Backend URL Configuration**: By default, builds connect to `https://marketup-api-python-gty7.onrender.com/`. To point debug builds to a local backend on your computer, pass:
> ```bash
> ./gradlew :app:assembleDebug -PmarketupApiBaseUrl=http://10.0.2.2:8000/
> ```

---

### 2. Setting Up the Python FastAPI Backend

```bash
cd backend/backend

# 1. Create and activate a virtual environment
python -m venv venv
source venv/bin/activate       # On Windows: venv\Scripts\activate

# 2. Install dependencies
pip install -r requirements.txt

# 3. Configure environment variables
cp .env.example .env
# Edit .env with DATABASE_URL, JWT_SECRET_KEY, ACCOUNT_LINK_SECRET,
# API_KEY (Gemini), CLOUDFLARE_ACCOUNT_ID, CLOUDFLARE_API_TOKEN,
# MEDIA_PUBLIC_BASE_URL, and Instagram/Facebook OAuth credentials.

# 4. Start the server
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```
Interactive Swagger API documentation is available at `http://localhost:8000/docs`.

---

### 3. Setting Up the Node.js Express Backend (Alternative)

```bash
cd backend/backend-js
npm install
cp .env.example .env
npm run dev
```

---

## 📡 Key API Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| `GET` / `HEAD` | `/health` | None | Uptime health check (`{"status": "ok"}`) |
| `POST` | `/auth/signup` | None | Registers user & issues JWT pair |
| `POST` | `/auth/login` | None | Authenticates credentials |
| `POST` | `/auth/cognito-login` | Cognito Token | JIT provisions user from verified AWS Cognito token |
| `POST` | `/auth/link/verify` | Cognito Token | Links existing email account to Cognito sub |
| `POST` | `/businesses` | Bearer JWT | Creates business profile |
| `GET` | `/businesses/me` | Bearer JWT | Fetches user's business profile |
| `POST` | `/ai/generate` | Bearer JWT | Generates post copy (Gemini) & image (Cloudflare Workers AI) |
| `GET` | `/businesses/me/posts` | Bearer JWT | Lists generated posts for the authenticated user's business |
| `GET` | `/api/instagram/oauth/authorize` | Bearer JWT | Returns signed Instagram Login OAuth URL |
| `GET` | `/api/facebook/oauth/authorize` | Bearer JWT | Returns signed Facebook Pages OAuth URL |
| `GET` | `/api/social/accounts` | Bearer JWT | Lists connected Facebook Pages & Instagram accounts |
| `POST` | `/api/social/publish-now` | Bearer JWT | Triggers instant publishing across selected channels |
| `POST` | `/api/social/schedule` | Bearer JWT | Schedules post for future publication |
| `GET` | `/api/social/jobs/{job_id}/stream-status` | Bearer JWT | SSE stream for real-time publishing status updates |
| `GET` | `/public/media/{filename}` | None | Serves hosted media images to Meta Graph API |

---

## 🧪 Testing & Verification

### Running Android Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Running Python Backend Tests
```bash
cd backend/backend
python -m pytest
```

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).
