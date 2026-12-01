# Collection connection status — 1 December 2026

**Verified at approximately 20:38 IST:** the LAN backend is online, the Collection preview reports `can_call=true`, and its fresh public-gateway check succeeds. Both live ElevenLabs tools use `https://nirvana-vision-ben-bottles.trycloudflare.com`. Authenticated HTTPS invoice context returned 200 with snapshot-matching values. This supersedes the earlier SSH outage notices; it is an HTTP/configuration result, not a new successful phone-call claim.

Use **`http://172.1.51.193:8000/`** in the installed Android app. This Ethernet endpoint returned a healthy response. The Cloudflare origin is tool-only: do not use it as the Android backend URL. The phone still needs a route to the PC’s network. No Android code changed during this repair, so the installed Collections APK does not need replacement.

## What is repaired

The previous SSH connector issued a second hostname while staying alive. The old launcher retained the first URL, and both live tools returned HTTP 502, `no tunnel`. The failing invoice/customer pair exists in the supplied snapshot; the failure was not evidence of missing data.

The current connection uses a scoped Cloudflare gateway on loopback port 8001. This PC’s normal resolver failed for new Cloudflare hostnames although public DNS resolved them. The backend/setup clients now resolve only issued `*.trycloudflare.com` hostnames through encrypted public DNS, preserve the original HTTP Host/TLS server name, and keep certificate verification enabled. No Windows DNS, hosts file, firewall, personal SSH keys or permanent service were changed.

Kartikey’s live workflow now has one continuous Collection dialogue after its unconditional start. The conflicting Payment Discussion and Call Resolution self-transfers were consolidated into the reviewed root flow. Identity and convenience must precede a successful, matching context lookup. Tool errors do not trigger repeated lookup/logging loops or invented saving claims.

The launcher tracks the latest issued hostname, refreshes only its two owned webhook URLs on changes, and does not restart the main backend to reload transport status. Atomic readiness writes retry transient Windows sharing locks. The app’s preview and every new Collection submission perform a fresh public-gateway check; an unavailable gateway blocks submission before creating a call session or contacting the provider. The main LAN backend is running independently of the Collection supervisor.

## Preserved configuration and data

Collection agent: `agent_1101m8rhy7e0en79zrrf78bss6c7`. Imported Twilio phone ID: `phnum_0401m8r87s2cekgt5scbdrwj1sqt`. The backend-only Collection key is not reproduced here or in the APK. No additional Twilio auth token is required by this configured ElevenLabs adapter.

The two attached webhook IDs are unchanged: `get_collection_context` is `tool_7901m8rstez8f1r9btna8mdnw1w2`; `record_collection_outcome` is `tool_3801m8rstfyhejkrh7exepp91sgy`. They retain workspace-secret authentication, runtime `secret__collection_tool_token`, and backend-bound customer/invoice IDs. Their response timeout is now 10 seconds.

The exact first message remains `Namaste, kya main {{contact_name}} ji se baat kar raha hoon?`. The exact purpose/convenience question is retained. Voice, ASR, turn settings, LLM settings, knowledge-base attachments and unrelated utility definitions compare unchanged against the private pre-repair backup. The root prompt prohibits unrelated Twilio utilities in this Collection flow. Boss retains its separate ElevenLabs identity; Supplier/Aarav and Ledger/Priya remain on Bolna.

The ten original Markdown sources remain unchanged. The validated Collection snapshot is dated 2025-06-01 and contains 8,381 records, including 3,000 invoices and 250 pending invoices. It is historical demo data, not today’s verified debt. Dataset phone numbers remain blocked.

## Verification and remaining limits

All 46 provider-mocked regression tests pass. Public HTTPS checks returned main/docs 404, unauthenticated tools 401, identity/convenience rejection 403, authenticated context 200, non-writing development outcome rejection 422 and oversized request rejection 413. The temporary verification session was removed. Probe-session administration is authenticated and LAN-only; these sessions cannot write customer outcomes or remove real-call sessions.

The repair placed no phone call, saved no fabricated customer outcome and changed no financial source record. Previously failed outcome tools were not replayed as successful customer commitments. The final audit and HTTP tests do not establish post-repair speech quality, actual ElevenLabs-runtime webhook delivery or carrier performance. Make one intentional consenting test through the app before judging conversational responsiveness; do not blindly retry an unknown submission.

Keep the PC and retained service terminals online. The current services are retained by Manus for this session. For independent later testing, use `backend/start_collection_services.bat` only after the existing Collection supervisor/gateway has stopped. It defaults to Cloudflare; SSH remains an optional fallback. This is temporary development hosting, not guaranteed continuous uptime, Windows autostart or a production HTTPS deployment.

Details are in `collection-repair.md`, `collection-https-setup.md`, `collection-agent-system-prompt.md`, `collection-response-latency.md` and `collection-repair-verification.json`. Private keys, rollback agent files, sessions, logs and dataset snapshots remain excluded from Git. No new commit or push was performed.
