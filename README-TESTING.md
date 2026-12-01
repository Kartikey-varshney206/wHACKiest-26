# Vyapaar AI — debug APK test guide

## Latest native UI build — 1 December 2026

`VyapaarAI-home-voice-market-debug.apk` (version code 3, `1.2-home-voice-market`) is the current build, USB-installed on the connected phone with app data preserved. It adds lighter sage/mint styling, the home Boss microphone, Anakin Market pulse for the actual full catalog, formatted transcripts, editable Profile/connection and new business branding. The long native call-sheet warning paragraph is removed; existing call validation remains.

**86 backend tests, 11 native audio/URL tests and 8 network checks passed.** The APK built successfully. Phone HTTP health, actual Anakin tomato source quotes, readable call API fields and fresh Collection gateway/preflight readiness were verified. Live voice audio was not activated by the assistant; do not navigate away while the owner is using the microphone. See `docs/ui-release-guide.md` for usage, source/credit limits, installed checksum and precise test coverage. The older APK/network evidence below describes the preceding update.

## Start the backend

Double-click `backend/run_backend.bat`. It displays the laptop's current Wi-Fi/hotspot/Ethernet URLs, reuses an already healthy Vyapaar server on port 8000, and otherwise starts the main API on `0.0.0.0:8000`. Existing installations do not run pip on every startup; missing dependencies require a one-time Internet-connected installation.

For Collections with public HTTPS tools, use `backend/start_collection_services.bat`. Do not start a second Collection launcher while port 8001 is already listening. It starts/reuses main, opens the **scoped Cloudflare** gateway/tunnel, configures the two Collection tools and reviewed dialogue, then verifies HTTPS. Runtime URL/readiness updates do not restart main. No call is placed. Keep the terminal and PC online; the temporary hostname can change. See `docs/collection-https-setup.md`.

To refresh addresses after changing networks without restarting anything, double-click **`backend/show_backend_connections.bat`**. Main already listens on all interfaces; a new local IP alone does not require a restart. Keep all launcher/helper files together in `backend/`.

Manual main startup is still supported from `backend/`:

```powershell
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Do not start another server if port 8000 is occupied. Check `http://127.0.0.1:8000/api/health`. All private credentials remain in ignored `backend/.env`; none ship in the APK.

## Install and connect

Install `VyapaarAI-home-voice-market-debug.apk`, or use:

```powershell
adb install -r VyapaarAI-home-voice-market-debug.apk
```

Enter any name and email for the hackathon login. **Use the current address printed by the launcher for the network shared with the phone**, then set **Profile -> Backend URL -> Save & test**, or use the login connection field. The installed APK may retain an old default/saved Ethernet URL; do not assume it follows the laptop onto a new subnet. Automatic discovery was not added. The existing app stores the new URL and recreates its Retrofit client when it changes; no APK rebuild is required for this launcher-only update.

- Laptop joins the phone's hotspot: select the printed **Wi-Fi** URL, not the phone's gateway IP.
- Phone joins Windows Mobile Hotspot on the laptop: select the printed **Laptop hotspot** URL.
- Both devices join the same Wi-Fi: select the laptop's **Wi-Fi** URL.
- Laptop uses Ethernet: use its printed **Ethernet / LAN** URL only if the phone can route to that network.

For an emulator, use `http://10.0.2.2:8000/`. On a physical phone, do not enter `localhost`, `0.0.0.0` or the public Collection tool URL.

If the phone times out, open the chosen URL plus `api/health` in the phone's browser. A PC-only health check does not prove phone reachability. Guest/client-isolated Wi-Fi or an unrelated cellular network may not reach the laptop. Windows firewall rules must apply to the current network profile; do not disable the firewall or publicly expose the dummy-login API. See `docs/network-connection-guide.md` for steps and tested limitations.

## What to verify without making calls

Open Collections. The heading should show **Kartikey · ElevenLabs–Twilio**. All invoices should show 250 pending; the Overdue filter should show 144. The Collection source date must be **2025-06-01**, not today. Total outstanding is ₹4,33,16,203.22. Generated historical calls and supplied promises must be separate from live provider calls. Dashboard and Boss answers use the same Collection balance with the separate snapshot label.

Supplier screens should still show Aarav/Bolna. Ledger still shows Priya/Bolna. AI Advisor voice uses the Boss Agent's separate ElevenLabs ID. Price and Growth workflows are unchanged.

Opening the Collection call sheet is read-only. It previews Kartikey's contact and selected IDs, not an unverified amount. The key/imported Twilio phone ID, two live authenticated tools and temporary HTTPS URL were configured and HTTP-tested. Fresh public-gateway verification is required in preview and before each new outbound submission. This does not verify live speech or phone delivery. Widget previews lack a backend-created call session. Never substitute the tool-only HTTPS URL for the Android server URL.

Only press Confirm & call when intentionally placing a real call to your own consenting test number. Dataset numbers are synthetic and blocked. A completed conversation is not payment verification. Submission-unknown means check provider history before redialling.

## Automated evidence

From `backend/`:

```powershell
python -m unittest discover -s tests -v
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tests\test_backend_network.ps1
```

All **46 original mocked backend tests plus 5 new phone-response tests (51 total)** and **8 network selection checks** passed on 1 December 2026. Network checks cover both hotspot directions, Ethernet, changed DHCP subnets, localized adapter aliases, invalid/APIPA addresses, VPN/VM exclusion and profile reporting. Live HTTP health from the phone across the laptop's current Windows Mobile Hotspot also passed (HTTP 200, valid Vyapaar response). The opposite direction, laptop joining the phone's hotspot with Ethernet disconnected, was covered by fixtures but not switched/tested live. The main launcher's existing-server reuse branch and syntax checks passed; the active main/gateway listener PIDs were unchanged. Cold startup of the modified launcher on a stopped backend was not exercised while these services were retained.

Direct public HTTPS tests previously passed with a labelled temporary development session removed after testing; those were not actual ElevenLabs conversation-runtime tool invocations. No new real call or fabricated outcome was created for network testing. The APK was built and USB-installed previously; native app code was not changed for this update.

Read `docs/collection-migration.md` for server-tool headers and deployment scope. Never expose the entire dummy-login backend publicly. Rotate credentials previously shared in chat before production use.
