# android-cloud MCP server
Stdlib-only Python MCP server (stdio). Lets an agent run an APK on a free GitHub-hosted Android emulator and get screenshots, recordings, UI dumps and logcat back.
Run: `GITHUB_TOKEN=<fine-grained token for this repo, Actions read+write> python3 mcp/server.py`
Tools: android_run, android_status, android_results, android_run_and_wait (about 4 min per run).
Screen is 1440x2560 (device pixels for tap/swipe). Action list: see HANDOFF.md step 2.
Config example: {"mcpServers":{"android-cloud":{"command":"python3","args":["mcp/server.py"],"env":{"GITHUB_TOKEN":"..."}}}}
