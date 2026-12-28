<?php
/**
 * Shared DB & API-Football helpers for the All Games scripts.
 * Plugs directly into your existing ../includes/config.php and .env file —
 * no duplicate credentials required.
 */

declare(strict_types=1);

require_once __DIR__ . '/../includes/config.php';

const ALL_GAMES_RETENTION_DAYS = 14;

function allGamesDb(): PDO
{
    static $pdo = null;
    if ($pdo instanceof PDO) {
        return $pdo;
    }

    $host = (string)config('DB_HOST', 'localhost');
    $name = (string)config('DB_NAME', '');
    $user = (string)config('DB_USER', '');
    $pass = (string)config('DB_PASS', '');
    $charset = (string)config('DB_CHARSET', 'utf8mb4');

    $dsn = sprintf('mysql:host=%s;dbname=%s;charset=%s', $host, $name, $charset);
    $pdo = new PDO($dsn, $user, $pass, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);

    return $pdo;
}

function allGamesAssertCli(): void
{
    if (PHP_SAPI !== 'cli') {
        http_response_code(403);
        header('Content-Type: application/json; charset=utf-8');
        echo json_encode(['error' => 'CLI only']);
        exit;
    }
}

/**
 * Performs a GET request to API-Football v3 using credentials from ../includes/config.php (.env).
 * Returns ['http_code' => int, 'body' => ?array, 'error' => ?string]
 */
function allGamesApiGet(string $path, array $query = []): array
{
    $baseUrl = rtrim((string)config('API_BASE', 'https://v3.football.api-sports.io'), '/');
    $apiKey = (string)config('API_KEY', '');
    $apiHost = (string)config('API_HOST', 'v3.football.api-sports.io');

    $url = $baseUrl . '/' . ltrim($path, '/');
    if (!empty($query)) {
        $url .= '?' . http_build_query($query);
    }

    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT => 25,
        CURLOPT_CONNECTTIMEOUT => 10,
        CURLOPT_HTTPHEADER => [
            'x-apisports-key: ' . $apiKey,
            'x-apisports-host: ' . $apiHost,
            'Accept: application/json',
        ],
    ]);

    $raw = curl_exec($ch);
    $httpCode = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $curlErr = curl_error($ch);
    curl_close($ch);

    if ($raw === false) {
        return ['http_code' => $httpCode, 'body' => null, 'error' => $curlErr ?: 'cURL error'];
    }

    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        return ['http_code' => $httpCode, 'body' => null, 'error' => 'Invalid JSON'];
    }

    return ['http_code' => $httpCode, 'body' => $decoded, 'error' => null];
}

function allGamesHasRateLimitError(?array $body, int $httpCode): bool
{
    if ($httpCode === 429) {
        return true;
    }
    if ($body === null || empty($body['errors'])) {
        return false;
    }
    $errText = strtolower(json_encode($body['errors']) ?: '');
    return str_contains($errText, 'rate')
        || str_contains($errText, 'limit')
        || str_contains($errText, 'requests')
        || str_contains($errText, 'too many');
}

function allGamesParsePercentInt(?string $raw): int
{
    if ($raw === null) {
        return 0;
    }
    $clean = trim(str_replace('%', '', $raw));
    if (!is_numeric($clean)) {
        return 0;
    }
    $val = (int)$clean;
    return max(0, min(100, $val));
}
