# AsarTube ↔ Upstream MeeTube Safe Sync Guide

This file is saved in the repo so **any future chat or account** immediately knows how AsarTube tracks upstream MeeTube updates safely without breaking AsarTube's customizations.

## Core Rules (ALWAYS FOLLOW)
1. **Strict branch separation:**
   - `main` = **AsarTube** (the user's own app, branding, UI, Liquid Glass nav bar, custom logo/launch animation, website, and selected fixes).
   - `meetube` = **pure upstream mirror** of `https://github.com/yashoncode/meetube.git` (`main`).
2. **Never auto-merge `meetube` into `main`.**
3. **Never auto-connect AsarTube's app/updater/branding to MeeTube.** Keep all user-visible text and release notes branded strictly as **AsarTube**.
4. **Never auto-increment `versionCode` / `versionName`** unless the user explicitly asks to bump or release a version.
5. **Local-first inspection:** When the user asks *"MeeTube mein koi naya update aaya hai kya?"*:
   - Run `bash tools/check_meetube_updates.sh` (fetches upstream and updates **only** the local `meetube` branch; never touches `main`).
   - Show the user the exact list of new commits/features since `docs/MEETUBE_LAST_SYNC`.
   - **Wait for the user** to pick which features they actually want in `main`, then cherry-pick only those commits safely (resolving conflicts without overwriting AsarTube customizations).

## Quick Commands
```bash
# 1. Check for new upstream MeeTube updates (updates ONLY the `meetube` branch locally)
bash tools/check_meetube_updates.sh

# 2. Inspect a specific upstream commit before deciding to port it
git show --stat <commit-hash>

# 3. Port ONLY one approved commit into `main`
git checkout main
git cherry-pick <commit-hash>
# If it conflicts, abort cleanly to keep main safe:
# git cherry-pick --abort
```

## Current Baseline
- **Last synced upstream commit:** `c887c0b4` (**MeeTube 3.9.8 Last Dance**, stored in `docs/MEETUBE_LAST_SYNC`).
- **Local `meetube` branch:** `c887c0b4` (matches `upstream/main`).
- **AsarTube `main` version:** `3.9.37 Asar` (`versionCode 30937`).

## Already Ported from 3.9.8 into `main`
| Commit | Summary |
| :-- | :-- |
| `9ff6dcf6` | Buffering video fetches fresh links on a new connection (`#845`) |
| `5e6e2c70` | Smooth lock-screen-quality lyrics animation in MeeTune player (`#849`) |
| `ba92d129` | Landscape MeeTune player layout with zero overlap (`#851`) |
| `c5e3037b` | Unresponsive add-on displays status on its row (`#830`) |
| `3bf277ed` | Pick audio language when downloading a video (`#855`) |
| `1ae57252` | More distinct clock fonts for the lock screen (`#841`) |
| `4c6be48a` | First video after returning from background opens faster |
| `c27eaa96` | Shorts clear-mode hidden buttons are non-interactive and take zero draw (`#840`) |
| `4ddb0dbe` | Fullscreen video colors sheet closes on video tap |
| `e739b9f9` (partial) | `baseline-prof.txt` (25k lines, faster app open — no `SharedModules` bump) |
| `db10502f` | **Offline voice search (optional)** with prebuilt `libtinyasr.so` (no deleted locales) |
| `46c4b2d4` | **18 new themes** (`Look`/`Scene`/`ColorTable`, no deleted locales, no `OG Mode` re-added) |

## Remaining on `meetube` branch (skipped for safety)
| Commit | Feature | Why skipped |
| :-- | :-- | :-- |
| `9583f820` | **8D in MeeTune, bigger equalizer, Podcasts, Liquid sheets** | Touches `MediaServiceCore` submodule & custom nav bar/sheet classes — port individual features selectively if needed |
| `cd7fe163` | Open in YouTube starts at same timestamp (`#850`) | Depends on earlier `de5db16f` (`openInYouTube` doesn't exist on `main`) |
| `2a322cb2` | Shorts long-press gesture selector (`#846`) | Depends on earlier `d6dc636e` (`KEY_SHORTS_HOLD_ACTION` doesn't exist on `main`) |
