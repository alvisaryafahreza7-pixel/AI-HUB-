# Contributing to AI HUB

## Before changing code
1. Read the project overview in `README.md`.
2. Check the relevant architecture notes in `docs/`.
3. Keep changes focused; avoid mixing refactors with feature work.
4. Never commit API keys, signing keys, pairing secrets, personal data, or generated build output.

## Android requirements
- Native Android application.
- Kotlin and Jetpack Compose.
- Java/Kotlin target 17.
- Keep the declared Android minimum SDK and tested device compatibility in mind.
- Prefer small feature-focused classes over expanding the main activity.

## Validation
Run these checks before opening a pull request:

```bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon assembleDebug
```

For release-related changes, also build the release variant using the documented signing configuration. Never commit signing material.

## Pull requests
- Explain the user-visible behavior and affected modules.
- List tests run and their results.
- Call out permissions, network access, data migrations, and security implications.
- Do not describe planned or mocked integrations as working integrations.
