# Feature status

This page is a conservative release-tracking checklist. Update it only when implementation and verification evidence exist.

## Implemented foundations
- Embedded Agent conversation storage and bounded memory context.
- Provider-backed Commander planning and provider routing foundation.
- Main Agent review role.
- Opt-in, policy-limited read-only MCP access.
- A2A discovery and approval-gated task handoff.
- Android launcher app listing, search, category filters, favorites and recent apps.
- Permission Center with Android special-access status checks.
- Android control and phone-customization entry points.
- Reminder and automation foundations.

## Integration boundaries
- AndroidHarness and Lyra must show a real live adapter/connection before being marked connected.
- Termux installation or a declared permission does not prove command-bridge connectivity.
- A2A task handoff requires explicit approval.
- Read-only MCP execution is not unrestricted autonomous device control.
- External Commander connectivity must not be described as built-in unless its actual connection is configured and tested.

## Release verification still required
- [ ] End-to-end chat/provider smoke test.
- [ ] Real-device Android 12 smoke test.
- [ ] Launcher logo and splash asset verification.
- [ ] Release signing and upgrade-path verification.
- [ ] Final release artifact and checksum.
