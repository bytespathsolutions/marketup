# MarketUp — AI-Powered Social Media Marketing & Publishing Platform

[![Android](https://img.shields.io/badge/Android-Jetpack%20Compose%20%7C%20Kotlin-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Python](https://img.shields.io/badge/Backend-FastAPI%20%7C%20Python%203.12-3776AB?style=for-the-badge&logo=python&logoColor=white)](https://fastapi.tiangolo.com)
[![Node.js](https://img.shields.io/badge/Backend-Express%20%7C%20Node.js%2022-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)](https://expressjs.com)
[![Meta](https://img.shields.io/badge/Integrations-Meta%20Graph%20API%20v22.0-0668E1?style=for-the-badge&logo=meta&logoColor=white)](https://developers.facebook.com)
[![AWS Cognito](https://img.shields.io/badge/Auth-AWS%20Cognito%20OIDC-FF9900?style=for-the-badge&logo=amazon-aws&logoColor=white)](https://aws.amazon.com/cognito)

**MarketUp** is an end-to-end, AI-driven social media marketing and automated publishing platform tailored for small and medium-sized local businesses (SMBs) — including restaurants, bakeries, salons, gyms, retail stores, real estate agencies, and education centers.

The platform enables business owners to set up multi-step brand identity profiles, automatically generate context-aware copy and high-impact visual media using AI models (**SDXL Turbo**, **Gemini**, **Claude**, **OpenAI**), manage approval workflows, and automatically publish or schedule multi-channel posts to **Facebook Pages** and **Instagram Professional Accounts** with real-time status tracking and background worker retries.

---

## 🏛️ System Architecture

```mermaid
graph TD
    subgraph Client [Android Mobile App - Jetpack Compose]
        UI[Material 3 UI & Screens]
        VM[ViewModels: Auth, Home, Business, Content, Publishing]
        Repo[Repositories & Jetpack DataStore]
        AppAuth[AppAuth SDK / OIDC]
    end

    subgraph Python_Backend [Python FastAPI Backend - Primary]
        FastAPI[FastAPI Web Server]
        CognitoAuth[AWS Cognito RS256 JWKS Verifier]
        DB_Py[(SQLite / PostgreSQL via SQLAlchemy)]
        MetaOAuth[Meta OAuth 2.0 & Token Encryption]
        PubWorker[Background Publishing Worker Thread]
        AIService[AI Prompt Builder & SDXL Turbo Pipeline]
    end

    subgraph Node_Backend [Node.js Express Backend - Alternative]
        Express[Express Web Server]
        DB_JS[(better-sqlite3 / WAL Mode)]
        AIService_JS[Anthropic Claude / OpenAI / PresetEngine]
    end

    subgraph External_Services [External Cloud Platforms]
        AWS_Cognito[AWS Cognito User Pool]
        Meta_Graph[Meta Graph API v22.0]
        Colab_SDXL[Google Colab SDXL Turbo Server]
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
    FastAPI --> PubWorker
    FastAPI --> AIService
    MetaOAuth <--> Meta_Graph
    PubWorker <--> Meta_Graph
    AIService <--> Colab_SDXL
    Express --> DB_JS
    Express --> AIService_JS
```

---

## ✨ Key Features

### 📱 Android Mobile Client
- **Modern Jetpack Compose UI**: Material 3 Design System with glassmorphic cards, dynamic light/dark/system theme switching, custom brand accent color picker, and smooth animations.
- **Brand Onboarding Wizard**: Step-by-step wizard capturing business details, sector/sub-sector, location, brand colors, personality, tone of voice, target audience, and preferred call-to-action (CTA).
- **AI Content Generation Studio**: Modal bottom sheet allowing users to input campaign occasions, select post types (Promotional, Daily, Festival, Highlight), pick brand tones, and toggle hashtags, CTAs, and reel ideas.
- **Post Approval & Feed Management**: Review generated copy and visual media with options to Approve (`scheduled`), Reject (`rejected`), or view detailed post insights.
- **Social Media Publishing Hub**: Connect Meta accounts via OAuth 2.0, publish instantly across channels, schedule posts for future UTC timestamps, and monitor real-time status with Server-Sent Events (SSE).
- **Notification Listener**: Integrated Android `NotificationListenerService` that captures system notifications into a reactive local store.
- **Guided Interactive Tour**: Highlighting core app affordances for first-time users via spotlight overlays.

### 🐍 Python FastAPI Backend (Primary)
- **AWS Cognito Integration**: RS256 cryptographic JWT verification via remote JWKS with just-in-time (JIT) user provisioning and rate-limited account-linking challenge flows.
- **Meta Graph API v22.0 Engine**:
  - **Instagram Professional Accounts**: 3-step Container Workflow (`Create` $\rightarrow$ `Poll Status` $\rightarrow$ `Publish`).
  - **Facebook Pages**: Direct Photo Publishing API.
- **AES-256 Fernet Encryption**: Cryptographically secures Meta page and user access tokens at rest in the database.
- **Background Publishing Worker**: Multi-threaded queue execution with atomic job claiming (`claim_next_due_job`), retry handling, exponential backoff, and SSE status streaming (`/api/social/jobs/{id}/stream-status`).
- **Colab SDXL Turbo Integration**: Direct HTTP integration with Google Colab GPU runtimes for rapid visual media generation.

### ⚡ Node.js Express Backend (Alternative)
- **ES Modules Stack**: Built on Node 22, Express, and `better-sqlite3` in WAL mode.
- **Multi-Provider AI Orchestration**: Seamless failover across Anthropic Claude 3 SDK, OpenAI GPT-4, and rule-based `PresetEngine-v1`.

---

## 🛠️ Tech Stack & Dependencies

| Layer | Component / Tool | Details |
|---|---|---|
| **Android Client** | Kotlin, Jetpack Compose, Material 3 | Min SDK 26, Target SDK 35 |
| | Architecture & Jetpack | Clean MVVM, Coroutines, Flow, Jetpack DataStore Preferences |
| | Networking & Auth | Retrofit 2, OkHttp 3, Kotlinx Serialization, AppAuth OIDC |
| | Image Loading | Coil Compose with SVG Decoder |
| **Python Backend** | Framework & Language | Python 3.12, FastAPI, Uvicorn |
| | ORM & Security | SQLAlchemy, Pydantic v2, PyJWT / python-jose, Cryptography (Fernet AES-256) |
| | Auth & Cloud | AWS Cognito OIDC, Meta Graph API v22.0, Google Colab SDXL Turbo |
| **Node.js Backend** | Runtime & Framework | Node.js 22 (ES Modules), Express 4 |
| | Database & Auth | better-sqlite3 (WAL Mode), jsonwebtoken, bcryptjs |
| | AI SDKs | `@anthropic-ai/sdk`, OpenAI API, Pollinations.ai |

---

## 📁 Repository Structure

```
marketplace/
├── app/                                  # Android Application Codebase
│   ├── src/main/java/com/example/marketplace/
│   │   ├── data/                         # Local DataStore, Repositories, Remote Retrofit APIs
│   │   ├── ui/                           # Jetpack Compose Screens, ViewModels, Theme, Components
│   │   ├── MainActivity.kt               # Entrypoint & Edge-to-Edge Navigation Shell
│   │   ├── MarketplaceApplication.kt    # Application Singleton Class
│   │   └── PhoneNotificationListener.kt  # Notification Listener Service
│   └── build.gradle.kts                  # Android Gradle Build Configuration
│
├── backend/                              # Python FastAPI Backend Implementation
│   └── backend/
│       ├── app/
│       │   ├── core/                     # Cognito Auth, Meta Config, AES Token Encryption
│       │   ├── routers/                  # Auth, Business, AI Content, Meta OAuth, Publishing
│       │   ├── services/                 # AI Prompt Service, Meta OAuth, Meta Publishing Engine
│       │   ├── workers/                  # Background Publishing Queue Worker Thread
│       │   ├── main.py                   # FastAPI Application Entrypoint
│       │   ├── models.py                 # SQLAlchemy Data Models
│       │   └── meta_models.py            # Meta Accounts, Publish Jobs & Audit Logs
│       ├── tests/                        # Comprehensive Pytest Suite
│       └── README.md                     # Python Backend Setup Guide
│
└── backend-js/                           # Alternative Node.js Express Implementation
    ├── src/                              # Express Routers, Services, SQLite Migrations
    ├── package.json                      # Node.js Dependencies
    └── README.md                         # Node.js Backend Setup Guide
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2) or higher with JDK 17+.
- **Python** 3.12 or higher (for Python backend).
- **Node.js** 22+ & npm (for Node.js backend).

---

### 1. Running the Android Application

1. Open the repository root in **Android Studio**.
2. Sync the project with Gradle files (`./gradlew assembleDebug`).
3. Launch an Android Emulator or connect a physical device (Android 8.0+).
4. Run the `:app` configuration.

> **Local Backend Configuration**: By default, debug builds connect to the deployed Render API (`https://marketup-api-python-i9sq.onrender.com/`). To connect to a local backend instance on your computer, build with:
> ```bash
> ./gradlew :app:assembleDebug -PmarketupApiBaseUrl=http://10.0.2.2:8000/
> ```

---

### 2. Setting Up the Python FastAPI Backend

```bash
cd backend/backend

# 1. Create and activate a virtual environment
python3 -m venv venv
source venv/bin/activate       # On Windows: venv\Scripts\activate

# 2. Install dependencies
pip install -r requirements.txt

# 3. Configure environment variables
cp .env.example .env
# Edit .env and supply your JWT_SECRET_KEY, API_KEY, META credentials

# 4. Start the server
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```
Interactive Swagger API documentation is available at `http://localhost:8000/docs`.

---

### 3. Setting Up the Node.js Express Backend

```bash
cd backend/backend-js

# 1. Install dependencies
npm install

# 2. Configure environment variables
cp .env.example .env

# 3. Start development server
npm run dev
```
The Express server starts listening at `http://localhost:8000`.

---

## 🔑 Environment Variables Reference

### Python Backend (`backend/backend/.env`)

| Variable | Description | Default |
|---|---|---|
| `JWT_SECRET_KEY` | Secret key for signing internal access/refresh JWT tokens | `CHANGE_ME_IN_PRODUCTION` |
| `DATABASE_URL` | SQLAlchemy connection string | `sqlite:///./marketup.db` |
| `COGNITO_USER_POOL_ID` | AWS Cognito User Pool ID | `ap-southeast-2_OF9btlw6d` |
| `COGNITO_CLIENT_ID` | AWS Cognito App Client ID | `3sgl70i5v1fsvlp9qu1aa8it28` |
| `META_APP_ID` | Meta Developer Application ID | — |
| `META_APP_SECRET` | Meta Developer Application Secret | — |
| `META_REDIRECT_URI` | Meta OAuth Callback URL | `http://localhost:8000/api/meta/oauth/callback` |
| `COLAB_IMAGE_API_URL` | Google Colab SDXL Turbo endpoint | — |
| `COLAB_IMAGE_API_SECRET` | Bearer token for Colab image server | — |

---

## 📡 Key API Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| `POST` | `/auth/signup` | None | Registers user & issues JWT pair |
| `POST` | `/auth/login` | None | Authenticates credentials |
| `POST` | `/auth/cognito-login` | Cognito Token | JIT provisions user from verified AWS Cognito token |
| `POST` | `/auth/link/verify` | Cognito Token | Links existing email account to Cognito sub |
| `POST` | `/businesses` | Bearer JWT | Creates business profile |
| `GET` | `/businesses/me` | Bearer JWT | Fetches user's business profile |
| `POST` | `/ai/generate` | Bearer JWT | Generates post copy, hashtags, CTAs & SDXL Turbo image |
| `GET` | `/api/meta/oauth/authorize` | Bearer JWT | Returns signed Meta OAuth 2.0 URL |
| `GET` | `/api/social/accounts` | Bearer JWT | Lists connected Facebook Pages & Instagram accounts |
| `POST` | `/api/social/publish-now` | Bearer JWT | Triggers instant publishing across selected channels |
| `POST` | `/api/social/schedule` | Bearer JWT | Schedules post for future publication |
| `GET` | `/api/social/jobs/{id}/stream-status` | Bearer JWT | SSE stream for real-time publishing status updates |

---

## 🧪 Testing & Verification

### Running Android Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Running Python Backend Tests
```bash
cd backend/backend
pytest
```
The test suite includes mocks for Meta Graph APIs, Cognito JWKS validation, image URL security checks, and single-business profile constraint enforcement.

---

## 🤝 Contributing

Contributions are welcome! To contribute:
1. Fork the repository.
2. Create a feature branch (`git checkout -b feature/amazing-feature`).
3. Commit your changes (`git commit -m 'feat: Add amazing feature'`).
4. Push to the branch (`git push origin feature/amazing-feature`).
5. Open a Pull Request.

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).
