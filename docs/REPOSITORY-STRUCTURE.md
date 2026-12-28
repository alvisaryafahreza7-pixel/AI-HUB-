# Repository structure

This document describes the current layout and the intended organization. It does not imply that every planned package has already been created.

## Current top-level layout

```text
.
├── .github/workflows/       # CI workflows
├── app/
│   ├── build.gradle.kts     # Android application build configuration
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/aihub/app/
│       │   └── res/
│       └── test/             # JVM unit tests
├── docs/                     # Architecture and integration notes
├── build.gradle.kts          # Root Gradle plugins
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── CONTRIBUTING.md
```

## Kotlin source organization

The current implementation is concentrated in `com.aihub.app`. Keep existing package paths stable while the v1.0 release is being prepared. Future refactors should move cohesive features incrementally, with tests and imports updated in the same pull request.

Suggested feature boundaries:

- `agent/`: Commander, Main Agent, Embedded Agent, planning and task runtime.
- `chat/`: conversation UI, history, session state and streaming.
- `provider/`: provider configuration, routing and secret handling.
- `mcp/`: MCP transport, tool discovery and tool policy.
- `a2a/`: agent-to-agent discovery and task handoff.
- `android/`: system settings, permissions, launcher and device bridges.
- `automation/`: reminders, schedules and task automation.
- `integrations/`: external service integrations.
- `core/`: shared models, utilities and bounded context helpers.

These are target boundaries, not a claim that the packages already exist.

## Change policy

Avoid a large package migration immediately before a release. First stabilize behavior and tests; then split the oversized activity into screen and feature files in small, reviewable changes.
