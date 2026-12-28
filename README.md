# AI HUB

AI HUB is a native Android assistant workspace. Version 1.0.0 is the first installable milestone; capabilities that are not implemented or connected are described as unavailable rather than implied to work.

## Version 1.0.0

- Native chat with the configured OpenAI-compatible provider, streamed responses, locally stored chat history, bounded context selection, and token-saving helpers.
- Separate embedded in-app agent conversation, provider-backed responses, bounded saved-memory context, and optional read-only MCP tools.
- Commander and Main Agent planning/review roles. The user remains the final authority; the current UI may require the user to review and manually send a handoff.
- Explicitly approved, bounded read-only MCP task execution. Device-changing and external write actions remain blocked unless a specific safe adapter is implemented and approved.
- Provider credentials protected by Android Keystore-backed storage.
- Android launcher app search, category grouping, favorites, recent apps, app details, and launch shortcuts.
- Android control shortcuts and a Permission Center that reports supported OS access states.
- Local reminders with battery-friendly, inexact Android alarms.
- Voice input and text-to-speech handoff where the device speech services are available.

## Compatibility

- Native Android application.
- Minimum Android version: Android 8.0 (API 26).
- Android 12 / API 31 devices are supported by the configured SDK range.
- Some system controls and special access features depend on the Android version and OEM behavior.
- Shizuku, Dhizuku, Termux, AndroidHarness, and external A2A connections must be configured and independently verified. An installed companion app does not mean the integration is connected.
- A live ChatGPT session/model is not bundled in the APK. Configure a supported provider in AI HUB.

## Build and tests

The Android CI workflow runs unit tests, Android lint, and builds a debug APK. The debug APK is for testing and is not the release artifact.

A signed release is created only from a version tag such as `v1.0.0`. The release workflow verifies tests and lint, builds the release APK, verifies its signature and alignment, calculates a SHA-256 checksum, and publishes a GitHub Release.

## Persistent release signing

Before creating the first release tag, configure these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded persistent JKS/PKCS12 keystore.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: signing key alias.
- `ANDROID_KEY_PASSWORD`: signing key password.

Generate the signing key once, keep a secure offline backup, and reuse exactly the same keystore for every future update. Never commit the keystore or passwords to the repository and never share them in chat. Losing the keystore prevents installing future updates over the existing app; a different key requires uninstalling the old app and loses its local data.

## Security

- API credentials are stored in Android Keystore-backed storage.
- Optional special Android access is not enabled automatically.
- MCP tool calls are limited by allowlists, bounded arguments/results, and read-only policies.
- A2A task sending requires explicit user approval.
- Do not expose arbitrary shell execution, unrestricted file access, or unreviewed external write actions.
- A phone-local MCP server is not directly reachable from a cloud Commander without a separately secured public HTTPS bridge.
