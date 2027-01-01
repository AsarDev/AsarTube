#!/usr/bin/env bash
# Checks upstream yashoncode/meetube for new commits and updates ONLY the local `meetube` branch.
# NEVER touches `main` (AsarTube), NEVER bumps versions, NEVER pushes or builds anything.
set -euo pipefail

UPSTREAM_URL="https://github.com/yashoncode/meetube.git"
SYNC_FILE="docs/MEETUBE_LAST_SYNC"
CURRENT_BRANCH="$(git rev-parse --abbrev-ref HEAD)"

if ! git remote get-url upstream >/dev/null 2>&1; then
    echo "Adding upstream remote: $UPSTREAM_URL"
    git remote add upstream "$UPSTREAM_URL"
fi

echo "Fetching upstream/main..."
git fetch upstream main

LAST_SYNC=""
if [[ -f "$SYNC_FILE" ]]; then
    LAST_SYNC="$(tr -d '[:space:]' < "$SYNC_FILE")"
fi

UPSTREAM_TIP="$(git rev-parse --short upstream/main)"
echo "Updating local branch 'meetube' -> $UPSTREAM_TIP (leaving '$CURRENT_BRANCH' untouched)..."
git branch -f meetube upstream/main

echo ""
echo "============================================"
echo "  MeeTube Upstream Check (branch: meetube)"
echo "============================================"
echo "Current upstream tip : $UPSTREAM_TIP"
echo "Last recorded sync   : ${LAST_SYNC:-<none>}"
echo "Current active branch: $CURRENT_BRANCH (untouched)"
echo ""

if [[ -n "$LAST_SYNC" ]] && git cat-file -e "${LAST_SYNC}^{commit}" 2>/dev/null; then
    COUNT="$(git rev-list --count "${LAST_SYNC}..upstream/main")"
    if [[ "$COUNT" -eq 0 ]]; then
        echo "No new upstream MeeTube commits since $LAST_SYNC."
    else
        echo "Found $COUNT new upstream commit(s) since $LAST_SYNC:"
        echo ""
        git log --oneline "${LAST_SYNC}..upstream/main"
        echo ""
        echo "To inspect a commit: git show --stat <hash>"
        echo "To port one safely : git cherry-pick <hash>  (on main)"
        echo "After reviewing    : update $SYNC_FILE to $UPSTREAM_TIP"
    fi
else
    echo "Latest 15 upstream commits:"
    git log --oneline -n 15 upstream/main
fi
