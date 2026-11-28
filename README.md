# Vyapaar AI

**An AI business partner for Indian SMEs:** a native Android app plus a secure backend, built around five specialist AI agents and one Boss Agent you can talk to.

Vyapaar AI turns a shop's own sales, inventory, supplier and receivables data into decisions. It does three things:

- tells the owner how the business is doing;
- checks competitor prices on the live web;
- simulates "what if I raise prices 10%?".

It can also place real AI voice calls to collect dues, follow up with suppliers, or walk the owner through pending ledger entries.

> Built for a hackathon. Kotlin + Jetpack Compose (Material 3) Android app, Python FastAPI backend, Databricks / Anakin / Bolna / ElevenLabs integrations.

---

## The agents

| Agent | What it does | Powered by |
|---|---|---|
| **AI Advisor (Boss Agent)** | Talk or type. Understands the question, delegates to the right specialist and answers with real numbers. Voice mode streams a live conversation. | ElevenLabs Conversational AI + backend router |
| **Price Advisor** | Searches the web for competitor prices of your product, extracts only prices actually present in the results, and compares them with your price (min / avg / max, % gap, sources linked). | Anakin |
| **Growth Simulator** | What-if on your real sales: change price by ±x% (all products or one category) and see the estimated revenue, gross-profit and margin impact. Elasticity is derived from your own price-change history; results are always labelled as estimates and list their assumptions. | Business data (Databricks / aligned dataset) |
| **Supplier Intelligence: Aarav** | Supplier list, reliability, spend, purchase orders, low-stock items and interaction history. "Call via Aarav" places a PO follow-up call. | Bolna voice agent |
| **Collection Agent: Meera** | Overdue invoices ranked by risk, with customer risk profile and follow-up history. "Call via Meera" places a payment follow-up call and tracks the outcome. | Bolna voice agent |
| **Ledger Agent: Priya** | Books summary (sales, purchases, expenses, net) and pending entries. "Ask Priya to call me" has Priya call the owner to update the books. | Bolna voice agent |

There is also an **Approvals** queue (actions proposed by agents that need the owner's OK) and a **Calls** centre that tracks every Bolna call until it completes and shows the transcript.

**Merchant AI Box**, a separate Raspberry Pi 4 voice device, is planned as another interface to the same backend and agents. It is not part of this repository yet.

---

## Architecture

```
┌──────────────────────────┐        HTTPS/JSON         ┌───────────────────────────────┐
│  Android app (Kotlin)    │  ───────────────────────▶ │  Backend (FastAPI, Python)    │
│  Jetpack Compose + M3    │                           │  holds ALL API keys (.env)    │
│  MVVM · Retrofit · Flow  │  ◀── ws_url / data ────── │                               │
└─────────────┬────────────┘                           │  ├─ Databricks SQL / dataset  │
              │ WebSocket (voice, no key in app)       │  ├─ Anakin  /v1/search        │
              ▼                                        │  ├─ Bolna   /call, /executions│
     ElevenLabs Conversational AI                      │  └─ ElevenLabs signed URL     │
                                                       └───────────────────────────────┘
```

- **No secrets ship in the APK.** The app only knows the backend URL. The backend gives out the ElevenLabs WebSocket URL (public agent, or a signed URL when an API key is set).
- **No fabricated data.** Every number comes from the dataset or Databricks, competitor prices come only from Anakin results, and simulations are explicitly marked as estimates.
- **Calls need explicit confirmation.** Each call opens a sheet that previews exactly what the agent will be told. Dataset phone numbers (synthetic) are blocked from dialling.

### Repository layout

```
app/                         Android app (com.vyapaar.ai)
  src/main/java/com/vyapaar/ai/
    MainActivity.kt          Application, DI container, navigation, bottom nav
    data/                    Models (Gson), Retrofit API, Repository, SessionStore
    ui/theme/                Colours, Plus Jakarta Sans typography, M3 theme
    ui/components/           Header, KPI cards, chips, hatched band chart, pill nav, states
    ui/screens/              Login, Dashboard, Agents, Price, Growth, Suppliers,
                             Collections, Ledger, Calls, Approvals, Advisor, Profile
    voice/ElevenLabsVoice.kt ElevenLabs WebSocket client (AudioRecord / AudioTrack)
backend/
  app/main.py                FastAPI app: all endpoints + agent router
  scripts/align_dataset.py   Date alignment of the demo dataset
  .env.example               Configuration template (copy to .env)
datasets/                    Original demo CSVs + README (schema)
  aligned/                   Date-aligned copy used by the backend (+ alignment_log.json)
docs/                        Build checklist, UI reference
implementation-plan.md       Full design / plan
README-TESTING.md            Quick test guide for the debug APK
```

---

## Getting started

### 1. Backend

Requirements: Python 3.11+.

```bash
cd backend
pip install -r requirements.txt
cp .env.example .env        # then fill in your keys (see table below)
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

On Windows you can double-click `backend/run_backend.bat`. Check http://localhost:8000/api/health.

| Variable | Needed for |
|---|---|
| `ANAKIN_API_KEY` | Price Advisor |
| `BOLNA_API_KEY`, `BOLNA_AGENT_MEERA_COLLECTIONS`, `BOLNA_AGENT_AARAV_SUPPLIER`, `BOLNA_AGENT_PRIYA_LEDGER` | Voice calls |
| `BOLNA_FROM_PHONE_NUMBER` | Caller ID (a number bought or connected in your Bolna account) |
| `DEFAULT_TEST_PHONE` | Number pre-filled in the call sheet |
| `ELEVENLABS_AGENT_ID` | AI Advisor voice |
| `ELEVENLABS_API_KEY` | Optional; only needed for private agents (signed URL) |
| `DATABRICKS_HOST`, `DATABRICKS_TOKEN`, `DATABRICKS_WAREHOUSE_ID`, `DATABRICKS_CATALOG`, `DATABRICKS_SCHEMA` | Live data from Databricks |
| `BACKEND_PUBLIC_URL` | Optional; Bolna webhook (e.g. an ngrok URL) |

If the Databricks variables are not set, the backend serves the date-aligned demo dataset in `datasets/aligned/`. `/api/health` and the app's Profile screen always show which source is in use.

### 2. Android app

Requirements: Android Studio (JDK 17+), Android SDK 35.

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

You can also open the folder in Android Studio and press Run. A pre-built debug APK is attached to the repository's **Releases**.

When you sign in, enter any name and email (demo login, no password). Then set the server URL:

- **Phone on the same Wi-Fi as the PC:** `http://<PC-LAN-IP>:8000/`
- **Emulator:** `http://10.0.2.2:8000/`

You can change the URL later under Profile. The default is set in `app/build.gradle.kts` (`DEFAULT_API_BASE_URL`).

---

## Backend API (summary)

| Method & path | Purpose |
|---|---|
| `GET /api/health`, `GET /api/meta` | Status, data source, integrations |
| `POST /api/auth/login` | Demo login (name + email) |
| `GET /api/dashboard?period=all\|weekly\|daily` | KPIs, sales series, top products, agents |
| `GET /api/products`, `/api/products/{id}` | Products with cost basis and price history |
| `POST /api/price-advisor/research`, `GET /api/price-advisor/history` | Anakin competitor-price research |
| `GET /api/growth/baseline`, `POST /api/growth/simulate` | What-if simulation |
| `GET /api/suppliers`, `/api/suppliers/{id}` | Supplier intelligence |
| `GET /api/collections`, `/api/collections/{invoice}` | Receivables and risk |
| `GET /api/ledger` | Books summary and pending entries |
| `GET /api/approvals`, `POST /api/approvals/{id}` | Agent action approvals |
| `POST /api/calls/preview`, `POST /api/calls`, `GET /api/calls[/{id}]` | Bolna calls (explicit confirm) and status |
| `POST /api/webhooks/bolna` | Bolna status webhook |
| `GET /api/advisor/session`, `GET /api/advisor/context`, `POST /api/advisor/chat` | Boss Agent voice session, briefing and text router |

---

## About the demo data

`datasets/` holds a synthetic SME dataset: 19 tables covering sales, invoices, customers, suppliers, purchase orders, inventory, expenses, collections and approvals. Its dates were older than "today", so `backend/scripts/align_dataset.py` shifts **every date by the same +432 days**. This makes the approval queue land on the current week. Amounts and records are unchanged. Derived fields (days overdue, risk-profile aggregates) are recomputed, and every change is logged in `datasets/aligned/alignment_log.json`. The originals are left untouched.

All customer and supplier phone numbers in the dataset are synthetic, and the backend refuses to dial them.

## Status and known limitations

- **Databricks:** live mode needs a personal access token (`dapi…`), a SQL warehouse ID and a schema. Until then, the aligned dataset is used.
- **Bolna:** calls need a phone number on the Bolna account. The call status is polled; the webhook needs a public URL.
- **Login:** demo only (hackathon scope); there is no real authentication.
- **AI Advisor chat:** the text router is rule-based (keyword intent → agent). Voice uses the ElevenLabs agent with a live business briefing.

## Tech stack

Kotlin 2.0 · Jetpack Compose (BOM 2024.09) · Material 3 · Navigation Compose · Lifecycle ViewModel / StateFlow · Retrofit 2.11 + Gson · OkHttp 4.12 (REST and WebSocket) · Python 3.12 · FastAPI · httpx · Databricks SQL Statements API · Anakin · Bolna · ElevenLabs Conversational AI.
