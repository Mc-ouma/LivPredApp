<?php
/**
 * Public Read-Only All Games JSON Endpoint (Cloudflare-Cached)
 *
 * URL: https://api.scorecastapp.com/scripts/all_games.php?date=2026-12-28
 *
 * IMPORTANT: Do NOT add cli_only() here — this endpoint is called over HTTP
 * by Cloudflare and the Android app.
 */

declare(strict_types=1);

require_once __DIR__ . '/all_games_helpers.php';

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');

$utc = new DateTimeZone('UTC');
$today = (new DateTimeImmutable('now', $utc))->format('Y-m-d');
$date = trim((string)($_GET['date'] ?? $today));

if (!preg_match('/^\d{4}-\d{2}-\d{2}$/', $date)) {
    http_response_code(400);
    echo json_encode(['error' => 'Invalid date format. Expected YYYY-MM-DD']);
    exit;
}

try {
    $pdo = allGamesDb();
    $stmt = $pdo->prepare(<<<SQL
        SELECT
            fixture_id,
            match_date,
            match_timestamp,
            status_short,
            elapsed,
            home_goals,
            away_goals,
            league_id,
            league_name,
            league_country,
            league_logo,
            home_team_id,
            home_team_name,
            home_team_logo,
            away_team_id,
            away_team_name,
            away_team_logo,
            prediction_fetched,
            winner_id,
            winner_name,
            win_or_draw,
            under_over,
            advice,
            percent_home,
            percent_draw,
            percent_away,
            UNIX_TIMESTAMP(updated_at) AS updated_ts
        FROM all_games_predictions
        WHERE match_date = :match_date
        ORDER BY match_timestamp ASC, fixture_id ASC
    SQL);
    $stmt->execute([':match_date' => $date]);
    $rows = $stmt->fetchAll();

    $games = [];
    $maxUpdatedTs = 0;

    foreach ($rows as $r) {
        $uTs = (int)($r['updated_ts'] ?? 0);
        if ($uTs > $maxUpdatedTs) {
            $maxUpdatedTs = $uTs;
        }

        $games[] = [
            'fixture_id' => (int)$r['fixture_id'],
            'match_date' => $r['match_date'],
            'timestamp' => (int)$r['match_timestamp'],
            'status_short' => $r['status_short'],
            'elapsed' => $r['elapsed'] !== null ? (int)$r['elapsed'] : null,
            'home_goals' => $r['home_goals'] !== null ? (int)$r['home_goals'] : null,
            'away_goals' => $r['away_goals'] !== null ? (int)$r['away_goals'] : null,
            'league_id' => (int)$r['league_id'],
            'league_name' => $r['league_name'],
            'league_country' => $r['league_country'],
            'league_logo' => $r['league_logo'],
            'home_team_id' => $r['home_team_id'] !== null ? (int)$r['home_team_id'] : null,
            'home_team' => $r['home_team_name'],
            'home_logo' => $r['home_team_logo'],
            'away_team_id' => $r['away_team_id'] !== null ? (int)$r['away_team_id'] : null,
            'away_team' => $r['away_team_name'],
            'away_logo' => $r['away_team_logo'],
            'prediction_fetched' => ((int)$r['prediction_fetched']) === 1,
            'winner_id' => $r['winner_id'] !== null ? (int)$r['winner_id'] : null,
            'winner_name' => $r['winner_name'],
            'win_or_draw' => $r['win_or_draw'] !== null ? (((int)$r['win_or_draw']) === 1) : null,
            'under_over' => $r['under_over'],
            'advice' => $r['advice'],
            'percent_home' => (int)$r['percent_home'],
            'percent_draw' => (int)$r['percent_draw'],
            'percent_away' => (int)$r['percent_away'],
        ];
    }

    // Cloudflare-friendly Cache-Control headers based on date
    if ($date < $today) {
        header('Cache-Control: public, max-age=3600, s-maxage=86400, stale-while-revalidate=86400');
    } elseif ($date === $today) {
        header('Cache-Control: public, max-age=60, s-maxage=120, stale-while-revalidate=300');
    } else {
        header('Cache-Control: public, max-age=300, s-maxage=900, stale-while-revalidate=1800');
    }

    $etag = '"' . sha1($date . ':' . count($games) . ':' . $maxUpdatedTs) . '"';
    header('ETag: ' . $etag);
    if (isset($_SERVER['HTTP_IF_NONE_MATCH']) && trim((string)$_SERVER['HTTP_IF_NONE_MATCH']) === $etag) {
        http_response_code(304);
        exit;
    }

    echo json_encode([
        'date' => $date,
        'count' => count($games),
        'games' => $games,
    ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
} catch (Throwable $e) {
    @error_log('all_games.php error: ' . $e->getMessage());
    http_response_code(500);
    header('Cache-Control: no-store');
    echo json_encode(['error' => 'Failed to load daily games']);
}
