# AI HUB External Cloud & Integration Hub

## Goal
Provide one on-demand integration control plane for third-party SaaS actions, cloud compute, storage, databases, AI providers, and remote MCP servers. The Android app remains the control plane; cloud services execute only explicitly requested jobs.

## Integration families
- Composio: OAuth-connected SaaS applications and action/tool execution.
- Cloud compute: Cloudflare Workers, Google Cloud Run, AWS compute and compatible container/job providers.
- CI/CD: GitHub Actions workflow dispatch, build artifacts, tests, and deployment status.
- Storage: Google Drive, OneDrive, Dropbox, and S3-compatible object storage.
- Databases: Firebase, Supabase, and managed SQL/NoSQL services.
- AI gateway: OpenAI-compatible provider routing, health checks, quotas, and fallback.
- MCP gateway: remote Streamable HTTP MCP endpoints with per-server authentication.

## Required shared capabilities
- Provider registry with capability metadata and connection state.
- User-driven OAuth/API-key authorization using official provider flows.
- Credential vault backed by Android Keystore; never store secrets in plain SharedPreferences, logs, source control, or task history.
- Explicit consent before paid compute, deployment, destructive actions, or external data writes.
- On-demand task queue with status, timestamps, bounded logs, cancellation, and result references.
- Usage/cost tracking where providers expose reliable usage data; otherwise display unknown rather than inventing estimates.
- Disconnect/revoke flow and least-privilege scopes.
- Network timeouts, bounded response sizes, retries only for safe/idempotent operations, and clear error states.

## Execution model
1. User chooses a provider and reviews requested scopes/cost.
2. Provider adapter obtains or uses a scoped credential.
3. Main Agent creates a typed task request.
4. Policy layer validates capabilities, consent, budget, and input limits.
5. Adapter executes the job on demand.
6. AI HUB records status and a bounded result/log summary.
7. Credentials remain local/secure; cloud provider retains only what its documented service requires.

## Current implementation truth
- Existing Kilo-compatible AI provider is an AI API foundation.
- Existing remote MCP client is an MCP foundation.
- Existing GitHub Actions workflow runs unit tests/lint on pushes and supports manual debug APK packaging.
- The Cloud screen includes a real, user-confirmed GitHub Actions workflow-dispatch adapter. It uses a token saved in the Android Keystore-backed vault, validates repository/workflow/branch input, and sends a single HTTPS dispatch request.
- The Cloud screen also includes a one-shot latest-run status lookup with a bounded response size. It does not poll continuously or create a background worker.
- The Android CI workflow supports `workflow_dispatch`; the workflow runs tests/lint and packages a debug APK only after successful checks, then publishes the APK as a workflow artifact.
- The remaining Cloud screen entries are still catalog/security contracts, not claims that every provider is connected.
- Composio OAuth, cloud compute adapters, cloud storage/database sync, unified credential vault, metering, and task orchestration remain implementation work.

## Delivery order
1. Provider registry, secure credential vault, connection lifecycle.
2. Composio OAuth and first read-only SaaS actions.
3. GitHub Actions workflow dispatch and one-shot latest-run status retrieval (implemented); artifact listing/download is next.
4. Cloudflare Workers adapter, then Cloud Run/AWS job adapters.
5. Storage adapters and user-selected file sync.
6. Database adapters and scoped sync.
7. Unified usage/cost controls and task orchestration.
8. Remote MCP registry and unified permissions.
