# AI HUB

AI HUB is a native Android app focused on **AI chat** and three device integrations: **Shizuku, Dhizuku, and Termux**.

## Core features

### AI Chat
- OpenAI-compatible provider configuration (base URL, model, API key).
- Streaming assistant responses.
- Local conversation history.
- Provider credentials stored with Android Keystore-backed protection.
- Embedded agent instructions and bounded context handling.

### Device integrations
- **Shizuku:** service and permission status, permission request, and a fixed read-only identity diagnostic.
- **Dhizuku:** connection and permission status, permission request, and read-only inspection of Device Owner metadata/delegated scopes.
- **Termux:** installed status and a fixed read-only identity diagnostic through the Termux RUN_COMMAND API.

These are intentionally bounded integrations. The current diagnostics do not provide arbitrary shell access or unrestricted Device Policy Manager mutations. Device-changing actions must be implemented individually with explicit confirmation and tests.

## Out of scope
Launcher, dashboards, agent/task workspaces, MCP server management, A2A, browser tools, voice tools, cloud-service catalog, reminders, phone-personalization tools, and generic permission dashboards are not part of the active product UI. Their older source files are retained temporarily where needed to avoid breaking shared dependencies; they are not advertised as current core features.

## Compatibility
- Native Android app.
- Minimum Android 8.0 (API 26).
- Android 12 / API 31 is within the configured SDK range.
- Special-access behavior depends on Android version, OEM, and companion-app setup.
- Configure an OpenAI-compatible provider; a live ChatGPT session is not bundled in the APK.

## Build and verification
Android CI runs unit tests, lint, and a debug build. Signed releases are produced from version tags and must pass release verification. A successful CI build does not replace testing on the target phone.

## Security
- Provider credentials use Android Keystore-backed storage.
- Shizuku, Dhizuku, and Termux operations are user-triggered.
- Current shell diagnostics are fixed, read-only checks; no arbitrary command text is accepted.
- Do not commit API keys, signing keystores, or passwords.
