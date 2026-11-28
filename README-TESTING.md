# Vyapaar AI — debug APK test guide

## 1. Start the backend (on the PC)
Double-click `backend\run_backend.bat`, or run:

```
cd D:\AndroidStudio\AndroidStudioProjects\manaus\backend
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Check http://localhost:8000/api/health. All API keys stay in `backend\.env` and none are in the APK.

## 2. Install the APK
Copy `VyapaarAI-debug.apk` to the phone and install it (allow "install unknown apps"), or run `adb install -r VyapaarAI-debug.apk`.

## 3. Log in
Enter any name and email. The server URL defaults to `http://192.168.1.92:8000/`. The phone must be on the same Wi-Fi as the PC (HSR-QUAD). On an emulator, use `http://10.0.2.2:8000/`. If the PC's IP changes, edit the URL on the login screen or under Profile.

## What each screen uses
| Screen | Backend / service |
|---|---|
| Dashboard, Agents | Aligned dataset (`datasets/aligned`) or Databricks once a PAT is configured |
| Price Advisor | Anakin `/v1/search`, live; prices extracted only from returned text |
| Growth Simulator | Real sales + elasticity from 109 real price changes; labelled "Simulated estimate" |
| Suppliers → Call via Aarav | Bolna (real call after confirmation) |
| Collections → Call via Meera | Bolna (real call after confirmation) |
| Ledger → Ask Priya to call me | Bolna (real call after confirmation) |
| Calls | Polls Bolna `/executions/{id}` every 5 s while a call is active |
| AI Advisor, Chat | `/api/advisor/chat` router to the 5 agents |
| AI Advisor, Voice | ElevenLabs agent WebSocket (mic permission needed) |
| Approvals | approval_queue; approve/reject stored in `backend/state` |

## Known limitations
- Databricks needs a real `dapi…` personal access token, a SQL warehouse ID and a schema. The "Token ID" provided returns 401, so the local aligned dataset is used for now.
- The Bolna account has no phone number of its own, so calls may be rejected until a number is bought or connected in Bolna (`BOLNA_FROM_PHONE_NUMBER`).
- The Bolna webhook needs a public URL (`BACKEND_PUBLIC_URL`, e.g. ngrok); polling works without it.
- Dataset phone numbers are synthetic and blocked. The default test number is +916363077110.
- Rotate the API keys that were shared in chat after the hackathon.
