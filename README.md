# AI HUB

AI HUB is a native Android **Full Digital Assistant** project. The app brings together agent chat, provider configuration, task planning, Android utility surfaces, reminders, and carefully permissioned integrations.

> **Release status:** Version 1.0.0 is being prepared. Do not treat the repository's current development branch or a debug APK as a production release. See [the release checklist](docs/RELEASE-CHECKLIST.md).

## Project goals

- Provide an in-app Embedded Agent with persistent conversation history and bounded memory.
- Coordinate Commander planning and Main Agent review with clear user approval boundaries.
- Support configured AI providers and secure local credential storage.
- Connect to MCP tools using explicit allowlists and bounded, read-only execution where supported.
- Provide Android launcher, permission, control, customization, and reminder features.
- Keep integration status honest: installed, configured, connected, and tested are different states.

## Architecture at a glance

| Area | Responsibility |
|---|---|
| Agent core | Commander planning, Main Agent review, Embedded Agent runtime |
| Chat and memory | Conversation history and bounded context |
| Provider layer | OpenAI-compatible provider routing and credential storage |
| MCP / A2A | Tool discovery, policy checks, and approval-gated handoff |
| Android features | Launcher, permission center, controls, customization |
| Automation | Reminders and task foundations |

The current Kotlin source is concentrated in `app/src/main/java/com/aihub/app`. See [repository structure](docs/REPOSITORY-STRUCTURE.md) for the current layout and incremental modularization plan.

## Build locally

Requirements: JDK 17 and Android SDK compatible with the project Gradle configuration.

```bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon assembleDebug
```

The Android CI workflow runs unit tests and lint before packaging a debug APK. Debug artifacts are for development/testing, not the signed production release.

## Documentation

- [Repository structure](docs/REPOSITORY-STRUCTURE.md)
- [Feature status and integration boundaries](docs/FEATURE-STATUS.md)
- [Release checklist](docs/RELEASE-CHECKLIST.md)
- [Contributing guide](CONTRIBUTING.md)
- [Commander integration](docs/COMMANDER-INTEGRATION.md)
- [External cloud integration](docs/EXTERNAL-CLOUD-INTEGRATION.md)
- [Full Digital Assistant reference architecture](docs/FDA-REFERENCE-ARCHITECTURE.md)

## Security

- Never commit API keys, signing keys, pairing secrets, or personal data.
- Store production signing material in protected CI secrets and maintain a secure backup.
- Keep device-control capabilities behind narrow permissions and explicit approval.
- Do not claim an external integration is connected based only on app installation or configuration.
- Do not expose arbitrary shell execution or unrestricted file access.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Keep pull requests focused, include test evidence, and document permission or security changes.
