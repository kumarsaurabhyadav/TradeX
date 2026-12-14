# TradeX production deployment

The GitHub Actions workflow validates pull requests to `main`. A push to
`main` deploys only after the repository variable `PRODUCTION_DEPLOY_ENABLED`
is set to `true`. A manual dispatch on `main` additionally requires selecting
the `deploy_production` confirmation. Deployment sends the exact validated
commit to the VM and then deploys that same frontend commit to Vercel. Pull
requests, forks, and manual dispatches on other branches cannot deploy.

Production is a Vercel frontend, an Nginx HTTPS/WSS reverse proxy, a Spring
Boot container bound to `127.0.0.1:8080`, and PostgreSQL 18 on an internal
Docker network. Production credentials and database files stay on the VM.

## Required GitHub environment secrets

Create a GitHub Actions environment named `production`, restrict it to the
`main` branch, and consider requiring a human reviewer. Add these secrets to
that environment:

| Secret | Value |
| --- | --- |
| `GCP_HOST` | VM DNS name or IP address |
| `GCP_SSH_PORT` | SSH port, normally `22` |
| `GCP_SSH_USER` | Dedicated account `tradex-deploy` |
| `GCP_SSH_PRIVATE_KEY` | Private half of the dedicated Ed25519 key |
| `GCP_KNOWN_HOSTS` | Independently verified SSH host-key line(s) |
| `VERCEL_TOKEN` | Restricted Vercel deployment token |
| `VERCEL_ORG_ID` | Vercel team/account ID |
| `VERCEL_PROJECT_ID` | TradeX frontend project ID |

Add these non-secret Actions variables to the GitHub `production` environment.
They are validated before the backend deployment and passed explicitly to
the Vercel production build:

| Variable | Required value |
| --- | --- |
| `VITE_APP_NAME` | `TradeX` |
| `VITE_API_BASE_URL` | `https://tradex-api.duckdns.org/api/v1` |
| `VITE_WS_URL` | `wss://tradex-api.duckdns.org/ws` |

Create the repository Actions variable `PRODUCTION_DEPLOY_ENABLED` with value
`false` before the first CI/CD configuration push. Keep it false until the VM
bootstrap is complete and verified.

Never put production database, JWT, or Angel One credentials in GitHub
Actions. CI uses an ephemeral test-only JWT and isolated PostgreSQL test
credentials. GitHub-hosted CI never receives SSH or Vercel credentials in
the validation jobs.

## Initial production activation

Before the first CI/CD configuration push, set
`PRODUCTION_DEPLOY_ENABLED=false`. The push can run validation, but both
production deployment jobs will be skipped. Wait for that workflow run to
finish, complete and verify the existing-VM bootstrap above, and configure
the protected `production` environment and its secrets. Then set the
repository variable to `true` and use **Actions → Production validation and
deploy → Run workflow** on `main`, explicitly selecting
`deploy_production`. This manual dispatch is the first production release.
Subsequent pushes to `main` deploy automatically; manual dispatches still
require the explicit confirmation. Set the variable back to `false` to pause
all production deployments.

## One-time bootstrap for the existing `eb48e84` VM

The VM currently runs commit
`eb48e8434f450c58eb322cde3f438c7de1f53aeb`, with backend image
`tradex-backend:production`. The restricted helper is not installed there
yet. After these changes have been reviewed, merged, and validated, set
`BOOTSTRAP_SHA` to that exact full commit on `main`, replace the public-key
placeholder below, and run this bootstrap once as an administrator. It
captures the current running backend image ID before changing the checkout.
It does not run Compose `up`/`down`, change `.env.production`, restart
PostgreSQL or the backend, or modify Nginx/Certbot/SSL.

Before running the block, transition the existing checkout to root ownership.
These commands change ownership and remove group/world write permission; they
do not change file contents or production environment values. The explicit
environment-file commands preserve its current contents and enforce mode
`0600`. Do not replace it with the example file.

```bash
sudo chown root:root /opt
sudo chown -R root:root /opt/tradex
sudo chmod -R go-w /opt/tradex
sudo chown root:root /opt/tradex/.env.production
sudo chmod 600 /opt/tradex/.env.production
```

```bash
BOOTSTRAP_SHA='REPLACE_WITH_REVIEWED_40_CHARACTER_MAIN_SHA'
sudo bash -euo pipefail -s -- "$BOOTSTRAP_SHA" <<'ROOT'
readonly RUNNING_COMMIT='eb48e8434f450c58eb322cde3f438c7de1f53aeb'
bootstrap_sha="$1"
if [[ ! "$bootstrap_sha" =~ ^[[:xdigit:]]{40}$ ]]; then
  echo "BOOTSTRAP_SHA must be a full 40-character Git SHA." >&2
  exit 2
fi

cd /opt/tradex
current_checkout="$(git rev-parse HEAD)"
[[ "$current_checkout" == "$RUNNING_COMMIT" || "$current_checkout" == "$bootstrap_sha" ]]
[[ -z "$(git status --porcelain --untracked-files=all)" ]]
[[ -f .env.production && ! -L .env.production ]]
[[ "$(stat -c '%u' .env.production)" == 0 ]]
[[ $((8#$(stat -c '%a' .env.production) & 077)) -eq 0 ]]
if git ls-files --error-unmatch -- .env.production >/dev/null 2>&1; then
  echo "Refusing bootstrap: .env.production is tracked by Git." >&2
  exit 1
fi

git fetch --quiet --prune origin main
[[ "$(git rev-parse origin/main)" == "$bootstrap_sha" ]]
git cat-file -e "$bootstrap_sha^{commit}"

backend_id="$(docker compose --env-file .env.production \
  -f docker-compose.prod.yml ps -q backend)"
postgres_id="$(docker compose --env-file .env.production \
  -f docker-compose.prod.yml ps -q postgres)"
[[ -n "$backend_id" && -n "$postgres_id" ]]
[[ "$(docker inspect --format '{{.State.Running}}' "$backend_id")" == true ]]
[[ "$(docker inspect --format '{{.State.Running}}' "$postgres_id")" == true ]]
[[ "$(docker inspect --format '{{.Config.Image}}' "$backend_id")" \
  == tradex-backend:production ]]
previous_image_id="$(docker inspect --format '{{.Image}}' "$backend_id")"
docker image inspect "$previous_image_id" >/dev/null

install -d -o root -g root -m 700 /var/lib/tradex /var/backups/tradex
if [[ -e /var/lib/tradex/deployed-release ]]; then
  mapfile -t existing_state < /var/lib/tradex/deployed-release
  if [[ "${#existing_state[@]}" -ne 3 ||
      "${existing_state[0]}" != "$RUNNING_COMMIT" ||
      "${existing_state[1]}" != "$previous_image_id" ||
      "${existing_state[2]}" != tradex-backend:production ]]; then
    echo "Existing release state differs from the live legacy release; refusing to overwrite it." >&2
    exit 1
  fi
else
  state_tmp="$(mktemp /var/lib/tradex/.deployed-release.XXXXXX)"
  printf '%s\n%s\n%s\n' "$RUNNING_COMMIT" "$previous_image_id" \
    tradex-backend:production > "$state_tmp"
  chmod 600 "$state_tmp"
  mv -- "$state_tmp" /var/lib/tradex/deployed-release
fi

if [[ "$current_checkout" != "$bootstrap_sha" ]]; then
  git checkout --quiet --detach "$bootstrap_sha"
fi
chown root:root /opt /opt/tradex
chmod 755 /opt
chown -R root:root /opt/tradex
chmod -R go-w /opt/tradex
install -d -o root -g root -m 755 /usr/local/libexec/tradex-deploy
install -o root -g root -m 755 \
  /opt/tradex/deploy/deploy.sh \
  /usr/local/libexec/tradex-deploy/deploy.sh
install -o root -g root -m 755 \
  /opt/tradex/deploy/tradex-deploy-root.sh /usr/local/sbin/tradex-deploy
chown root:root /usr/local /usr/local/sbin /usr/local/libexec
chmod go-w /usr/local /usr/local/sbin /usr/local/libexec

if ! id -u tradex-deploy >/dev/null 2>&1; then
  useradd --create-home --shell /bin/sh --user-group tradex-deploy
fi
if id -nG tradex-deploy | tr ' ' '\n' | grep -Fxq docker; then
  echo "Remove the deployment account from the Docker group through a reviewed admin change." >&2
  exit 1
fi
usermod --shell /bin/sh tradex-deploy
chown root:root /home/tradex-deploy
chmod 755 /home/tradex-deploy
install -d -o root -g root -m 755 /home/tradex-deploy/.ssh

sudoers_tmp="$(mktemp /etc/sudoers.d/.tradex-deploy.XXXXXX)"
printf '%s\n' \
  'tradex-deploy ALL=(root) NOPASSWD: /usr/local/sbin/tradex-deploy ""' \
  > "$sudoers_tmp"
chmod 440 "$sudoers_tmp"
if ! visudo -cf "$sudoers_tmp"; then
  rm -f -- "$sudoers_tmp"
  exit 1
fi
mv -- "$sudoers_tmp" /etc/sudoers.d/tradex-deploy
visudo -cf /etc/sudoers.d/tradex-deploy

cat > /home/tradex-deploy/.ssh/authorized_keys <<'KEY'
restrict,command="/usr/bin/sudo -n /usr/local/sbin/tradex-deploy" PASTE_PUBLIC_KEY_LINE_HERE
KEY
chown root:root /home/tradex-deploy/.ssh \
  /home/tradex-deploy/.ssh/authorized_keys
chmod 755 /home/tradex-deploy/.ssh
chmod 644 /home/tradex-deploy/.ssh/authorized_keys

[[ "$(docker inspect --format '{{.Image}}' "$backend_id")" \
  == "$previous_image_id" ]]
[[ "$(docker inspect --format '{{.State.Running}}' "$backend_id")" == true ]]
[[ "$(docker inspect --format '{{.State.Running}}' "$postgres_id")" == true ]]
echo "Bootstrap installed; existing application/database containers were not restarted."
ROOT
```

The production file is not overwritten; the block requires it to already be
root-owned, private, and untracked. The checkout must be clean. Stop if a
precondition fails; do not force the checkout. The root-owned deployment
state records the old application commit and exact Docker image ID, allowing
the first new release to roll back to the legacy image.

The helper, repository, and relevant parent directories are root-owned and
not group/world writable. The deployment account's home, `.ssh`, and
`authorized_keys` are also root-owned so that account cannot replace the
forced command or add another SSH key. Sudo uses the exact empty argument
specification (`""`), and the helper separately rejects all command-line
arguments. It reads only one 40-character commit SHA from standard input.
Do not grant the deployment account Docker-group membership or general
passwordless sudo.

**Trust boundary:** trusted `main`-branch deployment code executes with root
privileges on the VM. Changes to the deployment script, Dockerfile, and
Compose configuration therefore have root-level impact and require review.

## One-time VM setup

Run the following on the Ubuntu 24.04 VM as an administrator. Keep SSH access
open while configuring the host; do not disable SSH security controls.

```bash
sudo apt update
sudo apt install -y git curl util-linux nginx certbot python3-certbot-nginx
sudo systemctl enable --now docker nginx

if ! sudo test -d /opt/tradex/.git; then
  sudo install -d -o root -g root -m 755 /opt/tradex
  sudo git clone https://github.com/kumarsaurabhyadav/TradeX.git /opt/tradex
  sudo git -C /opt/tradex checkout main
fi
sudo chown -R root:root /opt/tradex
sudo chmod -R go-w /opt/tradex
if ! sudo test -f /opt/tradex/.env.production; then
  sudo install -o root -g root -m 600 \
    /opt/tradex/.env.production.example /opt/tradex/.env.production
fi
sudo chown root:root /opt/tradex/.env.production
sudo chmod 600 /opt/tradex/.env.production
sudoedit /opt/tradex/.env.production
```

For an existing checkout, perform the same root-ownership transition before
installing the deployment helper. Never overwrite an existing
`.env.production`; edit values in place and preserve mode `0600`.

Populate `/opt/tradex/.env.production` from
[`../.env.production.example`](../.env.production.example) using a secure
editor or secret manager, then ensure it contains actual production values
and remains owned by root with mode `0600`. Do not put that file in Git.
The deployment script verifies its required keys without printing values.
Never add `tradex-deploy` to the Docker group: Docker access is root-equivalent.
It also verifies that the Compose and Spring database names, usernames,
passwords, and service URL agree.

Create a dedicated SSH key on a trusted administrator workstation and store
only its private half as `GCP_SSH_PRIVATE_KEY`:

```bash
ssh-keygen -t ed25519 -C tradex-github-actions -f ./tradex-github-actions
```

On the VM, install the dedicated account, constrained command, and exact
sudoers permission. Replace `PASTE_PUBLIC_KEY_LINE_HERE` with the public key
line from `tradex-github-actions.pub`:

```bash
sudo useradd --create-home --shell /bin/sh --user-group tradex-deploy
sudo chown root:root /home/tradex-deploy
sudo chmod 755 /home/tradex-deploy
sudo install -d -o root -g root -m 755 \
  /home/tradex-deploy/.ssh

sudo install -d -o root -g root -m 755 \
  /usr/local/libexec/tradex-deploy
sudo install -o root -g root -m 755 \
  /opt/tradex/deploy/deploy.sh \
  /usr/local/libexec/tradex-deploy/deploy.sh
sudo install -o root -g root -m 755 \
  /opt/tradex/deploy/tradex-deploy-root.sh \
  /usr/local/sbin/tradex-deploy

sudo tee /etc/sudoers.d/tradex-deploy >/dev/null <<'EOF'
tradex-deploy ALL=(root) NOPASSWD: /usr/local/sbin/tradex-deploy ""
EOF
sudo chmod 440 /etc/sudoers.d/tradex-deploy
sudo visudo -cf /etc/sudoers.d/tradex-deploy

sudo tee /home/tradex-deploy/.ssh/authorized_keys >/dev/null <<'EOF'
restrict,command="/usr/bin/sudo -n /usr/local/sbin/tradex-deploy" PASTE_PUBLIC_KEY_LINE_HERE
EOF
sudo chown root:root /home/tradex-deploy/.ssh \
  /home/tradex-deploy/.ssh/authorized_keys
sudo chmod 755 /home/tradex-deploy/.ssh
sudo chmod 644 /home/tradex-deploy/.ssh/authorized_keys
```

The authorized key is forced to the root-owned helper, with PTY, forwarding,
and agent features restricted. Sudo permits only that helper with no
arguments; it reads exactly one newline-terminated 40-character SHA from
standard input. OpenSSH can traverse the root-owned mode-`755` home and
`.ssh` directories and read the root-owned mode-`644` `authorized_keys`.
The helper validates the input, fetches the exact current `main` script into
the root-owned stable location, then invokes it. The VM account is not a
Docker-group member
and has no general-purpose passwordless sudo. Keep `/opt/tradex`, both stable deployment scripts, their
parent directories, and the sudoers entry root-owned and non-writable by
`tradex-deploy`. The helper refreshes the stable deployment script from the
requested current `main` commit before executing it. This keeps future
deployments working even if rollback checks out the legacy `eb48e84` tree,
which does not contain the new helper or deploy script.

Obtain the SSH host public key through the GCE serial console or another
trusted out-of-band channel. Verify its fingerprint independently against
the VM, then put the exact `known_hosts` line in `GCP_KNOWN_HOSTS` (for a
non-default port, use the `[host]:port` form). Do not trust an unverified
`ssh-keyscan` result. The workflow enforces `StrictHostKeyChecking=yes`.

## Production environment and network

Set the production frontend origin and backend endpoints to:

```text
TRADX_CORS_ALLOWED_ORIGINS=https://trade-x-ten-ashen.vercel.app
TRADX_WEBSOCKET_ALLOWED_ORIGINS=https://trade-x-ten-ashen.vercel.app
VITE_API_BASE_URL=https://tradex-api.duckdns.org/api/v1
VITE_WS_URL=wss://tradex-api.duckdns.org/ws
```

The server-side production file must also contain the actual
`ANGEL_ONE_LOCAL_IP`, `ANGEL_ONE_PUBLIC_IP`, and `ANGEL_ONE_MAC_ADDRESS`
values. All three are required by `AngelOneAuthService`; the deployment
script checks only that they are present and never prints their values.

The database URL in the backend container must use the Compose service:
`jdbc:postgresql://postgres:5432/tradex`. Keep PostgreSQL unpublished to the
host/internet. Keep the backend bound to `127.0.0.1:8080` behind Nginx and
allow only SSH, HTTP, and HTTPS in the cloud firewall. Confirm DNS, TLS
renewal, and WebSocket proxying before enabling automated releases.

For a fresh VM only, after filling the environment file, start the initial
database and backend once. Skip this if the production stack is already
healthy; ordinary releases use the workflow and do not restart PostgreSQL.

```bash
cd /opt/tradex
sudo docker compose --env-file .env.production \
  -f docker-compose.prod.yml up -d --build
sudo docker compose --env-file .env.production \
  -f docker-compose.prod.yml ps
curl --fail --silent --show-error --connect-timeout 2 --max-time 5 \
  http://127.0.0.1:8080/api/v1/health
```

Install the provided Nginx template for the configured backend domain and
issue the certificate only after DNS points to this VM:

```bash
cd /opt/tradex
sudo cp deploy/nginx/tradex-rate-limit.conf \
  /etc/nginx/conf.d/tradex-rate-limit.conf
sudo cp deploy/nginx/tradex.conf /etc/nginx/sites-available/tradex
sudo sed -i \
  's/api.example.com/tradex-api.duckdns.org/g' \
  /etc/nginx/sites-available/tradex
sudo ln -sfn /etc/nginx/sites-available/tradex \
  /etc/nginx/sites-enabled/tradex
sudo nginx -t
sudo systemctl reload nginx
sudo certbot --nginx -d tradex-api.duckdns.org --redirect
sudo nginx -t
sudo systemctl reload nginx
```

If UFW is enabled, add the current SSH port before enabling or changing its
rules, then allow HTTP/HTTPS; verify existing GCP firewall rules as well.
Do not lock yourself out by applying an assumed SSH port.

Create `/var/backups/tradex` and `/var/lib/tradex` as root-owned mode `0700`
(the deployment script also ensures this). The deployment makes a
PostgreSQL custom-format backup before building or replacing the backend,
validates it with `pg_restore --list` inside the database container, stores
it with mode `0600`, and retains at most seven recent backups and no backup
older than fourteen days. A failed backup or validation aborts deployment.
The backup files are outside the checkout; `.gitignore` also excludes
repository backup directories and dump files.

These local backups are not disaster recovery. Configure an independent
encrypted off-VM backup copy (for example, a dedicated Cloud Storage bucket
with uniform bucket-level access, public access prevention, least-privilege
VM service-account upload access, and lifecycle retention). Keep restore and
delete permissions separate from the VM. Test restore procedures and monitor
the off-site copy; this repository does not upload it automatically.

## Coordinated Vercel release

In the Vercel project's Git settings, configure the Ignored Build Step so
Git-triggered builds of `main` are skipped while Preview deployments remain
enabled:

```bash
if [ "$VERCEL_GIT_COMMIT_REF" = "main" ]; then exit 0; else exit 1; fi
```

Vercel's exit code `0` means skip that Git build; non-zero means continue.
The GitHub workflow builds and publishes the frontend from the exact
validated SHA only after the backend health check succeeds. This avoids
assuming a Vercel Git auto-deployment waits for Actions. Set these same
values in the Vercel project's Production environment and keep them aligned
with the GitHub `production` environment variables:

```text
VITE_APP_NAME=TradeX
VITE_API_BASE_URL=https://tradex-api.duckdns.org/api/v1
VITE_WS_URL=wss://tradex-api.duckdns.org/ws
```

The Vercel Project's Root Directory must remain exactly `frontend`. Vercel
CLI commands run from the repository root, not from `frontend`: the CLI reads
the pulled project link and production environment cache under the
repository-root `.vercel/` directory, then applies the configured Root
Directory once. Running `deploy --prebuilt` from `frontend` causes the CLI to
resolve `frontend/frontend`, which was the publication failure. Vite's
`import.meta.env` values are explicitly supplied from the GitHub production
environment to `vercel build`, rather than relying solely on where the CLI
stores its pulled environment file. Before publication, the workflow checks
that `.vercel/output/config.json` exists and that built JavaScript contains
both expected backend URLs; missing, incorrect, or unbuilt configuration
blocks publication without logging credentials. The root-context
`vercel deploy --prebuilt --prod` uploads that output to the same
`VERCEL_PROJECT_ID`, retaining the existing Production domain. Backend API
changes must remain compatible
with the currently deployed frontend; the backend release intentionally
precedes the frontend release. If frontend deployment fails, the backend
remains at the new release, so backward-compatible API evolution is
required.

## Release, backup, rollback, and migrations

The workflow has three independent required validation jobs: backend tests
and package, frontend lint/tests/build/audit, and Compose validation plus
backend image build. Only after all succeed can the protected `production`
environment run deployment. Deployments use the workflow's exact
`GITHUB_SHA`; a GitHub API check and VM-side fetch both require that SHA to
equal the current `origin/main` head. The VM checks again after image
building and immediately before replacing the backend. A queued or
superseded release aborts rather than deploying an older main commit. An
exclusive `flock` also serializes deployments on the VM.

The deployment verifies the running image against root-only release state,
records the current commit and image ID, creates and validates the database
backup, and checks backup space for the database size plus a 512 MiB margin.
It applies the seven-file/14-day backup retention policy and, before building,
reports retained backup count and requires at least 2 GiB free in Docker
storage. It builds a uniquely tagged backend image before replacing the
running backend, and uses `up --no-deps backend` so PostgreSQL is not
restarted. Container readiness and the HTTP health endpoint are bounded.
A failure attempts to restore the previous source and image, then verifies
both rollback health and the exact previous image ID. It explicitly retags
the previous image as `tradex-backend:production` before rollback, so the
first deployment also works with the legacy Compose file that ignores
`TRADX_IMAGE_TAG`. A failed rollback is reported explicitly and the workflow
exits unsuccessfully. The previous rollback image is retained.
Obsolete backend image tags and build cache older than seven days are
cleaned without pruning volumes. GitHub Actions serializes the whole release,
including the matching frontend publication, and the VM independently uses
`flock` to serialize deployment requests. Docker logs are size-limited in
Compose.

Flyway migrations are not reversed and backups are not restored by rollback.
Every production schema change must use an expand/migrate/contract sequence:
first deploy schema additions compatible with both app versions, migrate
data separately when needed, deploy app changes, and remove old schema only
in a later release after rollback is no longer required. Destructive or
backward-incompatible migrations require a separately reviewed maintenance
plan; do not ship them in an automatically rolled-back app release.

Protect `main` with required pull-request review and the three validation
checks. Protect the GitHub `production` environment to `main`; enable required
review if production changes need an approval. Never run this workflow with
production secrets on an untrusted branch.

## Manual checks and operations

On the VM, inspect health and resource use without printing `.env.production`:

```bash
cd /opt/tradex
sudo docker compose --env-file .env.production \
  -f docker-compose.prod.yml ps
curl --fail --silent --show-error --connect-timeout 2 --max-time 5 \
  http://127.0.0.1:8080/api/v1/health
sudo docker stats --no-stream
df -h
free -h
```

For market-hours verification after a coordinated release, confirm the
frontend loads, authenticated API requests succeed, the WSS market stream
connects through Nginx, paper-order quotes are fresh, and a controlled paper
order is reflected once in order history and wallet/ledger state. Do not use
a live brokerage order as a deployment check.

Before public redistribution of Angel One market data, confirm the provider
agreement permits the intended display and user access. This deployment
configuration does not grant redistribution rights.
