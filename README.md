# Мурас — backend

REST API of the Мурас digital library: cultural, historical and scientific heritage of Kyrgyzstan,
Kazakhstan, Uzbekistan, Tajikistan and Turkmenistan. The site itself lives in the
[Muras-front](https://github.com/salyamovss/Muras-front) repository.

Stack: Java 21, Spring Boot 4, PostgreSQL 17 (full-text search + `pg_trgm`), Liquibase,
JWT auth, MinIO (S3) for material files, SMTP for email.

## Project layout

- `src/main/java/com/library/muras/auth` — login, tokens, users and permissions
- `catalog` — materials, files, categories, countries, authors, languages, search, review workflow
- `notification` — email and in-app messages between superadmin and admins
- `common` — security, storage, rate limits, error handling
- `src/main/resources/db/changelog` — database migrations, applied automatically on start
- `deploy/` — production docker-compose, nginx configs, backup scripts

Roles: `ADMIN` creates materials and sends them for review, `SUPERADMIN` approves (publishes)
or returns them, manages users and dictionaries. Public endpoints are under `/api/v1/public`.

## Local development

Needs Docker (and JDK 21 to run the backend outside Docker).

Settings are read from a `.env` file in the project root (not committed). Start from the example:

```sh
cp .env.example .env          # fill in MAIL_* to get real emails
```

Everything in Docker:

```sh
docker compose up -d --build  # Postgres on 5433, MinIO on 9000 (console 9001), API on 8080
```

Or only Postgres and MinIO in Docker and the backend from IntelliJ / Maven (it reads the same `.env`):

```sh
docker compose up -d postgres minio
./mvnw spring-boot:run        # needs DB_PASSWORD=mur@s123 and JWT_SECRET in .env
```

After changing `.env` restart the backend: `docker compose up -d backend`.

Swagger UI: http://localhost:8080/swagger-ui/index.html (turned off on the server).

Tests: `./mvnw test`. Some tests start a real Postgres through Testcontainers, they are skipped
when Docker is not running.

## Environment variables

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5433/muras_library` | Database |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5433`, `muras_library` | Used to build the database address when `DB_URL` is not set |
| `DB_USERNAME` / `DB_PASSWORD` | `library_user` / — | Database user |
| `JWT_SECRET` | — (required) | Token signing key, base64, 32+ bytes |
| `CORS_ALLOWEDORIGINS` | `http://localhost:3000` | Site address. Must be set on the server, otherwise logins and saves from the site get 403 |
| `API_DOCS_ENABLED` | `true` | Swagger UI, `false` on the server |
| `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET` | local MinIO | File storage |
| `S3_REGION`, `S3_CREATE_BUCKET` | `us-east-1`, `true` | For Cloudflare R2: `auto` and `false` |
| `S3_CHUNKED_ENCODING` | `true` | `false` for Cloudflare R2, it rejects chunked uploads |
| `STORAGE_DISK_PATH` | `/` | Folder on the disk that holds the files, used for the free space shown to superadmins |
| `STORAGE_LOW_SPACE_PERCENT` | `10` | Below this share of free space the admin panel shows a warning |
| `MAIL_ENABLED` | `false` | When `false`, letters are only written to the log |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | | SMTP |
| `MAIL_ADMIN_URL` | `http://localhost:3000/admin` | Admin panel link in letters |
| `SUPPORT_EMAIL` | | Mailbox for the "Support the project" form. A superadmin can override it in the admin panel; if both are empty, letters go to all superadmins |
| `TRANSLATION_PROVIDER` | `mymemory` | Service behind the "Translate" button in the material form: `mymemory` (free, no key) or `azure` |
| `TRANSLATION_EMAIL` | | For `mymemory`: any working email, raises the free daily limit to ~50,000 characters |
| `TRANSLATION_API_KEY`, `TRANSLATION_REGION` | | For `azure`: Translator key and region (e.g. `westeurope`) |
| `RATE_LIMIT_ENABLED`, `RATE_LIMIT_LOGIN`, `RATE_LIMIT_API`, ... | see `application.properties` | Request limits per IP |
| `MAX_UPLOAD_SIZE` | `2GB` | Largest upload |

## Deploy to the server

Everything runs in Docker: Postgres, MinIO, backend and nginx with the built site.
Only ports 80 and 443 are open to the internet.

1. Install Docker with the compose plugin, open ports 22, 80, 443 in the firewall.
2. Clone both repositories next to each other:
   ```sh
   sudo mkdir -p /opt/muras && cd /opt/muras
   git clone https://github.com/salyamovss/Muras.git
   git clone https://github.com/salyamovss/Muras-front.git
   ```
3. Create the config and fill in every empty value (commands for generating passwords are in the file):
   ```sh
   cd /opt/muras/Muras/deploy
   cp .env.example .env
   chmod 600 .env
   nano .env
   ```
4. Start: `docker compose up -d --build`. The first build takes several minutes.
   Check: `docker compose ps`, `docker compose logs -f backend`, open `http://<server-ip>/`.
5. HTTPS (after the domain points to the server). Replace `muras.kg` and the email:
   ```sh
   docker compose run --rm certbot certonly --webroot -w /var/www/certbot \
       -d muras.kg --email admin@muras.kg --agree-tos --no-eff-email
   ```
   Put the real domain into `nginx/https.conf` (`server_name` and both certificate paths),
   set `NGINX_CONF=https.conf` in `.env`, then `docker compose up -d web`.
   Renewal, add to root's crontab (`sudo crontab -e`):
   ```
   0 4 * * 1 cd /opt/muras/Muras/deploy && docker compose run --rm certbot renew && docker compose exec web nginx -s reload
   ```
6. Backups, also in crontab:
   ```
   0 3 * * * /opt/muras/Muras/deploy/scripts/backup.sh >> /var/log/muras-backup.log 2>&1
   ```
   It saves a database dump and an archive of the uploaded files into `BACKUP_DIR` and removes
   archives older than `BACKUP_KEEP_DAYS`. Copy that folder to another machine from time to time.
   Restore: `scripts/restore.sh <db_*.dump> <files_*.tar.gz>` (replaces the current data).

Update after new commits:

```sh
cd /opt/muras/Muras && git pull
cd /opt/muras/Muras-front && git pull
cd /opt/muras/Muras/deploy && docker compose up -d --build
```

MinIO console is bound to the server's localhost only:
`ssh -L 9001:127.0.0.1:9001 user@server`, then open http://localhost:9001.

## Deploy on Render

Temporary setup on the free plan: `render.yaml` describes the API (Docker), the site
(static site from `muras-front`) and a Postgres database. Files are kept in Cloudflare R2,
because the disk of a free Render service is wiped on every restart.

1. In Cloudflare R2 create a bucket `muras-files` and an API token with "Object Read & Write"
   for that bucket. Keep the Access Key ID, the Secret Access Key and the S3 endpoint
   `https://<account id>.r2.cloudflarestorage.com`.
2. In Render: New > Blueprint, pick this repository. Render asks for the values marked `sync: false`:
   - `CORS_ALLOWEDORIGINS`: `https://muras-web.onrender.com`
   - `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`: from step 1
   - `VITE_API_URL`: `https://muras-api.onrender.com`
3. After the first deploy check the real addresses of both services in the dashboard. If Render
   added a suffix to a name, fix `CORS_ALLOWEDORIGINS` (API) and `VITE_API_URL` (site), then
   redeploy the site, `VITE_API_URL` is built into it.

Limits of the free plan: the API sleeps after 15 minutes without requests and the first request
then takes about a minute; the free database expires 30 days after it was created.
Mail stays off until `MAIL_*` and `MAIL_ENABLED=true` are set in the API's Environment tab.

## Launch checklist

- [ ] All secrets in `.env` are long random values: `DB_PASSWORD`, `JWT_SECRET`, `MINIO_ROOT_PASSWORD`.
      Changing `JWT_SECRET` later logs everybody out, nothing else breaks.
- [ ] `CORS_ALLOWEDORIGINS` is the real address, e.g. `https://muras.kg`.
- [ ] `API_DOCS_ENABLED=false`.
- [ ] Change the password of the first superadmin `Aigine`: its hash is in migration 030, which is
      public in this repository. Log in, open Users, set a new password. If the old password is not
      known, set it in the database:
      ```sh
      docker compose exec postgres psql -U library_user -d muras_library -c "CREATE EXTENSION IF NOT EXISTS pgcrypto"
      docker compose exec postgres psql -U library_user -d muras_library \
          -c "UPDATE users SET crypted_password = crypt('NEW_PASSWORD', gen_salt('bf', 10)) WHERE username = 'Aigine'"
      ```
- [ ] Set the superadmin's real email in the profile, admins write to it.
- [ ] SMTP filled in and `MAIL_ENABLED=true`. Check by sending a message to an admin.
- [ ] Mailbox for the support form set (`SUPPORT_EMAIL` or Admin panel > Messages). Send a test message from the "Support the project" page.
- [ ] `TRANSLATION_EMAIL` set (see "Automatic translation" below). Check: open a new material,
      fill the English title and press "Translate to other languages".
- [ ] Donation QR code uploaded (Admin panel > Messages > "Support the project page"). Until then the page shows no QR block.
- [ ] HTTPS works, then uncomment the `Strict-Transport-Security` line in
      `deploy/nginx/snippets/muras-security-headers.conf` and run `docker compose restart web`.
- [ ] Backup cron is set and one backup was restored on a test machine.
- [ ] The texts and contacts on the About / Contacts / Support / Terms pages are filled in
      (frontend, `src/pages/info/content.ts`).

## Automatic translation

The material form can fill the other languages from the one the admin wrote (or from the original
language). Two services are supported, chosen with `TRANSLATION_PROVIDER`.

### MyMemory (default)

Free, no account, key or card. Nothing has to be set.

- Limit: about 5,000 characters a day per server. With `TRANSLATION_EMAIL=<any working email>`
  it is about 50,000 characters a day (one material with a long description is roughly
  3,000-6,000 characters for two languages). When the limit is used up, the form says so and
  translation works again the next day.
- Long descriptions are sent in pieces of up to 450 bytes, the service does not accept more.
- Quality is lower than Azure or Google, especially for Kyrgyz, so admins must read the result.

### Azure Translator

Better quality, 2 million characters a month free on the F0 tier, but needs an Azure account.

1. Sign up at portal.azure.com.
2. Create a resource > "Translator" > Create. Pricing tier: **Free F0**. Remember the region.
3. Open the resource > "Keys and Endpoint", copy "KEY 1" and "Location/Region".
4. In `deploy/.env`:
   ```
   TRANSLATION_PROVIDER=azure
   TRANSLATION_API_KEY=<KEY 1>
   TRANSLATION_REGION=<Location/Region, e.g. westeurope>
   ```

After changing these values run `docker compose up -d backend`. If something is wrong (bad key,
limit used up) the form shows the reason given by the service.
