# TradeX Production Deployment

This guide deploys the Spring Boot backend and PostgreSQL on a Google Cloud
Ubuntu 24.04 VM. The React frontend is deployed separately to Vercel.

The repository does not contain real credentials. Create `.env.production`
from `.env.production.example` and keep it outside Git.

## Architecture

```text
Vercel frontend
  -> HTTPS API: api.example.com
  -> WSS: api.example.com/ws
  -> Nginx on VM
  -> 127.0.0.1:8080
  -> Spring Boot container
  -> PostgreSQL container
```

The database port is not published to the host or internet.

## 1. Local MacBook preparation

Run these commands on the MacBook:

```bash
cd /path/to/TradeX

git status --short

git diff --check

cd backend
./test.sh
./mvnw -B -Dmaven.test.skip=true package

cd ../frontend
npm ci
npm run lint
npm run test
npm run build
npm audit
npm audit --omit=dev

cd ..
docker compose \
  --env-file .env.production.example \
  -f docker-compose.prod.yml \
  config >/dev/null
```

Docker is not required on the MacBook for deployment. The production VM
builds the backend image.

## 2. Google Cloud VM initial setup

Run these commands on the VM through SSH.

```bash
sudo apt update
sudo apt upgrade -y

sudo apt install -y \
  git curl ufw nginx certbot python3-certbot-nginx

sudo systemctl enable --now docker
sudo systemctl enable --now nginx
```

Docker and Docker Compose were already installed according to the server
context. Re-run only the packages required by the current VM.

## 3. Configure swap

For a 4 GB VM, a 2 GB swap file is appropriate:

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile

echo '/swapfile none swap sw 0 0' \
  | sudo tee -a /etc/fstab

sudo swapon --show
free -h
```

## 4. Secure firewall without losing SSH

Run the SSH allow rule before enabling UFW:

```bash
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable
sudo ufw status verbose
```

Do not disable SSH access before confirming the current SSH session works.

## 5. Clone the repository

```bash
sudo mkdir -p /opt/tradex
sudo chown "$USER":"$USER" /opt/tradex

git clone \
  https://github.com/kumarsaurabhyadav/TradeX.git \
  /opt/tradex

cd /opt/tradex
git checkout main
```

If the repository already exists:

```bash
cd /opt/tradex
git fetch origin main
git checkout main
git pull --ff-only origin main
```

## 6. Configure production secrets

```bash
cd /opt/tradex

cp .env.production.example .env.production
chmod 600 .env.production
nano .env.production
```

Required values:

- `POSTGRES_DB`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `TRADX_CORS_ALLOWED_ORIGINS`
- `TRADX_WEBSOCKET_ALLOWED_ORIGINS`
- `ANGEL_ONE_API_KEY`
- `ANGEL_ONE_CLIENT_CODE`
- `ANGEL_ONE_PIN`
- `ANGEL_ONE_TOTP_SECRET`

Generate a base64 JWT secret:

```bash
openssl rand -base64 48
```

Use the generated value for `JWT_SECRET`. `JWT_SECRET` must be base64
encoded because the backend decodes it with JJWT.

The database URL inside Docker must use the service name:

```text
jdbc:postgresql://postgres:5432/tradex
```

The database username/password must match `POSTGRES_USER` and
`POSTGRES_PASSWORD`.

## 7. Start PostgreSQL and Spring Boot

```bash
cd /opt/tradex

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  up -d --build

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  ps
```

Flyway runs automatically when the backend starts. Verify migrations:

```bash
docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  logs backend | grep -i flyway
```

Health check:

```bash
curl -fsS http://127.0.0.1:8080/api/v1/health
```

The backend is bound to `127.0.0.1:8080`, not the public interface.

## 8. Install Nginx

Replace `api.example.com` with the verified backend domain:

```bash
sudo cp \
  /opt/tradex/deploy/nginx/tradex-rate-limit.conf \
  /etc/nginx/conf.d/tradex-rate-limit.conf

sudo cp \
  /opt/tradex/deploy/nginx/tradex.conf \
  /etc/nginx/sites-available/tradex

sudo sed -i \
  's/api.example.com/your-api-domain.example/' \
  /etc/nginx/sites-available/tradex

sudo ln -sfn \
  /etc/nginx/sites-available/tradex \
  /etc/nginx/sites-enabled/tradex

sudo nginx -t
sudo systemctl reload nginx
```

The template preserves `/api` paths and `/ws` WebSocket upgrades.

## 9. Configure HTTPS

Use a verified DNS record and a real domain:

```bash
sudo certbot --nginx \
  -d your-api-domain.example \
  --redirect

sudo nginx -t
sudo systemctl reload nginx
```

Do not disable TLS verification or serve authentication credentials over
public HTTP.

## 10. Deploy frontend to Vercel

Run on the MacBook:

```bash
cd /path/to/TradeX/frontend

cp .env.production.example .env.production
nano .env.production

npm ci
npm run build

npx vercel --prod
```

Set Vercel environment variables:

```text
VITE_APP_NAME=TradeX
VITE_API_BASE_URL=https://your-api-domain.example/api/v1
VITE_WS_URL=wss://your-api-domain.example/ws
```

The `vercel.json` file provides SPA routing and security headers.

## 11. Angel One public redistribution prerequisite

TradeX uses Angel One SmartAPI for market data. Before exposing live market
data to unrestricted public users, confirm the Angel One agreement permits
the intended redistribution and display. This repository does not change
provider licensing or redistribution permissions.

## 12. Configure GitHub Actions deployment

Add these GitHub Actions repository secrets:

```text
GCP_HOST
GCP_SSH_PORT
GCP_SSH_USER
GCP_SSH_PRIVATE_KEY
GCP_KNOWN_HOSTS
GCP_DEPLOY_PATH
```

`GCP_KNOWN_HOSTS` must contain the exact SSH host key line for the VM.
Do not use an unverified `ssh-keyscan` result for production.

The workflow is manual workflow_dispatch. Run it only after the VM repository,
`.env.production`, Docker, and Nginx are configured.

Automatic deployment is intentionally disabled. To enable it later, edit
`.github/workflows/deploy-prod.yml`:

```yaml
on:
  workflow_dispatch:
  push:
    branches:
      - main
```

## 13. View logs

```bash
cd /opt/tradex

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  logs -f backend

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  logs -f postgres
```

## 14. Monitor resources

```bash
docker stats

df -h
free -h
uptime

sudo journalctl -u nginx -n 200 --no-pager
```

## 15. Database backup

Create a timestamped backup:

```bash
cd /opt/tradex

mkdir -p backups

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  exec -T postgres \
  sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  > "backups/tradex-$(date +%Y%m%d-%H%M%S).dump"
```

Copy backups off the VM to secure external storage.

## 16. Database restore

Restore only during an explicit recovery operation:

```bash
cd /opt/tradex

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  stop backend

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  exec -T postgres \
  sh -c 'pg_restore --clean --if-exists -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < backups/tradex-YOUR-BACKUP.dump

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  start backend
```

Restore can remove existing database objects. Confirm the backup and recovery
target before running it.

## 17. Application update and rollback

Manual update:

```bash
cd /opt/tradex
bash deploy/deploy.sh origin/main
```

The script:

- Fetches `origin/main`
- Checks out the requested commit
- Rebuilds and restarts containers
- Runs a health check
- Rolls back to the previous commit on failure

For a manual rollback, identify the previous commit and run:

```bash
cd /opt/tradex
git checkout --detach PREVIOUS_COMMIT

docker compose \
  --env-file .env.production \
  -f docker-compose.prod.yml \
  up -d --build
```
