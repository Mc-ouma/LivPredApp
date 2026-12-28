<?php
// Daily Fixtures & Predictions Cron Job (CLI only)
//
// Schedule in cPanel:
//   10 0 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php
//   0  6 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php
//   0 12 * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_fetch_all_games.php
//
// Behavior:
// - Every Sunday (UTC): fetches fixtures up to 7 days in advance (today through +7 days).
// - Monday–Saturday: fetches fixtures for today + tomorrow (to catch schedule updates),
//   while continuing to populate any remaining unfetched predictions across today..+7 days.
// - Optional CLI flags:
//     php cron_fetch_all_games.php --days=7 --limit=400

declare(strict_types=1);

require_once __DIR__ . '/all_games_helpers.php';

allGamesAssertCli();
@set_time_limit(300);

$pdo = allGamesDb();

// Prevent overlapping cron executions
$lockStmt = $pdo->query("SELECT GET_LOCK('fultra_all_games_fetch', 0) AS locked");
if ((int)$lockStmt->fetchColumn() !== 1) {
    echo json_encode(['status' => 'skipped', 'reason' => 'Another fetch job is already running']) . PHP_EOL;
    exit;
}

$startedAt = microtime(true);
$utc = new DateTimeZone('UTC');
$now = new DateTimeImmutable('now', $utc);
$isSunday = ((int)$now->format('w')) === 0; // 0 = Sunday in UTC

// Parse optional CLI overrides (--days=7, --limit=300, or positional limit)
$daysAhead = $isSunday ? 7 : 1;
$batchLimit = 300;
foreach (array_slice($argv ?? [], 1) as $arg) {
    if (str_starts_with($arg, '--days=')) {
        $daysAhead = (int)substr($arg, 7);
    } elseif (str_starts_with($arg, '--limit=')) {
        $batchLimit = (int)substr($arg, 8);
    } elseif (is_numeric($arg)) {
        $batchLimit = (int)$arg;
    }
}
$daysAhead = max(0, min(14, $daysAhead));
$batchLimit = max(1, min(600, $batchLimit));

$today = $now->format('Y-m-d');
$tomorrow = $now->modify('+1 day')->format('Y-m-d');
$horizonEnd = $now->modify('+7 days')->format('Y-m-d');

$datesToFetch = [];
for ($i = 0; $i <= $daysAhead; $i++) {
    $datesToFetch[] = $now->modify("+{$i} days")->format('Y-m-d');
}

$stats = [
    'is_sunday' => $isSunday,
    'days_ahead' => $daysAhead,
    'dates_fetched' => $datesToFetch,
    'fixtures_upserted' => 0,
    'predictions_fetched' => 0,
    'predictions_empty_finalized' => 0,
    'predictions_deferred_future' => 0,
    'pending_remaining' => 0,
    'rate_limited' => false,
    'deleted_old' => 0,
];

try {
    $upsertFixtureStmt = $pdo->prepare(<<<SQL
        INSERT INTO all_games_predictions (
            fixture_id, match_date, match_timestamp, status_short, elapsed,
            home_goals, away_goals,
            league_id, league_name, league_country, league_logo,
            home_team_id, home_team_name, home_team_logo,
            away_team_id, away_team_name, away_team_logo
        ) VALUES (
            :fixture_id, :match_date, :match_timestamp, :status_short, :elapsed,
            :home_goals, :away_goals,
            :league_id, :league_name, :league_country, :league_logo,
            :home_team_id, :home_team_name, :home_team_logo,
            :away_team_id, :away_team_name, :away_team_logo
        )
        ON DUPLICATE KEY UPDATE
            match_date = VALUES(match_date),
            match_timestamp = VALUES(match_timestamp),
            status_short = VALUES(status_short),
            elapsed = VALUES(elapsed),
            home_goals = VALUES(home_goals),
            away_goals = VALUES(away_goals),
            league_name = VALUES(league_name),
            league_country = VALUES(league_country),
            league_logo = VALUES(league_logo),
            home_team_name = VALUES(home_team_name),
            home_team_logo = VALUES(home_team_logo),
            away_team_name = VALUES(away_team_name),
            away_team_logo = VALUES(away_team_logo)
    SQL);

    // Step 1: Fetch fixtures (Sunday: today..+7d; Mon–Sat: today..+1d)
    foreach ($datesToFetch as $targetDate) {
        $res = allGamesApiGet('fixtures', [
            'date' => $targetDate,
            'timezone' => 'UTC',
        ]);
        if (allGamesHasRateLimitError($res['body'], $res['http_code'])) {
            $stats['rate_limited'] = true;
            break;
        }
        $rows = $res['body']['response'] ?? [];
        if (!is_array($rows)) {
            continue;
        }

        foreach ($rows as $row) {
            $fixtureId = (int)($row['fixture']['id'] ?? 0);
            $homeName = trim((string)($row['teams']['home']['name'] ?? ''));
            $awayName = trim((string)($row['teams']['away']['name'] ?? ''));
            if ($fixtureId <= 0 || $homeName === '' || $awayName === '') {
                continue;
            }

            $upsertFixtureStmt->execute([
                ':fixture_id' => $fixtureId,
                ':match_date' => $targetDate,
                ':match_timestamp' => (int)($row['fixture']['timestamp'] ?? 0),
                ':status_short' => strtoupper(trim((string)($row['fixture']['status']['short'] ?? 'NS'))),
                ':elapsed' => isset($row['fixture']['status']['elapsed']) ? (int)$row['fixture']['status']['elapsed'] : null,
                ':home_goals' => isset($row['goals']['home']) ? (int)$row['goals']['home'] : null,
                ':away_goals' => isset($row['goals']['away']) ? (int)$row['goals']['away'] : null,
                ':league_id' => (int)($row['league']['id'] ?? 0),
                ':league_name' => trim((string)($row['league']['name'] ?? 'League')),
                ':league_country' => trim((string)($row['league']['country'] ?? '')),
                ':league_logo' => ($row['league']['logo'] ?? null) ?: null,
                ':home_team_id' => isset($row['teams']['home']['id']) ? (int)$row['teams']['home']['id'] : null,
                ':home_team_name' => $homeName,
                ':home_team_logo' => ($row['teams']['home']['logo'] ?? null) ?: null,
                ':away_team_id' => isset($row['teams']['away']['id']) ? (int)$row['teams']['away']['id'] : null,
                ':away_team_name' => $awayName,
                ':away_team_logo' => ($row['teams']['away']['logo'] ?? null) ?: null,
            ]);
            $stats['fixtures_upserted']++;
        }

        usleep(150000);
    }

    // Step 2: Fetch predictions for unfetched fixtures across the next 7 days
    // Always prioritize nearest match dates and major leagues first.
    if (!$stats['rate_limited']) {
        $pendingStmt = $pdo->prepare(<<<SQL
            SELECT fixture_id, match_date
            FROM all_games_predictions
            WHERE prediction_fetched = 0
              AND match_date BETWEEN :today AND :horizon_end
            ORDER BY
              match_date ASC,
              CASE WHEN league_id IN (2,3,848,39,140,135,78,61,1,4,6,9,13,88,94,40,45,48,143,137,81,253,71,128,203,144,179,307) THEN 0 ELSE 1 END ASC,
              match_timestamp ASC
            LIMIT :batch_limit
        SQL);
        $pendingStmt->bindValue(':today', $today);
        $pendingStmt->bindValue(':horizon_end', $horizonEnd);
        $pendingStmt->bindValue(':batch_limit', $batchLimit, PDO::PARAM_INT);
        $pendingStmt->execute();
        $pendingRows = $pendingStmt->fetchAll();

        $updatePredStmt = $pdo->prepare(<<<SQL
            UPDATE all_games_predictions
            SET prediction_fetched = 1,
                winner_id = :winner_id,
                winner_name = :winner_name,
                win_or_draw = :win_or_draw,
                under_over = :under_over,
                advice = :advice,
                percent_home = :percent_home,
                percent_draw = :percent_draw,
                percent_away = :percent_away
            WHERE fixture_id = :fixture_id
        SQL);

        foreach ($pendingRows as $pending) {
            $fixtureId = (int)$pending['fixture_id'];
            $fixtureDate = (string)$pending['match_date'];

            $res = allGamesApiGet('predictions', ['fixture' => (string)$fixtureId]);
            if (allGamesHasRateLimitError($res['body'], $res['http_code'])) {
                $stats['rate_limited'] = true;
                break;
            }
            if ($res['body'] === null || $res['http_code'] >= 500) {
                usleep(250000);
                continue;
            }

            $pred = $res['body']['response'][0]['predictions'] ?? null;
            $adviceRaw = is_array($pred) && isset($pred['advice']) ? trim((string)$pred['advice']) : '';
            $hasUsablePrediction = is_array($pred) && (
                ($adviceRaw !== '' && strcasecmp($adviceRaw, 'No predictions available') !== 0)
                || !empty($pred['winner']['name'])
                || !empty($pred['under_over'])
            );

            if ($hasUsablePrediction) {
                $winOrDraw = $pred['win_or_draw'] ?? null;
                $adviceVal = $adviceRaw !== '' ? substr($adviceRaw, 0, 250) : null;
                $updatePredStmt->execute([
                    ':fixture_id' => $fixtureId,
                    ':winner_id' => isset($pred['winner']['id']) ? (int)$pred['winner']['id'] : null,
                    ':winner_name' => isset($pred['winner']['name']) ? trim((string)$pred['winner']['name']) : null,
                    ':win_or_draw' => is_bool($winOrDraw) ? ($winOrDraw ? 1 : 0) : null,
                    ':under_over' => isset($pred['under_over']) && trim((string)$pred['under_over']) !== ''
                        ? trim((string)$pred['under_over'])
                        : null,
                    ':advice' => $adviceVal,
                    ':percent_home' => allGamesParsePercentInt($pred['percent']['home'] ?? null),
                    ':percent_draw' => allGamesParsePercentInt($pred['percent']['draw'] ?? null),
                    ':percent_away' => allGamesParsePercentInt($pred['percent']['away'] ?? null),
                ]);
                $stats['predictions_fetched']++;
            } elseif ($fixtureDate <= $tomorrow) {
                // Within 24-48h of kickoff and still no prediction: finalize so we don't re-query forever
                $updatePredStmt->execute([
                    ':fixture_id' => $fixtureId,
                    ':winner_id' => null,
                    ':winner_name' => null,
                    ':win_or_draw' => null,
                    ':under_over' => null,
                    ':advice' => null,
                    ':percent_home' => 0,
                    ':percent_draw' => 0,
                    ':percent_away' => 0,
                ]);
                $stats['predictions_empty_finalized']++;
            } else {
                // Match is 2-7 days out and API-Football hasn't published a prediction yet:
                // leave prediction_fetched = 0 so a later run retries closer to kickoff.
                $stats['predictions_deferred_future']++;
            }

            // Pace calls (~4.5 req/s) to stay safely within API-Football rate limits
            usleep(220000);
        }
    }

    // Count how many unfetched fixtures remain in the 7-day window
    $remStmt = $pdo->prepare(
        'SELECT COUNT(*) FROM all_games_predictions WHERE prediction_fetched = 0 AND match_date BETWEEN :today AND :horizon_end'
    );
    $remStmt->execute([':today' => $today, ':horizon_end' => $horizonEnd]);
    $stats['pending_remaining'] = (int)$remStmt->fetchColumn();

    // Step 3: Clean up old fixtures beyond retention window
    $cutoff = $now->modify('-' . ALL_GAMES_RETENTION_DAYS . ' days')->format('Y-m-d');
    $deleteStmt = $pdo->prepare('DELETE FROM all_games_predictions WHERE match_date < :cutoff');
    $deleteStmt->execute([':cutoff' => $cutoff]);
    $stats['deleted_old'] = $deleteStmt->rowCount();

    echo json_encode([
        'status' => 'ok',
        'elapsed_sec' => round(microtime(true) - $startedAt, 2),
        'stats' => $stats,
    ]) . PHP_EOL;
} finally {
    $pdo->query("SELECT RELEASE_LOCK('fultra_all_games_fetch')");
}
