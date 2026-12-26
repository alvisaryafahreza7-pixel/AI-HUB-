# ChatGPT Commander integration

## Relationship
The human owner retains final authority and approves consequential actions. ChatGPT is the intended top-level Main Commander for planning, prioritization, and review. AI HUB Main Agent is the local execution coordinator beneath ChatGPT and coordinates only verified, enabled tools and specialist agents. AI HUB remains the execution environment. This ChatGPT conversation is not automatically connected to the APK; a separate authenticated integration is required.

## Networking constraint
ChatGPT's cloud cannot directly call a private Android localhost endpoint. A real integration needs a publicly reachable HTTPS MCP endpoint plus a secure relay/pairing path to the phone (or a backend that owns the state). A phone-only local MCP server is insufficient.

## Initial safe tools
- `aihub_status`: read connection and runtime status.
- `commander_propose_plan`: submit a plan proposal to the local AI HUB Main Agent.
- `list_pending_approvals`: inspect actions awaiting the human owner's approval.
- `list_agents`: list registered agents and capabilities.
- `list_available_tools`: list explicitly enabled tools.
- `propose_task`: create a pending task proposal; it must not execute device actions.
- `get_task_status`: inspect a task result.

## Security
- HTTPS and authentication on every request.
- One-time pairing codes and rotateable secrets.
- Android Keystore for device secrets and server-side secret storage for bridge credentials.
- Tool allowlists and per-tool scopes.
- In-app approval for sensitive, destructive, external, or billable actions.
- Audit every Commander request and execution result.
- No generic shell, arbitrary file read/write, or silent remote-control tools.
- Allow pairing revocation at any time.

## ChatGPT setup
After a hosted MCP endpoint is implemented and deployed, add it as a custom connector in ChatGPT's connector/developer settings where available. Availability and authentication requirements depend on plan and workspace. No deployed endpoint URL or live ChatGPT-to-device bridge exists yet. Until that bridge is built, ChatGPT can direct development in this repository, but cannot control the installed APK from this conversation.

## Available user-mediated handoff
The Android app accepts shared plain text through Android's share sheet. A user can share a ChatGPT plan or instruction to AI Hub; the app opens the Commander workspace with the text prefilled for review. Imported text is treated as untrusted input, trimmed and capped at 4,000 characters. It is not approved, parsed as executable commands, or run automatically. This is a manual handoff only, not a live cloud connection or A2A runtime.
