# Full Digital Assistant (FDA): Reference Research & Target Architecture

Status: architecture/research baseline; this document does not claim that every capability is implemented.

## Product direction

AI HUB is one Android Full Digital Assistant, not a bundle of unrelated apps. Keep one top-level Commander role, one AI HUB Main Agent as execution coordinator, and optional specialists/tools behind explicit capability adapters. The Android app remains the user's control surface; model inference may use configured cloud providers. Do not require a separate PC for normal phone-side orchestration.

The exact ChatGPT conversation/session is not embedded or transferred into the APK. "ChatGPT Commander" is a persistent role contract in the app. Its model provider is configurable and independently authenticated.

## Reference projects reviewed

These projects are architectural references, not dependencies or code to copy wholesale:

| Project | Useful patterns for AI HUB | Important fit / caution |
| --- | --- | --- |
| [Droy](https://github.com/moonoops/Droy) | Separate companion chat and phone-task flows; conversation memory; user-visible task progress; voice; skills/MCP extension points. | Kotlin/Compose Android app; repository declares AGPL-3.0-only. Treat as product/architecture reference unless license compatibility is reviewed. |
| [Jarvis](https://github.com/judejulius/jarvis) | Voice loop, wake-word architecture, interruption/cancel, multi-model primary/fallback, deterministic fast commands, routines, user review before consequential actions. | GPL-3.0; accessibility-based phone control has privacy, policy, and device-permission implications. Avoid always-on listening by default; make listening opt-in and visible. |
| [PalmClaw](https://github.com/ModalityDance/PalmClaw) | On-device agent loop, sessions, context, persistent memory, skills/tools, typed device actions, schema/permission/confirmation boundaries. | AGPL-3.0. Good framework reference; assess license before code reuse or linking. |
| [Orbit Assistant](https://github.com/lpnovi/Orbit-Assistant) | System assistant entry point, optional screen context, full chat, routines, shortcuts/deck, attachments/documents, safe native Android actions. | MPL-2.0. Screen context must remain user-controlled; inspect exact file-level notices before any reuse. |
| [Jandal AI](https://github.com/NickMonrad/kernel-ai-assistant) | Brain–Memory–Action separation; deterministic intent routing; local memory and summaries; native Kotlin skills; offline-first storage. | Apache-2.0. On-device LLM inference is optional, not a requirement for this project's OPPO A17 target. |

Research links:
- Droy README: https://github.com/moonoops/Droy
- Jarvis README: https://github.com/judejulius/jarvis
- PalmClaw README: https://github.com/ModalityDance/PalmClaw
- Orbit README: https://github.com/lpnovi/Orbit-Assistant
- Jandal README: https://github.com/NickMonrad/kernel-ai-assistant

## Target architecture

1. **Commander role contract**
   - Top-level planner, priority setter, delegation policy, and outcome reviewer.
   - Must not claim direct ChatGPT session continuity.
   - Produces structured plans with goal, steps, required capabilities, risk, approval requirements, and verification criteria.
2. **Main Agent runtime**
   - The only default execution coordinator.
   - Converts an approved plan into bounded tool calls; maintains task state, cancellation, retries, and audit trace.
   - Uses specialist agents only for independent work where a real adapter is connected.
3. **Model gateway**
   - Provider-neutral OpenAI-compatible interface; model catalogue/test; per-provider capability metadata; timeout/retry/rate-limit handling; optional fallback.
   - Provider secrets stay in Android Keystore for personal direct-provider use, or on a trusted backend for shared/team deployment. Never hard-code keys in APK or source.
4. **Memory and knowledge**
   - Separate chat archive, user-approved durable memories, task history, and imported knowledge.
   - Retrieval must be relevance-bounded and transparent; allow inspect/edit/delete; no automatic sensitive inference.
   - Add summaries/semantic retrieval only with tests and clear provenance.
5. **Capability adapters**
   - Typed, allowlisted adapters for Android intents, Shizuku/Dhizuku, Termux, MCP, cloud APIs, browser, files, calendar, notifications, and external agents.
   - Every adapter declares availability, permissions, read/write/destructive risk, confirmation requirement, and result schema.
6. **Voice**
   - Push-to-talk first; streaming speech and TTS; interruption/cancel; optional wake phrase only after explicit opt-in and battery/privacy review.
7. **Automation**
   - Trigger → condition → approved action workflow with local scheduling, run history, pause/disable, and retry policy.
   - Consequential actions require confirmation; do not imply background execution when only a draft exists.
8. **Observability and safety**
   - Task timeline, tool trace, provider status, cost/usage estimates, cancellation, permission state, and clear success/failure.
   - External tool output is untrusted data. Deny-by-default for shell, arbitrary file writes, messages, purchases, account changes, and destructive operations unless an explicit approved workflow and adapter exist.

## Mapping to current AI HUB baseline

This mapping reflects source files reviewed while writing this document; it is not a device acceptance test.

| FDA area | Existing foundation | Remaining work before calling it complete |
| --- | --- | --- |
| Chat | Kilo streaming, local history, token/context selection | Provider abstraction and failover; attachments; robust conversation/session management; live runtime tests |
| Commander | CommanderRole system contract injected into chat | Structured plan/approval/review loop; bridge/runtime connection; tests proving hierarchy is used for execution, not just prompt text |
| Main Agent / specialists | Agent registry and task records | Actual bounded execution runtime; verified adapters; delegation and result aggregation |
| Memory | Local notes and relevance ranker | User-governed memory lifecycle; summaries and semantic retrieval; provenance and tests |
| Voice | Android speech recognizer + TTS | Better streaming conversation, interruption, language controls; optional wake-word design |
| Reminders / Calendar | Scheduled reminders; Calendar insert handoff | Reliable rescheduling/permission handling; routines and automation engine |
| Android | Shizuku/Dhizuku detection/request paths; Termux diagnostic; launcher | Typed device adapters, output capture, permission-specific actions, device testing; no unsupported claims about other apps |
| MCP | Streamable HTTP discovery and bounded read-only tool calls | Broader protocol coverage, per-tool consent/risk, trace, robust reconnect/session lifecycle |
| A2A / external agents | Registry placeholders | Real protocol implementation, identity/trust, capability negotiation, timeout/cancel, result validation |
| Cloud | Credential vault, provider registry, local task ledger, GitHub Actions status/build | Live provider adapters, Composio OAuth/actions, backend where needed, cost/usage accounting and remote execution |
| UI / launcher | Compose app navigation and searchable launcher with favorites/recent apps | FDA-wide information architecture, responsive polished screens, onboarding, accessibility, empty/error/loading states |
| Build / release | GitHub Actions tests/lint/debug APK pipeline | Stable green CI for latest commit, signed release process, artifact verification, OPPO A17 install and acceptance test |

## Implementation sequence and exit criteria

### Phase A — Reliable assistant core
- Finish Commander structured plan model and Main Agent task state machine.
- Keep chat history, memory, and task history separate.
- Add provider interface, capability-aware fallback, and cancellation.
- Exit: unit tests cover plan lifecycle, tool-call limits, cancellation, fallback, and no false completion claims.

### Phase B — Useful daily assistant
- Finish reminders/calendar handoff and implement routines with explicit triggers and run history.
- Add attachment/document ingestion with bounded local processing.
- Improve voice push-to-talk, TTS, and interruption.
- Exit: end-to-end tests verify saved reminders, calendar draft handoff, routine pause/cancel, and voice permission states.

### Phase C — Android action layer
- Build typed native actions first; then integrate Shizuku/Dhizuku/Termux only where documented APIs and permissions are verified.
- Use explicit confirmation for writes and sensitive actions; keep screen capture optional and user initiated.
- Exit: each action has a permission matrix, positive/negative tests, audit trace, and actual device verification.

### Phase D — MCP, A2A, and cloud
- Harden MCP server lifecycle and tool risk metadata.
- Implement A2A only against a documented protocol version and trusted endpoints.
- Add cloud/Composio adapters and backend only after selecting a real host and OAuth/security design.
- Exit: integration tests against sandbox/test accounts; credentials are never exposed in logs or APK resources; cost-bearing actions require approval.

### Phase E — UI, release, and device acceptance
- Consolidate navigation into one consistent FDA experience.
- Add onboarding, permission status, task timeline, settings, and accessibility checks.
- Run tests/lint/build, publish artifact, install and test on Android 12 OPPO A17.
- Exit: latest CI green, artifact downloadable, install/launch/chat/voice/reminder/permission flows verified on device, known limitations documented.

## Non-goals and constraints

- Do not copy third-party code or assets without checking exact license, notices, and compatibility with AI HUB's distribution model.
- Do not bundle all reference apps or run multiple competing agents by default.
- Do not require local large-model inference on low-memory phones; use cloud inference with a user-configured provider where appropriate.
- Do not make always-on microphone, screen observation, or accessibility automation default-on.
- Do not claim that an API key, provider registry entry, app package detection, or agent profile proves a working integration.
- Do not call FDA complete until the phase exit criteria and real-device acceptance checks pass.
