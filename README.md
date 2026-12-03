# android-cloud-test

A free cloud Android for testing APKs on GitHub Actions — step 1 of the cloud-Android-for-AI-agents project.

## What it does (step 1)

The `Emulator smoke test` workflow:
1. Downloads an APK (default: the latest NourTube2 release from the public feed repo; pass `apk_url` to test any other public APK).
2. Boots a KVM-accelerated Android emulator (API 33 google_apis, x86_64) with `reactivecircus/android-emulator-runner` — free on GitHub-hosted runners.
3. Installs the APK, launches it, screenshots the home screen (before/after a swipe), records a 15s screen clip, pulls logcat.
4. Fails the job if logcat contains a FATAL EXCEPTION; uploads everything as the `emulator-smoke` artifact.

## What it can and cannot see

- Can: install success, launch, first-run/home UI rendering, crashes (logcat FATAL), basic interaction (swipes/taps via adb).
- Cannot: real IPTV content (needs portal credentials, which are not and should not be in CI), smooth/real video playback (software codecs on the emulator), Play-services-dependent flows, on-device font/RTL nuances beyond what the emulator renders, performance conclusions (emulator timing is not device timing).

## Roadmap

- Step 2: make the workflow reusable for any repo's APK (`workflow_call`).
- Step 3: wrap with an open-source Android MCP/skill so an AI agent can drive it (candidates under review: adb-mcp, serve-avd, Droid-Lab-MCP, crewdroid).
