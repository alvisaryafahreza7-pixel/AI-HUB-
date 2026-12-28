# AI HUB — Core Product Scope

## Active product
AI HUB has only two primary areas:

1. **AI Chat** — a usable OpenAI-compatible chat experience with streaming replies, local conversation history, secure provider credentials, and embedded agent instructions.
2. **Device integrations** — Shizuku, Dhizuku, and Termux only.

## Device integration safety and current capability
- Shizuku: detect service/binder and permission state; request permission; run the fixed read-only identity diagnostic.
- Dhizuku: detect connection/permission; request permission; inspect Device Owner metadata and delegated scopes.
- Termux: detect installation and run the fixed read-only identity diagnostic through the Termux RUN_COMMAND API.
- No arbitrary shell input, destructive operation, or DPM mutation is enabled by this scope change. Such actions need a separate narrowly scoped implementation, user confirmation, and tests.

## Removed from the primary UI
Launcher, overview dashboard, agent/task workspaces, MCP registry, A2A, browser, voice tools, cloud services, reminders, phone personalization, and general permission dashboards are not part of the active product navigation. Existing implementation files are retained temporarily to avoid breaking shared dependencies; they are not promoted as current product features. A later dependency-audited cleanup can delete truly unused code safely.

## Release acceptance criteria
- App opens directly into AI Chat.
- Provider settings can be opened from chat settings and saved securely.
- Chat sends a request to a configured provider and renders the streamed response.
- Chat history survives app restart.
- Device tab exposes only Shizuku, Dhizuku, and Termux.
- Each integration reports truthful installed/connected/permission state.
- Existing fixed read-only diagnostics remain bounded and user-triggered.
- Unit tests, Android lint, and release APK build/signature verification pass.
- OPPO A17 / Android 12 device verification is still required; CI alone does not prove OEM-specific integration behavior.
