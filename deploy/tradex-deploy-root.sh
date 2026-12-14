#!/usr/bin/env bash

set -euo pipefail
umask 077

if [[ "$#" -ne 0 ]]; then
    echo "The restricted deployment command accepts no command-line arguments." >&2
    exit 2
fi
if [[ "$EUID" -ne 0 ]]; then
    echo "The restricted deployment command must run as root." >&2
    exit 1
fi

if ! IFS= read -r -N 40 -t 10 commit; then
    echo "Expected a 40-character commit SHA on standard input." >&2
    exit 2
fi
if [[ ! "$commit" =~ ^[[:xdigit:]]{40}$ ]]; then
    echo "Invalid deployment commit SHA." >&2
    exit 2
fi

if ! IFS= read -r -N 1 -t 2 terminator || [[ "$terminator" != $'\n' ]]; then
    echo "Deployment request must contain one newline-terminated SHA." >&2
    exit 2
fi
if IFS= read -r -N 1 -t 1 extra || [[ -n "${extra:-}" ]]; then
    echo "Unexpected data after deployment commit SHA." >&2
    exit 2
fi

readonly REPO_DIR="/opt/tradex"
readonly DEPLOY_SCRIPT_DIR="/usr/local/libexec/tradex-deploy"
readonly DEPLOY_SCRIPT="$DEPLOY_SCRIPT_DIR/deploy.sh"
for protected_path in /opt /opt/tradex /opt/tradex/.git /usr/local \
    /usr/local/libexec "$DEPLOY_SCRIPT_DIR" "$DEPLOY_SCRIPT"; do
    if [[ ! -e "$protected_path" ||
        "$(stat -c '%u' "$protected_path")" != "0" ||
        $((8#$(stat -c '%a' "$protected_path") & 022)) -ne 0 ]]; then
        echo "Deployment path ownership or permissions are unsafe." >&2
        exit 1
    fi
done
if [[ -n "$(find "$REPO_DIR" -xdev \( ! -uid 0 -o -perm /022 \) -print -quit)" ]]; then
    echo "The deployment repository must be root-owned and non-writable by other users." >&2
    exit 1
fi

git -C "$REPO_DIR" fetch --quiet origin main
latest_main="$(git -C "$REPO_DIR" rev-parse refs/remotes/origin/main)"
if [[ "$commit" != "$latest_main" ]] ||
    ! git -C "$REPO_DIR" cat-file -e "$commit^{commit}" 2>/dev/null; then
    echo "Requested commit is not the current origin/main head; refusing deployment." >&2
    exit 1
fi

staged_script="$(mktemp "$DEPLOY_SCRIPT_DIR/.deploy.XXXXXX")"
trap 'rm -f -- "$staged_script"' EXIT
if ! git -C "$REPO_DIR" show "$commit:deploy/deploy.sh" > "$staged_script" ||
    ! bash -n "$staged_script"; then
    echo "The validated main commit does not contain a valid deployment script." >&2
    exit 1
fi
chown root:root "$staged_script"
chmod 755 "$staged_script"
mv -- "$staged_script" "$DEPLOY_SCRIPT"
trap - EXIT

exec "$DEPLOY_SCRIPT" "$commit"
