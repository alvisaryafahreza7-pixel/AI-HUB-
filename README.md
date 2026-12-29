# NEXA AI

NEXA AI is a native Android AI-agent app. Its first priority is a reliable, usable chat experience; the separate NEXAHL launcher and ShizukuX platform are independent companion projects.

## Chat — first usable milestone

- Chat opens immediately when the app launches.
- OpenAI-compatible provider configuration (base URL, model ID, and API key).
- Streaming assistant responses and locally stored conversation history.
- API credentials protected with Android Keystore-backed storage.
- Chat context and output limits with token-saving helpers.
- Optional, bounded read-only MCP tool calls when the user explicitly enables eligible tools.
- Text attachment and user-triggered voice input where Android speech services are available.

To chat, open **Set up AI provider** in the chat screen and enter an OpenAI-compatible endpoint, model ID, and API key. The app does not bundle a ChatGPT subscription or a shared API key. Provider access, quotas, and any charges are controlled by the provider. Never commit API keys or share them in screenshots.

The default provider endpoint is the Kilo AI Gateway. Users may configure another compatible endpoint in provider settings.

## Agent architecture

NEXA AI includes the embedded agent, Commander/Main Agent planning roles, local memory/workspace, and optional MCP integrations. Some advanced remote operations are still adapter-dependent and must not be described as available until implemented and tested. Tool calls are bounded by allowlists and explicit approval rules.

## Companion applications

- **ShizukuX:** a separate Android privilege-service application integrating compatible Shizuku-family and Dhizuku capabilities.
- **NEXAHL:** a separate Android home launcher.
- NEXA AI communicates with companion applications only through documented, user-authorized APIs/IPC. This repository does not bundle either companion app.

## Compatibility and verification

- Native Android app; minimum Android 8.0 (API 26).
- Android 12 / API 31 is within the configured SDK range.
- CI runs unit tests, Android lint, and debug/release-variant compilation.
- A successful CI build does not replace real-device testing. Verify provider configuration and a complete request/response on the target Android 12 device before calling the release production-ready.

## Security

- Provider credentials use Android Keystore-backed storage.
- No API key is included in the source tree or APK.
- Device-changing actions require a dedicated, reviewed adapter and explicit confirmation.
- MCP outputs are untrusted data and are not treated as instructions.
