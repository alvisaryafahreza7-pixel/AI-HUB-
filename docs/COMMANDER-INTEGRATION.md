# ChatGPT Commander integration

## Relationship
The human owner is the Main Agent and retains final authority. ChatGPT is an external Commander that can inspect status and request narrowly-scoped operations through an MCP connector. AI Hub remains the execution environment.

## Networking constraint
ChatGPT's cloud cannot directly call a private Android localhost endpoint. A real integration needs a publicly reachable HTTPS MCP endpoint plus a secure relay/pairing path to the phone (or a backend that owns the state). A phone-only local MCP server is insufficient.

## Initial safe tools
- `aihub_status`: read connection and runtime status.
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
After a hosted MCP endpoint is implemented and deployed, add it as a custom connector in ChatGPT's connector/developer settings where available. Availability and authentication requirements depend on plan and workspace. No deployed endpoint URL exists yet.
