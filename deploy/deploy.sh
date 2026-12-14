#!/usr/bin/env bash

set -Eeuo pipefail
umask 077

REPO_DIR="/opt/tradex"
readonly REPO_DIR
readonly COMPOSE_FILE="$REPO_DIR/docker-compose.prod.yml"
readonly ENV_FILE="$REPO_DIR/.env.production"
readonly HEALTH_URL="http://127.0.0.1:8080/api/v1/health"
readonly STATE_DIR="/var/lib/tradex"
readonly BACKUP_DIR="/var/backups/tradex"
readonly STATE_FILE="$STATE_DIR/deployed-release"
readonly PREVIOUS_RELEASE_FILE="$STATE_DIR/previous-release"
readonly DEPLOY_HELPER="/usr/local/sbin/tradex-deploy"
readonly MIN_DOCKER_FREE_KB=2097152

if [[ "$EUID" -ne 0 ]]; then
    echo "Deployment must run through the restricted root-owned deployment command." >&2
    exit 1
fi

if [[ "$#" -ne 1 || ! "$1" =~ ^[[:xdigit:]]{40}$ ]]; then
    echo "Expected exactly one 40-character Git commit SHA." >&2
    exit 2
fi

readonly TARGET_REF="$1"
readonly TARGET_IMAGE="tradex-backend:$TARGET_REF"

if [[ "$REPO_DIR" != "/opt/tradex" ]]; then
    echo "Production checkout must be located at /opt/tradex." >&2
    exit 1
fi

for protected_path in /opt /opt/tradex /usr/local \
    /usr/local/sbin "$DEPLOY_HELPER" /usr/local/libexec \
    /usr/local/libexec/tradex-deploy /usr/local/libexec/tradex-deploy/deploy.sh; do
    if [[ ! -e "$protected_path" ||
        "$(stat -c '%u' "$protected_path")" != "0" ||
        $((8#$(stat -c '%a' "$protected_path") & 022)) -ne 0 ]]; then
        echo "Deployment path ownership or permissions are unsafe." >&2
        exit 1
    fi
done
if [[ ! -x "$DEPLOY_HELPER" ]]; then
    echo "The restricted root deployment helper is not executable." >&2
    exit 1
fi
if [[ -n "$(find "$REPO_DIR" -xdev \( ! -uid 0 -o -perm /022 \) -print -quit)" ]]; then
    echo "The deployment repository must be root-owned and non-writable by other users." >&2
    exit 1
fi

install -d -o root -g root -m 700 "$STATE_DIR" "$BACKUP_DIR"
exec 9>/var/lock/tradex-deploy.lock
if ! flock -n 9; then
    echo "Another production deployment is already running." >&2
    exit 1
fi

if [[ ! -f "$ENV_FILE" || -L "$ENV_FILE" ||
    "$(stat -c '%u' "$ENV_FILE")" != "0" ]]; then
    echo "Required root-owned production configuration is missing." >&2
    exit 1
fi
env_mode="$(stat -c '%a' "$ENV_FILE")"
if (( (8#$env_mode & 077) != 0 )); then
    echo "Production configuration permissions must deny group and other access." >&2
    exit 1
fi

required_env=(
    POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD
    DB_URL DB_USERNAME DB_PASSWORD JWT_SECRET
    TRADX_CORS_ALLOWED_ORIGINS TRADX_WEBSOCKET_ALLOWED_ORIGINS
    ANGEL_ONE_API_KEY ANGEL_ONE_CLIENT_CODE ANGEL_ONE_PIN ANGEL_ONE_TOTP_SECRET
    ANGEL_ONE_LOCAL_IP ANGEL_ONE_PUBLIC_IP ANGEL_ONE_MAC_ADDRESS
)
for key in "${required_env[@]}"; do
    if ! awk -F= -v key="$key" '
        $1 == key && length(substr($0, index($0, "=") + 1)) > 0 &&
        $0 !~ /REPLACE_WITH/ { found = 1 }
        END { exit !found }
    ' "$ENV_FILE"; then
        echo "Required production configuration is missing or still a placeholder." >&2
        exit 1
    fi
done
if ! awk -F= '
    $1 == "POSTGRES_DB" { database = substr($0, index($0, "=") + 1) }
    $1 == "POSTGRES_USER" { postgres_user = substr($0, index($0, "=") + 1) }
    $1 == "POSTGRES_PASSWORD" { postgres_password = substr($0, index($0, "=") + 1) }
    $1 == "DB_URL" { datasource_url = substr($0, index($0, "=") + 1) }
    $1 == "DB_USERNAME" { datasource_user = substr($0, index($0, "=") + 1) }
    $1 == "DB_PASSWORD" { datasource_password = substr($0, index($0, "=") + 1) }
    END {
        expected_url = "jdbc:postgresql://postgres:5432/" database
        if (database == "" || postgres_user != datasource_user ||
            postgres_password != datasource_password || datasource_url != expected_url) {
            exit 1
        }
    }
' "$ENV_FILE"; then
    echo "Production PostgreSQL and Spring datasource settings do not match." >&2
    exit 1
fi
if git -C "$REPO_DIR" ls-files --error-unmatch -- .env.production >/dev/null 2>&1; then
    echo "Production environment files must never be tracked by Git." >&2
    exit 1
fi

compose() {
    TRADX_IMAGE_TAG="${1:-production}" docker compose \
        --env-file "$ENV_FILE" \
        --project-directory "$REPO_DIR" \
        -f "$COMPOSE_FILE" \
        "${@:2}"
}

if ! compose production config >/dev/null 2>&1; then
    echo "Production Compose configuration is invalid." >&2
    exit 1
fi

git -C "$REPO_DIR" diff --quiet
git -C "$REPO_DIR" diff --cached --quiet
if [[ -n "$(git -C "$REPO_DIR" status --porcelain --untracked-files=no)" ]]; then
    echo "Refusing deployment because tracked production files have local changes." >&2
    exit 1
fi

git -C "$REPO_DIR" fetch --quiet --prune origin main
latest_main_ref="$(git -C "$REPO_DIR" rev-parse origin/main)"
if ! git -C "$REPO_DIR" cat-file -e "$TARGET_REF^{commit}" 2>/dev/null ||
    [[ "$TARGET_REF" != "$latest_main_ref" ]]; then
    echo "Requested commit is not the current origin/main head; refusing stale deployment." >&2
    exit 1
fi

previous_ref="$(git -C "$REPO_DIR" rev-parse HEAD)"
state_loaded=0
if [[ -f "$STATE_FILE" ]]; then
    mapfile -t release_state < "$STATE_FILE"
    if [[ "${#release_state[@]}" -ne 3 ||
        ! "${release_state[0]}" =~ ^[[:xdigit:]]{40}$ ||
        ! "${release_state[1]}" =~ ^sha256:[[:xdigit:]]{64}$ ||
        ! "${release_state[2]}" =~ ^tradex-backend:[[:alnum:]._-]+$ ]]; then
        echo "Saved production release state is invalid; refusing deployment." >&2
        exit 1
    fi
    previous_ref="${release_state[0]}"
    state_loaded=1
fi
if ! git -C "$REPO_DIR" cat-file -e "$previous_ref^{commit}" 2>/dev/null; then
    echo "Previously deployed commit is unavailable locally." >&2
    exit 1
fi

postgres_id="$(compose production ps -q postgres)"
if [[ -z "$postgres_id" ]] ||
    [[ "$(docker inspect --format '{{.State.Health.Status}}' "$postgres_id" 2>/dev/null || true)" != "healthy" ]]; then
    echo "PostgreSQL must already be running and healthy; it will not be restarted." >&2
    exit 1
fi

backend_id="$(compose production ps -q backend)"
if [[ -z "$backend_id" ]]; then
    echo "No currently running backend is available to preserve for rollback." >&2
    exit 1
fi
previous_image_id="$(docker inspect --format '{{.Image}}' "$backend_id")"
if ! docker image inspect "$previous_image_id" >/dev/null 2>&1; then
    echo "The currently deployed backend image is unavailable for rollback." >&2
    exit 1
fi
if (( state_loaded )) && [[ "${release_state[1]}" != "$previous_image_id" ]]; then
    echo "Saved release state does not match the running backend image; refusing deployment." >&2
    exit 1
fi
previous_image="tradex-backend:rollback-$previous_ref"
docker tag "$previous_image_id" "$previous_image"

previous_state_tmp="$(mktemp "$STATE_DIR/.previous-release.XXXXXX")"
printf '%s\n%s\n%s\n' "$previous_ref" "$previous_image_id" "$previous_image" \
    > "$previous_state_tmp"
chmod 600 "$previous_state_tmp"
mv -- "$previous_state_tmp" "$PREVIOUS_RELEASE_FILE"

docker_root="$(docker info --format '{{.DockerRootDir}}')"
if [[ -z "$docker_root" || ! -d "$docker_root" ]]; then
    echo "Unable to determine the Docker storage directory." >&2
    exit 1
fi
free_kb() {
    df -Pk "$1" | awk 'END { if (NR < 2) exit 1; print $4 }'
}
filesystem_device() {
    df -Pk "$1" | awk 'END { if (NR < 2) exit 1; print $1 }'
}
database_bytes="$(compose production exec -T postgres sh -ec \
    'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atqc "SELECT pg_database_size(current_database())"')"
if [[ ! "$database_bytes" =~ ^[0-9]+$ ]]; then
    echo "Unable to determine database size for backup capacity planning." >&2
    exit 1
fi
backup_free_kb="$(free_kb "$BACKUP_DIR")"
required_backup_kb=$((database_bytes / 1024 + 524288))
docker_free_before_kb="$(free_kb "$docker_root")"
backup_device="$(filesystem_device "$BACKUP_DIR")"
docker_device="$(filesystem_device "$docker_root")"
required_docker_kb="$MIN_DOCKER_FREE_KB"
if [[ "$backup_device" == "$docker_device" ]]; then
    required_docker_kb=$((required_docker_kb + required_backup_kb))
fi
if (( backup_free_kb < required_backup_kb ||
    docker_free_before_kb < required_docker_kb )); then
    echo "Insufficient disk space for the backup and Docker build reserve; deployment aborted." >&2
    exit 1
fi

timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
backup_tmp="$(mktemp "$BACKUP_DIR/.tradex-${timestamp}.XXXXXX")"
backup_file="$BACKUP_DIR/tradex-${timestamp}.dump"
cleanup_backup_tmp() {
    if [[ -n "${backup_tmp:-}" && -f "$backup_tmp" ]]; then
        rm -f -- "$backup_tmp"
    fi
}
trap cleanup_backup_tmp EXIT

if ! compose production exec -T postgres sh -ec \
    'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
    > "$backup_tmp" 2>/dev/null; then
    echo "Required PostgreSQL backup failed; deployment aborted." >&2
    exit 1
fi
chmod 600 "$backup_tmp"
if ! compose production exec -T postgres pg_restore --list \
    < "$backup_tmp" >/dev/null 2>&1; then
    echo "PostgreSQL backup validation failed; deployment aborted." >&2
    exit 1
fi
mv -- "$backup_tmp" "$backup_file"
backup_tmp=""
echo "Validated PostgreSQL backup created: $backup_file"

mapfile -t expired_backups < <(
    find "$BACKUP_DIR" -maxdepth 1 -type f -name 'tradex-*.dump' \
        -printf '%T@ %p\n' |
        sort -nr |
        cut -d' ' -f2- |
        tail -n +8
)
for old_backup in "${expired_backups[@]}"; do
    rm -f -- "$old_backup"
done
find "$BACKUP_DIR" -maxdepth 1 -type f -name 'tradex-*.dump' -mtime +14 -delete

docker_free_kb="$(free_kb "$docker_root")"
backup_count="$(find "$BACKUP_DIR" -maxdepth 1 -type f -name 'tradex-*.dump' | wc -l | tr -d ' ')"
echo "Backup retention: $backup_count dump(s); Docker storage free: $((docker_free_kb / 1024)) MiB."
if (( docker_free_kb < MIN_DOCKER_FREE_KB )); then
    echo "Insufficient Docker storage for a safe image build; deployment aborted." >&2
    exit 1
fi

deployment_started=0
checked_out_target=0
wait_for_health() {
    local attempts="${1:-90}"
    local attempt container_id health_status http_status

    for ((attempt = 1; attempt <= attempts; attempt++)); do
        container_id="$(compose "$2" ps -q backend 2>/dev/null || true)"
        if [[ -n "$container_id" ]]; then
            health_status="$(docker inspect --format \
                '{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' \
                "$container_id" 2>/dev/null || true)"
            http_status="$(curl --silent --output /dev/null --write-out '%{http_code}' \
                --connect-timeout 2 --max-time 5 "$HEALTH_URL" 2>/dev/null || true)"
            if [[ "$health_status" == "healthy" &&
                "$http_status" =~ ^2[0-9][0-9]$ ]]; then
                return 0
            fi
        fi
        sleep 2
    done
    return 1
}

assert_target_is_latest_main() {
    local latest_main

    git -C "$REPO_DIR" fetch --quiet origin main
    latest_main="$(git -C "$REPO_DIR" rev-parse origin/main)"
    if [[ "$TARGET_REF" != "$latest_main" ]]; then
        echo "Main advanced during deployment preparation; refusing stale release." >&2
        return 1
    fi
}

verify_backend_image() {
    local expected_image_id="$1"
    local tag="$2"
    local container_id actual_image_id

    container_id="$(compose "$tag" ps -q backend)"
    if [[ -z "$container_id" ]]; then
        return 1
    fi
    actual_image_id="$(docker inspect --format '{{.Image}}' "$container_id")"
    if [[ "$actual_image_id" != "$expected_image_id" ]]; then
        echo "Backend container image identity does not match the requested release." >&2
        return 1
    fi
    return 0
}

cleanup_failed_image() {
    local failed_image_id

    failed_image_id="$(docker image inspect --format '{{.Id}}' "$TARGET_IMAGE" 2>/dev/null || true)"
    if [[ -n "$failed_image_id" && "$failed_image_id" != "$previous_image_id" ]]; then
        if ! docker image rm "$TARGET_IMAGE" >/dev/null; then
            echo "Warning: unable to remove failed release image $TARGET_IMAGE" >&2
        fi
    fi
}

prune_old_build_cache() {
    if ! docker builder prune --filter 'until=168h' --force >/dev/null; then
        echo "Warning: Docker build-cache cleanup failed." >&2
    fi
}

on_error() {
    local status="$1"
    trap - ERR
    echo "Deployment failed (exit $status)." >&2

    if (( deployment_started )); then
        echo "Attempting application-only rollback to $previous_ref." >&2
        if ! git -C "$REPO_DIR" checkout --quiet --detach "$previous_ref"; then
            echo "ROLLBACK FAILED: could not restore the previous source checkout." >&2
            exit "$status"
        fi
        if ! docker tag "$previous_image_id" tradex-backend:production; then
            echo "ROLLBACK FAILED: could not restore the legacy production image tag." >&2
            exit "$status"
        fi
        if ! compose "rollback-$previous_ref" up -d --no-deps backend; then
            echo "ROLLBACK FAILED: could not start the previous backend image." >&2
            exit "$status"
        fi
        if ! wait_for_health 90 "rollback-$previous_ref"; then
            echo "ROLLBACK FAILED: previous backend did not pass container and HTTP health checks." >&2
            exit "$status"
        fi
        if ! verify_backend_image "$previous_image_id" "rollback-$previous_ref"; then
            echo "ROLLBACK FAILED: running backend does not use the exact previous image." >&2
            exit "$status"
        fi
        echo "Rollback succeeded; PostgreSQL and its data were not changed by rollback." >&2
        cleanup_failed_image
        prune_old_build_cache
    elif (( checked_out_target )); then
        if ! git -C "$REPO_DIR" checkout --quiet --detach "$previous_ref"; then
            echo "Could not restore the previous source checkout after the failed build." >&2
        fi
        cleanup_failed_image
        prune_old_build_cache
    fi
    exit "$status"
}
trap 'on_error "$?"' ERR

git -C "$REPO_DIR" checkout --quiet --detach "$TARGET_REF"
checked_out_target=1

if ! docker build --pull --tag "$TARGET_IMAGE" "$REPO_DIR/backend"; then
    echo "Backend image build failed; the running release was not replaced." >&2
    on_error 1
fi

if ! docker image inspect "$previous_image" >/dev/null 2>&1; then
    echo "The previous rollback image tag is unavailable." >&2
    on_error 1
fi

assert_target_is_latest_main
deployment_started=1
compose "$TARGET_REF" up -d --no-deps backend
if ! wait_for_health 90 "$TARGET_REF"; then
    echo "New backend failed bounded container and HTTP health checks." >&2
    on_error 1
fi
target_image_id="$(docker image inspect --format '{{.Id}}' "$TARGET_IMAGE")"
if ! verify_backend_image "$target_image_id" "$TARGET_REF"; then
    echo "New backend is not running the intended image; initiating rollback." >&2
    on_error 1
fi
assert_target_is_latest_main

state_tmp="$(mktemp "$STATE_DIR/.deployed-release.XXXXXX")"
printf '%s\n%s\n%s\n' "$TARGET_REF" "$target_image_id" "$TARGET_IMAGE" \
    > "$state_tmp"
chmod 600 "$state_tmp"
mv -- "$state_tmp" "$STATE_FILE"
checked_out_target=0
trap - ERR

echo "Production backend is healthy at commit $TARGET_REF."
echo "Previous rollback image retained as $previous_image."

mapfile -t old_images < <(docker image ls --format '{{.Repository}}:{{.Tag}}' tradex-backend)
for old_image in "${old_images[@]}"; do
    if [[ "$old_image" != "$TARGET_IMAGE" && "$old_image" != "$previous_image" ]]; then
        if ! docker image rm "$old_image" >/dev/null; then
            echo "Warning: unable to remove an obsolete backend image tag: $old_image" >&2
        fi
    fi
done
prune_old_build_cache
