# KawaAI production deployment (single server)

Target: one Linux VPS with **12 GB RAM** (for example Contabo). The stack runs three containers:

| Container | Role | Memory limit | Public? |
|---|---|---|---|
| `caddy` | HTTPS certificates, reverse proxy, security headers | 256 MB | Yes (ports 80, 443) |
| `api` | KawaAI partner API, developer portal, model | 4 GB | No |
| `db` | PostgreSQL 16 | 2 GB | No |

About 6 GB is reserved in total, which leaves room for the operating system and Docker.

## Who calls what

- **External partner systems** call `https://<DOMAIN>/v1/...` with an API key from the developer portal.
- **KawaAI's own systems** on the same server reach the API at `http://api:8000` over the private Docker network. This is not published to the internet.

KawaAI's own calls should still send an API key. Without one, any internal path would be an
unauthenticated route to the model. If an internal service must call without a key, it needs
its own separately issued credential. We have not added a keyless path yet; see
"Decisions still open" below.

## 1. Prepare the server

Use Ubuntu 24.04 LTS. On first login:

```bash
# Create a non-root deploy user with sudo, add your SSH key, then disable root and password login.
sudo adduser deploy && sudo usermod -aG sudo deploy
sudo rsync -a ~/.ssh /home/deploy/ && sudo chown -R deploy:deploy /home/deploy/.ssh
sudoedit /etc/ssh/sshd_config   # PermitRootLogin no ; PasswordAuthentication no
sudo systemctl restart ssh

# Firewall: only SSH, HTTP (certificate challenge and redirect) and HTTPS.
sudo ufw allow OpenSSH && sudo ufw allow 80/tcp && sudo ufw allow 443/tcp && sudo ufw enable

# Automatic security updates and brute-force protection.
sudo apt update && sudo apt install -y unattended-upgrades fail2ban
sudo dpkg-reconfigure -plow unattended-upgrades
```

Install Docker from Docker's official repository, then add the deploy user to the docker group:

```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker deploy   # log out and back in afterwards
docker compose version           # must print a version
```

## 2. DNS

Create an `A` record for your API hostname (for example `api.kawaai.example`) pointing to the
server's IPv4 address. Caddy needs this in place before it can obtain a certificate.

## 3. Get the code and the model

```bash
sudo mkdir -p /opt/kawaai && sudo chown deploy:deploy /opt/kawaai && cd /opt/kawaai
git clone https://github.com/OPOKA-ERIC/KAWA_AI2.git && cd KAWA_AI2/deploy
```

The model is in `models/student_best.keras` in the repository. If it is not pushed yet, copy it
from your workstation:

```bash
scp models/student_best.keras deploy@<server>:/opt/kawaai/KAWA_AI2/models/
```

## 4. Configure

```bash
cp .env.example .env
nano .env   # set DOMAIN and POSTGRES_PASSWORD (use: openssl rand -base64 32)
chmod 600 .env
```

## 5. Start

```bash
docker compose up -d --build
docker compose ps           # all three should be "running"; db should become "healthy"
docker compose logs -f api  # wait for "Application startup complete"; Ctrl+C to exit
```

Apply the database migrations (they are safe to re-run):

```bash
./migrate.sh
```

Check the public endpoint:

```bash
curl https://<DOMAIN>/v1/health
# {"status":"ok","version":"0.1.0","model_version":"student_best-2026.12","model_loaded":false}
```

Open `https://<DOMAIN>/portal` in a browser to confirm the developer portal loads over HTTPS.

## 6. Create the first partner

```bash
docker compose exec api python -m app.cli create-client --name "Pilot partner" --org "Partner Ltd"
```

The key prints once. Partners can also sign up in the portal themselves and create their own keys.

## 7. Backups

Test one backup, then schedule nightly backups:

```bash
./backup.sh
crontab -e   # add:  30 2 * * * /opt/kawaai/KAWA_AI2/deploy/backup.sh >> /var/log/kawaai-backup.log 2>&1
```

Copy `deploy/backups/` off the server regularly. A backup on the same disk does not protect
against losing the server. Restoring:

```bash
docker compose exec -T db pg_restore -U kawaai -d kawaai --clean --if-exists < backups/<file>.dump
```

## 8. Updates

```bash
cd /opt/kawaai/KAWA_AI2 && git pull
cd deploy && ./migrate.sh && docker compose up -d --build
```

## 9. Monitoring

```bash
docker stats --no-stream        # memory per container; api should stay well under 4 GB
docker compose logs --tail=100 api caddy
curl -s https://<DOMAIN>/v1/health
```

Add an uptime check (for example UptimeRobot or Better Stack) on `https://<DOMAIN>/v1/health`.

## Memory and capacity

- The model is small (128 px input, 5 classes). Most of the API's memory is TensorFlow's
  runtime, which stays flat under load.
- The API runs **one worker**, so the sign-in limiter is per process and the model is loaded once.
  Scale by a bigger server before adding workers; a shared limiter store would be needed first.
- Measured on a 4-core development machine: about **110 ms median (128 ms p95)** per image, and
  about **620 MB** peak memory for the model process. A Contabo vCPU may be slower; measure it after
  deploying (`docker compose exec api python -c ...`, or time real uploads) before promising partners
  a throughput figure.

## Security checklist

- [ ] SSH: keys only, root login disabled
- [ ] Firewall: only 22, 80, 443 open
- [ ] `deploy/.env` is `chmod 600` and not committed
- [ ] `COOKIE_SECURE` is `true` (set in the compose file) — the portal only works over HTTPS
- [ ] Nightly backups running, and copied off the server
- [ ] Database port 5432 is **not** published (it is not in the compose file)
- [ ] Uptime check and alerting in place

## Decisions still open

1. **Keyless internal calls.** Decide whether KawaAI's own services should call the model without
   an API key. The recommended option is a separate internal credential, which keeps one
   auditable access path. The alternative is a network-only route, which we would add only after
   you confirm it.
2. **Managed database instead.** Supabase is an option for the database, instead of the `db`
   container. It would add managed backups and point-in-time recovery, and the migrations already
   target it.
3. **Email.** Sign-up does not verify email addresses yet, and there is no password reset.
   Both need an email provider.
