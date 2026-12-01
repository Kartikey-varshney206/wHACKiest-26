# Vyapaar AI

**An AI business partner for Indian SMEs:** a native Android app and backend built around four specialist agents and one conversational Boss Agent, with Priya supporting the additional Ledger workflow.

Vyapaar AI turns a shop's own sales, inventory, supplier and receivables data into decisions. It does three things:

- tells the owner how the business is doing;
- checks competitor prices on the live web;
- simulates "what if I raise prices 10%?".

It can also place real AI voice calls to collect dues, follow up with suppliers, or walk the owner through pending ledger entries.

> Built for a hackathon. Kotlin + Jetpack Compose (Material 3) Android app, Python FastAPI backend, Databricks / Anakin / Bolna / ElevenLabs integrations.

---

## Current Android release — v1.4

The native Excel update adds **Home → Excel Files**, separate collection promises/installments, supplier quotes and cached Anakin prices, automatic after-call backend updates and hash-verified phone downloads with offline Open/Share/Save-copy access. Android 10+ maintains copies in Downloads/VyapaarAI. The original greens, white/mint navbar, animated splash and Ledger notes remain. See the [v1.4 Excel release guide](docs/live-excel-release-guide.md); the previous APK remains at [v1.3 splash and Ledger release](https://github.com/Kartikey-varshney206/Manus-AI/releases/tag/v1.3-splash-ledger).

Updates depend on the backend staying online, provider transcripts becoming available and phone connectivity. Reports record promises and quoted rates, not verified payment receipts or approved cost changes. Original datasets and Databricks are not overwritten, and no paid Anakin refresh or outbound call is triggered by opening Excel.

The pre-change source and v1.2 APK were backed up first at commit `ad345e757d596446dbef264560f8b6d6879056de` and [release v1.2](https://github.com/Kartikey-varshney206/Manus-AI/releases/tag/v1.2-home-voice-market). Credentials and private runtime records are excluded from Git.

## The agents

| Agent | What it does | Powered by |
|---|---|---|
| **AI Advisor (Boss Agent)** | Talk or type. Understands the question, delegates to the right specialist and answers with real numbers. Voice mode streams a live conversation. | ElevenLabs Conversational AI + backend router |
| **Price Advisor** | Searches the web for competitor prices of your product, extracts only prices actually present in the results, and compares them with your price (min / avg / max, % gap, sources linked). | Anakin |
| **Growth Simulator** | What-if on your real sales: change price by ±x% (all products or one category) and see the estimated revenue, gross-profit and margin impact. Elasticity is derived from your own price-change history; results are always labelled as estimates and list their assumptions. | Business data (Databricks / aligned dataset) |
| **Supplier Intelligence: Aarav** | Supplier list, reliability, spend, purchase orders, low-stock items and interaction history. "Call via Aarav" places a PO follow-up call. | Bolna voice agent |
| **Collection Agent: Kartikey** | Supplied Collection snapshot, risk, promises and histories. Calls record customer reports; no payment/settlement is automatically verified or approved. | ElevenLabs native Twilio integration |
| **Ledger Agent: Priya** | Books summary and pending entries. Explicit caller/Boss receivable statements become New entries marked Needs review; no financial balance is automatically changed. Priya can call the owner to walk through the Ledger. | Bolna voice agent + backend Ledger notes |

There is also an **Approvals** queue (actions proposed by agents that need the owner's OK) and a **Calls** centre that polls ElevenLabs or Bolna according to the saved provider. Legacy Bolna Collection records retain Bolna polling. See [Collection migration and setup](docs/collection-migration.md) and the [reviewed Kartikey prompt](docs/collection-agent-system-prompt.md). The provider migration is implemented locally; live Collection calling remains blocked until credentials, an imported Twilio phone ID and the authenticated server tools are configured.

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
  app/collection_data.py     Read-only Collection Markdown repository + validation
  app/collection_tools.py    Authenticated call-scoped context/outcome tools
  app/elevenlabs_collection.py ElevenLabs native Twilio submission + polling
  scripts/import_collection_snapshot.py  Byte-preserving Collection import
  tests/                     Mocked-provider regression tests
  scripts/align_dataset.py   Date alignment of the demo dataset
  .env.example               Configuration template (copy to .env)
datasets/                    Original demo CSVs + README (schema)
  aligned/                   Date-aligned copy used by the backend (+ alignment_log.json)
  collections/               Owner-supplied snapshot (local; excluded from Git)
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
| `BOLNA_API_KEY`, `BOLNA_AGENT_AARAV_SUPPLIER`, `BOLNA_AGENT_PRIYA_LEDGER` | Supplier / Ledger voice calls |
| `BOLNA_FROM_PHONE_NUMBER` | Caller ID (a number bought or connected in your Bolna account) |
| `DEFAULT_TEST_PHONE` | Number pre-filled in the call sheet |
| `ELEVENLABS_AGENT_ID` | AI Advisor voice |
| `ELEVENLABS_API_KEY` | Boss signed URL; fallback key for Collection API |
| `ELEVENLABS_COLLECTION_AGENT_ID`, `ELEVENLABS_COLLECTION_API_KEY`, `ELEVENLABS_COLLECTION_PHONE_NUMBER_ID` | Separate Collection agent/key/imported Twilio number ID |
| `COLLECTION_TOOL_API_KEY`, `COLLECTION_TOOLS_PUBLIC_URL`, `ELEVENLABS_COLLECTION_TOOLS_READY` | Authenticated Collection tools and readiness gate |
| `DATABRICKS_HOST`, `DATABRICKS_TOKEN`, `DATABRICKS_WAREHOUSE_ID`, `DATABRICKS_CATALOG`, `DATABRICKS_SCHEMA` | Live data from Databricks |
| `BACKEND_PUBLIC_URL` | Optional; Bolna webhook (e.g. an ngrok URL) |

If Databricks is not configured, non-Collection data uses `datasets/aligned/`. Collections uses the separate supplied historical snapshot in `datasets/collections/snapshot-2025-06-01/`. Import the owner's ten Markdown files using `python backend/scripts/import_collection_snapshot.py --source "path/to/collections_agent"` from the repository root. Those files are not published to Git by default; missing Collection data fails explicitly instead of reverting to old receivables. Health/Profile report configuration presence, not verified live connectivity.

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
| `GET /api/collections`, `/api/collections/{invoice}`, `/api/collections/summary` | New snapshot, histories, aging, policy/templates and validation |
| `POST /api/collection-tools/get_collection_context`, `/api/collection-tools/record_collection_outcome` | Authenticated call-scoped tools; reports do not change financial records |
| `GET /api/ledger` | Books summary and pending entries |
| `GET /api/approvals`, `POST /api/approvals/{id}` | Agent action approvals |
| `POST /api/calls/preview`, `POST /api/calls`, `GET /api/calls[/{id}]` | Provider-specific calls (explicit confirm) and status |
| `POST /api/webhooks/bolna` | Bolna status webhook |
| `GET /api/advisor/session`, `GET /api/advisor/context`, `POST /api/advisor/chat` | Boss Agent voice session, briefing and text router |

---

## About the demo data

`datasets/` holds a synthetic SME dataset: 19 tables covering sales, invoices, customers, suppliers, purchase orders, inventory, expenses, collections and approvals. Its dates were older than "today", so `backend/scripts/align_dataset.py` shifts **every date by the same +432 days**. This makes the approval queue land on the current week. Amounts and records are unchanged. Derived fields (days overdue, risk-profile aggregates) are recomputed, and every change is logged in `datasets/aligned/alignment_log.json`. The originals are left untouched.

All customer and supplier phone numbers in the dataset are synthetic, and the backend refuses to dial them.

Collections now uses ten different supplied Markdown datasets with an unchanged **2025-06-01** snapshot: 250 pending invoices, 144 overdue, total outstanding ₹4,33,16,203.22. Generated payments/call logs and later follow-ups are explicitly labelled, not treated as current live financial records. Dashboard and Boss Collection figures share this source; sales and ledger retain their original source. See `docs/collection-data-validation.json` for schema, origins, hashes and validation results.

## Status and known limitations

- **Databricks:** live mode needs a personal access token (`dapi…`), a SQL warehouse ID and a schema. Until then, the aligned dataset is used.
- **Bolna:** calls need a phone number on the Bolna account. The call status is polled; the webhook needs a public URL.
- **Collections:** ElevenLabs adapter and tools are locally implemented and mocked-provider tested. No live call or saved agent prompt has been tested. A valid key, imported Twilio phone ID and authenticated HTTPS tool setup are still required.
- **Public exposure:** do not expose the whole dummy-login API. Deploy only `app.main:collection_tool_app` for the authenticated Collection tools; see the migration guide. JSON state is development-only, not transactional production storage.
- **Login:** demo only (hackathon scope); there is no real authentication.
- **AI Advisor chat:** the text router is rule-based (keyword intent → agent). Voice uses the ElevenLabs agent with a live business briefing.

## Tech stack

Kotlin 2.0 · Jetpack Compose (BOM 2024.09) · Material 3 · Navigation Compose · Lifecycle ViewModel / StateFlow · Retrofit 2.11 + Gson · OkHttp 4.12 (REST and WebSocket) · Python 3.12 · FastAPI · httpx · Databricks SQL Statements API · Anakin · Bolna · ElevenLabs Conversational AI.
