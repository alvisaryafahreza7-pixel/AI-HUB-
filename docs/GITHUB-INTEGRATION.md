# GitHub Account Integration

## Goal

Provide an in-app GitHub connection so the user can manage repositories they explicitly authorize, including private repositories, from AI HUB. This is a planned integration, not a claim that GitHub login is already implemented in v1.0.0.

## Authentication

- Use GitHub's supported OAuth flow (prefer GitHub App user authorization when practical) with Authorization Code + PKCE where supported by the chosen GitHub flow.
- Do not embed a GitHub client secret in the APK.
- Use the system browser / Custom Tabs for authorization and a verified HTTPS callback or a carefully validated app link.
- Store access credentials using Android Keystore-backed encrypted storage.
- Support disconnect/revoke, token replacement, expiry handling, and clear connected-account identity.
- Request only permissions required for enabled features; show a human-readable permission explanation before redirecting to GitHub.
- The GitHub App owner must configure the OAuth/GitHub App registration, callback URL, and any backend component required to protect confidential credentials. Never ask users to paste personal access tokens into chat.

## Repository coverage

The user should be able to select all repositories available to the authorized GitHub identity, including private repositories, subject to GitHub App installation grants / OAuth scopes and organization approval policies. Do not imply access to repositories that GitHub has not granted.

## Planned capabilities

- List and search authorized repositories; inspect metadata, branches, commits, files, and README content.
- Create branches and commits; create and update text files.
- View, create, comment on, and manage Issues and Pull Requests.
- Read workflow runs and logs where granted; dispatch workflows only after explicit confirmation.
- Repository configuration assistance, with previews and diffs before changes.
- Multi-repository workspace view for repositories the user selected.

## Approval and safety model

- Read-only operations may run after connection and repository selection.
- Any write operation must show the target repository, branch, exact proposed change, and a diff/summary before execution.
- Require explicit per-action confirmation for writes such as creating commits, updating files, creating/merging PRs, changing repository settings, or dispatching workflows.
- Require a stronger confirmation step for destructive or account-impacting actions: deleting repositories, deleting branches/tags/releases, changing visibility, transferring repositories, changing collaborators/teams/permissions, modifying webhooks/secrets/variables, or revoking integrations.
- Never expose repository secrets, private keys, access tokens, or workflow secret values to the embedded agent or chat transcript.
- Never run arbitrary workflow code or shell commands merely because a repository requests it.
- Log actions locally with timestamp, repository, operation, and outcome; redact credentials and secret values.
- Provide a global disconnect control and per-repository access selection.

## Architecture

- Add a dedicated GitHub integration module with an authentication state machine, token provider, API client, repository permission model, and audit log.
- Keep OAuth credentials out of URLs, logs, crash reports, analytics, and agent prompts.
- Keep GitHub API networking separate from model-provider networking.
- The Commander/Main Agent may propose GitHub actions, but a policy gate and user approval must authorize every write.
- The embedded agent receives only bounded GitHub tool results for the selected repository and task.

## Release boundary

This document defines the intended follow-up integration. It does not make GitHub login or account customization available in v1.0.0. Implementation requires code, tests, a registered GitHub App/OAuth application, configured callback handling, and a verified end-to-end authorization test. Do not publish a feature-complete claim until those checks pass.
