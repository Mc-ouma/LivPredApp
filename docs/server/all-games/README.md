# All Games Server Setup (PHP + MySQL + Cloudflare Cache)

This backend plugs directly into your existing `../includes/config.php` and `.env` file (no duplicate DB or API credentials needed).

## 1. Create the MySQL Table
Run [`schema.sql`](schema.sql) in phpMyAdmin or MySQL CLI against your existing database (`DB_NAME` in `.env`).

## 2. Upload Scripts to `/scripts/`
Upload these 4 files into `api.scorecastapp.com/scripts/`:
- [`all_games_helpers.php`](all_games_helpers.php) — loads `../includes/config.php`, connects via PDO, and calls API-Football with your `.env` keys
- [`all_games.php`](all_games.php) — public read-only JSON endpoint (Cloudflare-cached)
- [`cron_fetch_all_games.php`](cron_fetch_all_games.php) — CLI-only daily fixtures & predictions fetcher
- [`cron_update_live_scores.php`](cron_update_live_scores.php) — CLI-only 5-minute live score updater

Update `/scripts/.htaccess` so only `all_games.php` is publicly readable over HTTP while all cron/helper scripts remain denied:
```apache
Require all denied

<Files "all_games.php">
    Require all granted
</Files>
```

## 3. Configure cPanel Cron Jobs
Replace `/home/USER/...` with your actual server path:

```cron
# Fetch fixtures & unfetched predictions (3x daily; automatically fetches up to +7 days every Sunday)
10 0 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php >/dev/null 2>&1
0  6 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php >/dev/null 2>&1
0 12 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php >/dev/null 2>&1

# Refresh live scores & match statuses (1 API call per run)
*/5 * * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_update_live_scores.php >/dev/null 2>&1
```

Test manually once via SSH/Terminal (or pass `--days=7` on any day to force a 7-day fetch immediately):
```bash
php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php --days=7
```
Then open `https://api.scorecastapp.com/scripts/all_games.php` in your browser to verify the JSON response.

## 4. Configure Cloudflare Cache Rule (Free Plan)
1. Open Cloudflare Dashboard → `scorecastapp.com` → **Caching → Cache Rules → Create rule**.
2. **Rule name:** `Cache All Games JSON`
3. **When incoming requests match:** `URI Path` `equals` `/scripts/all_games.php`
4. **Cache eligibility:** `Eligible for cache`
5. **Edge TTL:** `Use cache-control header if present, bypass cache if not`
6. Save & deploy. Verify with `curl -I "https://api.scorecastapp.com/scripts/all_games.php"` and check for `cf-cache-status: HIT` on the second request.
