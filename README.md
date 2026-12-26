# AI Hub

AI Hub is a native Android digital-assistant workspace with an external Commander integration.

## Architecture
- **You**: Main Agent and final authority.
- **ChatGPT Commander**: an external assistant connected through a separately configured MCP connector. It can inspect approved AI Hub capabilities and request permitted actions.
- **AI Hub Android app**: local user interface, provider settings, and execution client.
- **MCP bridge**: a separately hosted HTTPS service is required for ChatGPT to reach a phone reliably. A phone-local server alone is not reachable by ChatGPT's cloud.

## Current foundation
This repository starts the Android application and integration architecture. It does not yet claim a live ChatGPT connection. The bridge must be deployed to public HTTPS and configured as a custom MCP connector in ChatGPT; the Android app must then be paired to it.

## Build
GitHub Actions builds the debug APK on pushes to `main`. Download it from the workflow run's Artifacts.

## Security
Never commit API keys, pairing secrets, or personal data. Use a unique pairing secret, HTTPS, explicit action approval, and narrow tool permissions. Do not expose arbitrary shell execution or unrestricted file access.
