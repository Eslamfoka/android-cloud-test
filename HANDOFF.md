# HANDOFF — android-cloud-test

**Project:** a free cloud Android that AI agents can use to test APKs.
**Owner:** Islam (Eslamfoka). **Built by:** Instinct agents.
**Rule for every agent that works on this:** update this file in the same commit as your work — mark tasks done, add findings, change "next" pointers. If work stops mid-way, the next agent starts from this file.

Status values: ✅ done · 🔨 in progress · ⬜ not started · ⏸ blocked (says by what)

---

## Context an agent needs before starting

- Repo: `github.com/Eslamfoka/android-cloud-test` — **public** (flipped 2026-12-06 so Actions runs use free public-repo minutes). Push with a repo-scoped fine-grained PAT (Contents RW, Workflows RW, Actions RW) from the agent vault. Never commit tokens; never ask Islam for his GitHub password.
- Test subject: the **NourTube2** app (`github.com/Eslamfoka/NourTube2`, feed repo `Eslamfoka/NourTube2-apk`, public). This project must **never modify NourTube2 or any of Islam's other apps**. The APK under test is downloaded from the feed repo's releases.
- Constraints: free services only (GitHub-hosted runners). While the repo was private it drew from his 2,000 free Actions minutes/month (one emulator run ≈ 15–20 min); as a public repo, standard-runner minutes are free.
- Islam compares results against what Claude's agent built. Report honestly, with artifacts (screenshots, video, logcat) as evidence.
- Related project (separate): NourTube2 UI fixes continue in their own repo — not part of this handoff.

---

## Phase 1 — CI emulator smoke run

Boot an Android emulator on GitHub Actions, install an APK, launch it, capture evidence.

| # | Task | Status |
|---|------|--------|
| 1.1 | Create the private repo `android-cloud-test` | ✅ (Islam, 2026-12-03) |
| 1.2 | Write `emulator-smoke.yml` workflow + README (KVM, API 29 x86_64, install → launch → 2 screenshots → 15s screenrecord → logcat FATAL check → artifacts; default APK = latest NourTube2 x86_64 from the feed, any public APK via `apk_url` input) | ✅ (staged locally, awaiting token) |
| 1.3 | Get a GitHub token scoped to this repo | ✅ |
| 1.4 | Push initial commit (workflow, README, this HANDOFF) | ✅ 12:36 |
| 1.5 | First green run: emulator boots and the APK installs/launches | 🔨 run 1 (API 30 x86_64) failed: INSTALL_FAILED_NO_MATCHING_ABIS (the NourTube2 APK is arm64-only). Run 2: API 33 google_apis x86_64, which has ARM translation. If that fails: needs an x86_64 APK, which means a NourTube2 build change (owner decision) or a slow arm64 emulator |
| 1.6 | Verify artifacts: 2 screenshots, video, logcat; fix whatever the first run exposes | ⬜ |
| 1.7 | Report to Islam with artifact links + an honest limits list (what CI can/can't verify) | ⬜ |

**Phase 1 exit:** a workflow run he can open, with screenshots/video of his own app running in the cloud.

## Phase 2 — Reusable service

Make the smoke test callable from anywhere, not just this repo.

| # | Task | Status |
|---|------|--------|
| 2.1 | Convert the workflow to `workflow_call` (inputs: apk_url, optional script) so any repo can reuse it | ⬜ |
| 2.2 | Decide the "service" shape with Islam: (a) reusable workflow called from other repos, or (b) a tiny public site/endpoint that takes an APK URL and returns an artifacts link | ⬜ needs his pick |
| 2.3 | Implement the chosen shape; keep it free-tier | ⬜ |
| 2.4 | Smoke-test it from a second repo (not NourTube2 — a throwaway test repo) | ⬜ |
| 2.5 | Document usage in README (how an agent/person submits an APK, where results land) | ⬜ |

## Phase 3 — MCP / skill wrapper for agents

Wrap the service so an AI agent can drive it as a tool.

| # | Task | Status |
|---|------|--------|
| 3.1 | Evaluate candidates: `iksnerd/adb-mcp`, `hsandhu/serve-avd`, `cirkasssian/Droid-Lab-MCP`, `namyunsu/crewdroid` — license, activity, install story, fit | ⬜ |
| 3.2 | Pick one (report the comparison to Islam first) | ⬜ |
| 3.3 | Wire it to the Phase 2 service; agent can: submit APK → poll status → fetch screenshots/logcat | ⬜ |
| 3.4 | End-to-end demo: an agent installs NourTube2's latest APK and returns findings with zero human steps | ⬜ |
| 3.5 | Write the skill doc so any future agent can use it | ⬜ |

---

## Log (newest first)

- **2026-12-03 12:45** — Run 1 failed at install (arm64-only APK on x86_64 emulator). Switched to API 33 google_apis (ARM translation) and re-running.

- **2026-12-03 12:31** — Repo was private at the time; the existing NourTube2 tokens could not see it. A repo-scoped token was provided. Workflow + README + this handoff staged locally, push blocked on 1.3.
- **2026-12-03 12:29** — Islam corrected the plan: emulator work lives ONLY in this repo; NourTube2 stays untouched; APK under test comes from the feed repo's releases.

## Run 2 result (API 33 google_apis, emulator 37.3.10)
- Failed: the emulator process started but never appeared in adb ("device emulator-5554 not found", boot timeout 600 s). No install was attempted, so the ARM-translation question is still open.
- Run 3: pinned the emulator to build 11237101 (34.x) and added -verbose to see why it dies.

## Run 3 result (API 33, pinned emulator 34.x)
- Failed the same way: emulator process never appeared in adb. Not the emulator version.
- Run 1 (API 30 default image) did boot, and failed only at install because the image had no ARM translation.
- Run 4: API 30 with the google_apis image (Android 11+ Google APIs images ship the ARM translation layer), unpinned emulator.

## Run 4 (8fea565), 13:15
Emulator (API 30 google_apis x86_64) booted in 48 s and the NourTube2 APK INSTALLED successfully (Success). So the ABI problem is gone with API 30 + unpinned emulator; KVM works. The job failed afterwards only because android-emulator-runner runs each script line in its own shell, so the $PKG variable was empty and monkey errored. Fix: inline the package name (run 5).

## Run 5 (e9d6fc5), 13:20: GREEN
Emulator booted, NourTube2 build-1037 arm64 APK installed and launched (MainActivity displayed in 5.2 s, no FATAL EXCEPTION in logcat). The screenshot showed Chrome's first-run page because the app's own startup-website feature (STARTUP_WEBSITE_URL, policy ONCE) opens the owner's site on first launch. Run 6 force-stops Chrome and relaunches the app to capture the real UI. Artifact emulator-smoke has home.png, smoke.mp4, logcat.txt.

## Run 6, 13:25: GREEN, real UI captured
home.png shows the NourTube2 welcome screen (Welcome to NourTube, Get started). No FATAL EXCEPTION. Observed UI issue: "Get started" label is dark blue on red, low contrast (NourTube2 issue, to be handled in NourTube2 UI-ISSUES.md, not here). Step 1 is complete; step 2 waits for the owner approval.

## Step 2 (approved 13:28): reusable service
Added `.github/workflows/android-service.yml` (workflow_dispatch + workflow_call) and `scripts/run-actions.sh`. Inputs: apk_url, package, actions (";"-separated: launch, wait N, shot NAME, tap X Y, swipe X1 Y1 X2 Y2, text WORDS, key NAME, back, home, record SECS NAME, ui NAME, shell CMD), api_level, request_id. Output: artifact `android-<request_id>` with PNGs, MP4s, UI XML dumps, logcat, steps.log, crash.txt. The smoke workflow is now dispatch-only. Free: GitHub-hosted runner minutes only. Next: first run (3.x), then MCP wrapper.

- Run demo1: only the first action ran because `adb` swallowed the loop stdin; fixed by reading actions.txt on fd 3 (commit follows).

## Step 3 (13:46): MCP server done
`mcp/server.py` (stdlib Python, stdio). Tools: android_run, android_status, android_results, android_run_and_wait. Verified live: android_run started run 47088058263, android_results downloaded the artifact (fixed: the artifact download redirects to another host, the token must not be sent there). Screen is 1440x2560; tap "Get started" at about 720,2212. Known noise: slow emulator sometimes shows "Pixel Launcher isn't responding" over the app; add `wait` before shots. Not tried yet: wiring into an agent's MCP config (config example in mcp/README.md).
Side project: CSC English View lives on branch csc-english-overlay (repo creation not possible with our tokens).

## Update (16:15): CSC English View moved to its own repo
The CSC overlay now has its own repository: Eslamfoka/csc-english-overlay (a token was provided for it). This repo (android-cloud-test) keeps only the emulator tooling. The overlay's CI (build-apk + emulator-test, which reuses scripts/run-actions.sh from here) runs there per push. Current overlay version: v0.12 in progress (tile regression fix, section headings, digit-run translation, color/weight sampling from screen pixels, honest AI-model status).


## 2026-12-12: emulator run attempt blocked on token permissions (Muse)
Tried to run NourTube2 build-1080 + F-Droid + CSC KW on the emulator. Current agent token: Contents write works (this commit), but workflow_dispatch returns 403 (Actions is read-only) and creating `.github/workflows/emulator-request.yml` returns 403 (no Workflows permission). Prepared `emulator-requests/request.json` (request_id muse-20261212) with the three apps and action scripts. To unblock, either grant the token Actions: Read and write (then dispatch android-service.yml per app), or Workflows: Read and write (then add the push-triggered emulator-request.yml that runs request.json). No app repo was modified; nothing published.
