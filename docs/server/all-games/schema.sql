-- Fultra All Games + Predictions MySQL/MariaDB Schema
-- Run once in phpMyAdmin or MySQL CLI before enabling cron jobs.

CREATE TABLE IF NOT EXISTS `all_games_predictions` (
    `fixture_id` INT UNSIGNED NOT NULL,
    `match_date` DATE NOT NULL,
    `match_timestamp` BIGINT UNSIGNED NOT NULL DEFAULT 0,
    `status_short` VARCHAR(16) NOT NULL DEFAULT 'NS',
    `elapsed` SMALLINT UNSIGNED NULL DEFAULT NULL,
    `home_goals` TINYINT UNSIGNED NULL DEFAULT NULL,
    `away_goals` TINYINT UNSIGNED NULL DEFAULT NULL,

    `league_id` INT UNSIGNED NOT NULL DEFAULT 0,
    `league_name` VARCHAR(120) NOT NULL DEFAULT '',
    `league_country` VARCHAR(80) NOT NULL DEFAULT '',
    `league_logo` VARCHAR(255) NULL DEFAULT NULL,

    `home_team_id` INT UNSIGNED NULL DEFAULT NULL,
    `home_team_name` VARCHAR(120) NOT NULL DEFAULT '',
    `home_team_logo` VARCHAR(255) NULL DEFAULT NULL,

    `away_team_id` INT UNSIGNED NULL DEFAULT NULL,
    `away_team_name` VARCHAR(120) NOT NULL DEFAULT '',
    `away_team_logo` VARCHAR(255) NULL DEFAULT NULL,

    `prediction_fetched` TINYINT(1) NOT NULL DEFAULT 0,
    `winner_id` INT UNSIGNED NULL DEFAULT NULL,
    `winner_name` VARCHAR(120) NULL DEFAULT NULL,
    `win_or_draw` TINYINT(1) NULL DEFAULT NULL,
    `under_over` VARCHAR(16) NULL DEFAULT NULL,
    `advice` VARCHAR(255) NULL DEFAULT NULL,
    `percent_home` TINYINT UNSIGNED NOT NULL DEFAULT 0,
    `percent_draw` TINYINT UNSIGNED NOT NULL DEFAULT 0,
    `percent_away` TINYINT UNSIGNED NOT NULL DEFAULT 0,

    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (`fixture_id`),
    KEY `idx_match_date_ts` (`match_date`, `match_timestamp`),
    KEY `idx_prediction_queue` (`prediction_fetched`, `match_date`, `league_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
