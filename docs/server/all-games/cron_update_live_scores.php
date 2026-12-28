<?php
// Lightweight Live Scores & Match Status Cron Job (CLI only)
//
// Schedule in cPanel (recommended: every 3 or 5 minutes):
//   */5 * * * * /usr/local/bin/php /home/USER/api.scorecastapp.com/scripts/cron_update_live_scores.php
//
// Uses ONLY 1 API-Football request per run (never calls /predictions).

declare(strict_types=1);

require_once __DIR__ . '/all_games_helpers.php';

allGamesAssertCli();
@set_time_limit(60);

$pdo = allGamesDb();
$utc = new DateTimeZone('UTC');
$now = new DateTimeImmutable('now', $utc);
$today = $now->format('Y-m-d');

// During the first 3 hours after midnight UTC, also finalize late-night matches from yesterday
$datesToRefresh = [$today];
if ((int)$now->format('H') < 3) {
    $datesToRefresh[] = $now->modify('-1 day')->format('Y-m-d');
}

$updateStmt = $pdo->prepare(<<<SQL
    UPDATE all_games_predictions
    SET status_short = :status_short,
        elapsed = :elapsed,
        home_goals = :home_goals,
        away_goals = :away_goals
    WHERE fixture_id = :fixture_id
SQL);

$updated = 0;
foreach ($datesToRefresh as $dateStr) {
    $res = allGamesApiGet('fixtures', [
        'date' => $dateStr,
        'timezone' => 'UTC',
    ]);
    if (allGamesHasRateLimitError($res['body'], $res['http_code'])) {
        echo json_encode(['status' => 'rate_limited', 'updated' => $updated]) . PHP_EOL;
        exit;
    }

    $rows = $res['body']['response'] ?? [];
    if (!is_array($rows)) {
        continue;
    }

    foreach ($rows as $row) {
        $fixtureId = (int)($row['fixture']['id'] ?? 0);
        if ($fixtureId <= 0) {
            continue;
        }
        $updateStmt->execute([
            ':fixture_id' => $fixtureId,
            ':status_short' => strtoupper(trim((string)($row['fixture']['status']['short'] ?? 'NS'))),
            ':elapsed' => isset($row['fixture']['status']['elapsed']) ? (int)$row['fixture']['status']['elapsed'] : null,
            ':home_goals' => isset($row['goals']['home']) ? (int)$row['goals']['home'] : null,
            ':away_goals' => isset($row['goals']['away']) ? (int)$row['goals']['away'] : null,
        ]);
        if ($updateStmt->rowCount() > 0) {
            $updated++;
        }
    }
}

echo json_encode([
    'status' => 'ok',
    'dates' => $datesToRefresh,
    'updated' => $updated,
]) . PHP_EOL;
