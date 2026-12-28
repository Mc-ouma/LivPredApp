package com.soccertips.predictx.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.gson.annotations.SerializedName
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Keep
data class DailyFixturesResponse(
    @SerializedName("results") val results: Int? = null,
    @SerializedName("errors") val errors: Any? = null,
    @SerializedName("response") val response: List<DailyFixtureDto>? = null,
)

@Keep
data class DailyFixtureDto(
    @SerializedName("fixture") val fixture: DailyFixtureInfoDto? = null,
    @SerializedName("league") val league: DailyLeagueDto? = null,
    @SerializedName("teams") val teams: DailyTeamsDto? = null,
    @SerializedName("goals") val goals: DailyGoalsDto? = null,
)

@Keep
data class DailyFixtureInfoDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("timestamp") val timestamp: Long? = null,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("status") val status: DailyStatusDto? = null,
)

@Keep
data class DailyStatusDto(
    @SerializedName("long") val long: String? = null,
    @SerializedName("short") val short: String? = null,
    @SerializedName("elapsed") val elapsed: Int? = null,
)

@Keep
data class DailyLeagueDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("country") val country: String? = null,
    @SerializedName("logo") val logo: String? = null,
    @SerializedName("flag") val flag: String? = null,
    @SerializedName("season") val season: Int? = null,
    @SerializedName("round") val round: String? = null,
)

@Keep
data class DailyTeamsDto(
    @SerializedName("home") val home: DailyTeamDto? = null,
    @SerializedName("away") val away: DailyTeamDto? = null,
)

@Keep
data class DailyTeamDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("logo") val logo: String? = null,
    @SerializedName("winner") val winner: Boolean? = null,
)

@Keep
data class DailyGoalsDto(
    @SerializedName("home") val home: Int? = null,
    @SerializedName("away") val away: Int? = null,
)

@Keep
data class DailyPredictionResponse(
    @SerializedName("results") val results: Int? = null,
    @SerializedName("errors") val errors: Any? = null,
    @SerializedName("response") val response: List<DailyPredictionEnvelopeDto>? = null,
)

@Keep
data class DailyPredictionEnvelopeDto(
    @SerializedName("predictions") val predictions: DailyPredictionDto? = null,
    @SerializedName("teams") val teams: DailyTeamsDto? = null,
)

@Keep
data class DailyPredictionDto(
    @SerializedName("winner") val winner: DailyWinnerDto? = null,
    @SerializedName("win_or_draw") val winOrDraw: Boolean? = null,
    @SerializedName("under_over") val underOver: String? = null,
    @SerializedName("advice") val advice: String? = null,
    @SerializedName("percent") val percent: DailyPercentDto? = null,
)

@Keep
data class DailyWinnerDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("comment") val comment: String? = null,
)

@Keep
data class DailyPercentDto(
    @SerializedName("home") val home: String? = null,
    @SerializedName("draw") val draw: String? = null,
    @SerializedName("away") val away: String? = null,
)

@Keep
data class CachedAllGamesResponse(
    @SerializedName("date") val date: String? = null,
    @SerializedName("count") val count: Int? = null,
    @SerializedName("games") val games: List<CachedAllGameDto>? = null,
)

@Keep
data class CachedAllGameDto(
    @SerializedName("fixture_id") val fixtureId: Int? = null,
    @SerializedName("match_date") val matchDate: String? = null,
    @SerializedName("timestamp") val timestamp: Long? = null,
    @SerializedName("status_short") val statusShort: String? = null,
    @SerializedName("elapsed") val elapsed: Int? = null,
    @SerializedName("home_goals") val homeGoals: Int? = null,
    @SerializedName("away_goals") val awayGoals: Int? = null,
    @SerializedName("league_id") val leagueId: Int? = null,
    @SerializedName("league_name") val leagueName: String? = null,
    @SerializedName("league_country") val leagueCountry: String? = null,
    @SerializedName("league_logo") val leagueLogo: String? = null,
    @SerializedName("home_team_id") val homeTeamId: Int? = null,
    @SerializedName("home_team") val homeTeam: String? = null,
    @SerializedName("home_logo") val homeLogo: String? = null,
    @SerializedName("away_team_id") val awayTeamId: Int? = null,
    @SerializedName("away_team") val awayTeam: String? = null,
    @SerializedName("away_logo") val awayLogo: String? = null,
    @SerializedName("prediction_fetched") val predictionFetched: Boolean? = null,
    @SerializedName("winner_id") val winnerId: Int? = null,
    @SerializedName("winner_name") val winnerName: String? = null,
    @SerializedName("win_or_draw") val winOrDraw: Boolean? = null,
    @SerializedName("under_over") val underOver: String? = null,
    @SerializedName("advice") val advice: String? = null,
    @SerializedName("percent_home") val percentHome: Int? = null,
    @SerializedName("percent_draw") val percentDraw: Int? = null,
    @SerializedName("percent_away") val percentAway: Int? = null,
)

@Immutable
data class DailyGameItem(
    val fixtureId: Int,
    val leagueId: Int,
    val leagueName: String,
    val leagueCountry: String,
    val leagueLogo: String?,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val kickoffDate: String,
    val kickoffTime: String,
    val timestamp: Long,
    val statusShort: String,
    val elapsed: Int?,
    val homeGoals: Int?,
    val awayGoals: Int?,
    val isTopLeague: Boolean,
) {
    val isLive: Boolean
        get() = statusShort in DailyGamesMapper.LIVE_STATUSES

    val isFinished: Boolean
        get() = statusShort in DailyGamesMapper.FINISHED_STATUSES

    val isUpcoming: Boolean
        get() = !isLive && !isFinished && statusShort !in DailyGamesMapper.CANCELLED_STATUSES

    val formattedScore: String?
        get() = if ((isLive || isFinished) && homeGoals != null && awayGoals != null) {
            "$homeGoals : $awayGoals"
        } else {
            null
        }
}

enum class PredictionMarket {
    WINNER,
    DOUBLE_CHANCE,
    OVER_UNDER,
    COMBO,
}

enum class PickOutcome {
    WON,
    LOST,
    PENDING,
}

@Immutable
data class GamePredictionSummary(
    val pickText: String,
    val homePercent: Int,
    val drawPercent: Int,
    val awayPercent: Int,
    val underOver: String?,
    val markets: Set<PredictionMarket> = emptySet(),
) {
    val hasProbabilities: Boolean
        get() = homePercent + drawPercent + awayPercent > 0
}

sealed interface GamePredictionState {
    data object Idle : GamePredictionState
    data object Loading : GamePredictionState
    data class Loaded(val summary: GamePredictionSummary) : GamePredictionState
    data object Unavailable : GamePredictionState
}

object DailyGamesMapper {
    val LIVE_STATUSES = setOf("1H", "2H", "HT", "ET", "BT", "P", "LIVE")
    val FINISHED_STATUSES = setOf("FT", "AET", "PEN")
    val CANCELLED_STATUSES = setOf("PST", "CANC", "ABD", "AWD", "WO")

    // Ordered list of major global competitions so top fixtures surface first
    private val TOP_LEAGUE_ORDER: Map<Int, Int> = listOf(
        2,   // UEFA Champions League
        3,   // UEFA Europa League
        848, // UEFA Conference League
        39,  // Premier League
        140, // La Liga
        135, // Serie A
        78,  // Bundesliga
        61,  // Ligue 1
        1,   // World Cup
        4,   // Euro Championship
        6,   // Africa Cup of Nations
        9,   // Copa America
        13,  // Copa Libertadores
        88,  // Eredivisie
        94,  // Primeira Liga
        40,  // Championship
        45,  // FA Cup
        48,  // League Cup
        143, // Copa del Rey
        137, // Coppa Italia
        81,  // DFB Pokal
        253, // MLS
        71,  // Serie A Brazil
        128, // Liga Profesional Argentina
        203, // Super Lig
        144, // Jupiler Pro League
        179, // Premiership Scotland
        307, // Pro League Saudi Arabia
    ).withIndex().associate { it.value to it.index }

    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
    private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val OVER_GOAL_PATTERN = Regex("""(\+\d+(\.\d+)?|\bover\b)""")
    private val UNDER_GOAL_PATTERN = Regex("""(-\d+(\.\d+)?|\bunder\b)""")
    private val SIGNED_GOAL_LINE_PATTERN = Regex("""([+-])\s*(\d+(?:\.\d+)?)""")
    private val WORD_GOAL_LINE_PATTERN = Regex("""\b(over|under)\s+(\d+(?:\.\d+)?)""")

    fun mapFixtures(
        dtos: List<DailyFixtureDto>?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<DailyGameItem> {
        if (dtos.isNullOrEmpty()) return emptyList()
        return dtos.mapNotNull { dto -> mapSingleFixture(dto, zoneId) }
            .distinctBy { it.fixtureId }
            .sortedWith(
                compareBy<DailyGameItem>(
                    { statusBucket(it) },
                    { leaguePriority(it.leagueId) },
                    { it.timestamp },
                    { it.leagueName.lowercase(Locale.ROOT) },
                )
            )
    }

    /**
     * Maps the server-cached `all_games.php` payload (fixtures + predictions in a single response)
     * into sorted [DailyGameItem]s and pre-populated [GamePredictionState] entries.
     */
    fun mapCachedGames(
        response: CachedAllGamesResponse?,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<List<DailyGameItem>, Map<Int, GamePredictionState>> {
        val rawGames = response?.games
        if (rawGames.isNullOrEmpty()) return emptyList<DailyGameItem>() to emptyMap()

        val items = ArrayList<DailyGameItem>(rawGames.size)
        val predictions = HashMap<Int, GamePredictionState>(rawGames.size)

        for (dto in rawGames) {
            val fixtureId = dto.fixtureId ?: continue
            val homeName = dto.homeTeam?.trim().takeUnless { it.isNullOrEmpty() } ?: continue
            val awayName = dto.awayTeam?.trim().takeUnless { it.isNullOrEmpty() } ?: continue

            val leagueId = dto.leagueId ?: -1
            val leagueName = dto.leagueName?.trim().takeUnless { it.isNullOrEmpty() } ?: "League"
            val leagueCountry = dto.leagueCountry?.trim().orEmpty()
            val statusShort = dto.statusShort?.trim()?.uppercase(Locale.ROOT).orEmpty().ifEmpty { "NS" }
            val timestamp = dto.timestamp ?: 0L
            val (kickoffDate, kickoffTime) = formatKickoff(dto.matchDate, timestamp, zoneId)

            items += DailyGameItem(
                fixtureId = fixtureId,
                leagueId = leagueId,
                leagueName = leagueName,
                leagueCountry = leagueCountry,
                leagueLogo = dto.leagueLogo?.takeIf { it.isNotBlank() },
                homeTeam = homeName,
                awayTeam = awayName,
                homeLogo = dto.homeLogo?.takeIf { it.isNotBlank() },
                awayLogo = dto.awayLogo?.takeIf { it.isNotBlank() },
                kickoffDate = kickoffDate,
                kickoffTime = kickoffTime,
                timestamp = timestamp,
                statusShort = statusShort,
                elapsed = dto.elapsed,
                homeGoals = dto.homeGoals,
                awayGoals = dto.awayGoals,
                isTopLeague = leagueId in TOP_LEAGUE_ORDER,
            )

            val predDto = DailyPredictionDto(
                winner = if (dto.winnerId != null || !dto.winnerName.isNullOrBlank()) {
                    DailyWinnerDto(id = dto.winnerId, name = dto.winnerName)
                } else {
                    null
                },
                winOrDraw = dto.winOrDraw,
                underOver = dto.underOver,
                advice = dto.advice,
            )
            val pick = buildSymbolicPick(
                pred = predDto,
                homeTeamId = dto.homeTeamId,
                homeTeamName = homeName,
                awayTeamId = dto.awayTeamId,
                awayTeamName = awayName,
            )

            if (pick != null) {
                val resolvedUnderOver = formatGoalSymbol(dto.underOver)
                    ?: formatGoalSymbol(dto.advice)
                predictions[fixtureId] = GamePredictionState.Loaded(
                    GamePredictionSummary(
                        pickText = pick,
                        homePercent = (dto.percentHome ?: 0).coerceIn(0, 100),
                        drawPercent = (dto.percentDraw ?: 0).coerceIn(0, 100),
                        awayPercent = (dto.percentAway ?: 0).coerceIn(0, 100),
                        underOver = resolvedUnderOver,
                        markets = classifyMarkets(predDto),
                    )
                )
            } else if (dto.predictionFetched == true) {
                predictions[fixtureId] = GamePredictionState.Unavailable
            }
        }

        val sortedItems = items
            .distinctBy { it.fixtureId }
            .sortedWith(
                compareBy<DailyGameItem>(
                    { statusBucket(it) },
                    { leaguePriority(it.leagueId) },
                    { it.timestamp },
                    { it.leagueName.lowercase(Locale.ROOT) },
                )
            )
        return sortedItems to predictions
    }

    private fun mapSingleFixture(dto: DailyFixtureDto, zoneId: ZoneId): DailyGameItem? {
        val fixtureId = dto.fixture?.id ?: return null
        val homeName = dto.teams?.home?.name?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
        val awayName = dto.teams?.away?.name?.trim().takeUnless { it.isNullOrEmpty() } ?: return null

        val leagueId = dto.league?.id ?: -1
        val leagueName = dto.league?.name?.trim().takeUnless { it.isNullOrEmpty() } ?: "League"
        val leagueCountry = dto.league?.country?.trim().orEmpty()
        val statusShort = dto.fixture.status?.short?.trim()?.uppercase(Locale.ROOT).orEmpty().ifEmpty { "NS" }

        val timestamp = dto.fixture.timestamp ?: 0L
        val (kickoffDate, kickoffTime) = formatKickoff(dto.fixture.date, timestamp, zoneId)

        return DailyGameItem(
            fixtureId = fixtureId,
            leagueId = leagueId,
            leagueName = leagueName,
            leagueCountry = leagueCountry,
            leagueLogo = dto.league?.logo?.takeIf { it.isNotBlank() },
            homeTeam = homeName,
            awayTeam = awayName,
            homeLogo = dto.teams?.home?.logo?.takeIf { it.isNotBlank() },
            awayLogo = dto.teams?.away?.logo?.takeIf { it.isNotBlank() },
            kickoffDate = kickoffDate,
            kickoffTime = kickoffTime,
            timestamp = timestamp,
            statusShort = statusShort,
            elapsed = dto.fixture.status?.elapsed,
            homeGoals = dto.goals?.home,
            awayGoals = dto.goals?.away,
            isTopLeague = leagueId in TOP_LEAGUE_ORDER,
        )
    }

    private fun formatKickoff(
        isoDate: String?,
        timestamp: Long,
        zoneId: ZoneId,
    ): Pair<String, String> {
        val zoned = when {
            timestamp > 0L -> Instant.ofEpochSecond(timestamp).atZone(zoneId)
            !isoDate.isNullOrBlank() -> runCatching {
                OffsetDateTime.parse(isoDate).atZoneSameInstant(zoneId)
            }.getOrNull()
            else -> null
        }
        return if (zoned != null) {
            zoned.format(DATE_FORMATTER) to zoned.format(TIME_FORMATTER)
        } else {
            val fallbackDate = isoDate?.take(10).orEmpty()
            val fallbackTime = isoDate?.drop(11)?.take(5).orEmpty().ifBlank { "--:--" }
            fallbackDate to fallbackTime
        }
    }

    private fun statusBucket(item: DailyGameItem): Int = when {
        item.isLive -> 0
        item.isUpcoming -> 1
        item.isFinished -> 2
        else -> 3
    }

    private fun leaguePriority(leagueId: Int): Int =
        TOP_LEAGUE_ORDER[leagueId] ?: Int.MAX_VALUE

    fun extractPredictionSummary(response: DailyPredictionResponse?): GamePredictionSummary? {
        val envelope = response?.response?.firstOrNull() ?: return null
        val pred = envelope.predictions ?: return null
        val pick = buildSymbolicPick(
            pred = pred,
            homeTeamId = envelope.teams?.home?.id,
            homeTeamName = envelope.teams?.home?.name,
            awayTeamId = envelope.teams?.away?.id,
            awayTeamName = envelope.teams?.away?.name,
        ) ?: return null
        val resolvedUnderOver = formatGoalSymbol(pred.underOver)
            ?: formatGoalSymbol(pred.advice)
        return GamePredictionSummary(
            pickText = pick,
            homePercent = parsePercent(pred.percent?.home),
            drawPercent = parsePercent(pred.percent?.draw),
            awayPercent = parsePercent(pred.percent?.away),
            underOver = resolvedUnderOver,
            markets = classifyMarkets(pred),
        )
    }

    fun formatGoalSymbol(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lower = raw.trim().lowercase(Locale.ROOT)
        SIGNED_GOAL_LINE_PATTERN.find(lower)?.let { match ->
            val prefix = if (match.groupValues[1] == "+") "O" else "U"
            return "$prefix${match.groupValues[2]}"
        }
        WORD_GOAL_LINE_PATTERN.find(lower)?.let { match ->
            val prefix = if (match.groupValues[1] == "over") "O" else "U"
            return "$prefix${match.groupValues[2]}"
        }
        return null
    }

    fun buildSymbolicPick(
        pred: DailyPredictionDto,
        homeTeamId: Int? = null,
        homeTeamName: String? = null,
        awayTeamId: Int? = null,
        awayTeamName: String? = null,
    ): String? {
        val rawAdvice = pred.advice?.trim().orEmpty()
        val hasValidAdvice = rawAdvice.isNotBlank() &&
            !rawAdvice.equals("No predictions available", ignoreCase = true)
        val adviceLower = if (hasValidAdvice) rawAdvice.lowercase(Locale.ROOT) else ""
        val adviceOutcomePart = adviceLower.substringBefore(" and ")

        val isDoubleChance = (hasValidAdvice && (
            "double chance" in adviceLower ||
                "or draw" in adviceLower ||
                "draw or" in adviceLower
            )) || pred.winOrDraw == true

        val outcomeSymbol = resolveOutcomeSymbol(
            pred = pred,
            adviceOutcomePart = adviceOutcomePart,
            isDoubleChance = isDoubleChance,
            homeTeamId = homeTeamId,
            homeTeamName = homeTeamName,
            awayTeamId = awayTeamId,
            awayTeamName = awayTeamName,
        )

        val adviceGoalSymbol = if (hasValidAdvice) formatGoalSymbol(adviceLower) else null
        val underOverSymbol = formatGoalSymbol(pred.underOver)
        val isCombo = hasValidAdvice && (adviceLower.startsWith("combo") || " and " in adviceLower)

        return when {
            outcomeSymbol != null && isCombo && (adviceGoalSymbol ?: underOverSymbol) != null ->
                "$outcomeSymbol + ${adviceGoalSymbol ?: underOverSymbol}"
            outcomeSymbol != null -> outcomeSymbol
            adviceGoalSymbol != null -> adviceGoalSymbol
            underOverSymbol != null -> underOverSymbol
            hasValidAdvice -> rawAdvice
                .removePrefix("Combo Double chance :")
                .removePrefix("Combo Winner :")
                .removePrefix("Double chance :")
                .removePrefix("Winner :")
                .trim()
                .takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun resolveOutcomeSymbol(
        pred: DailyPredictionDto,
        adviceOutcomePart: String,
        isDoubleChance: Boolean,
        homeTeamId: Int?,
        homeTeamName: String?,
        awayTeamId: Int?,
        awayTeamName: String?,
    ): String? {
        val winnerId = pred.winner?.id
        val winnerName = pred.winner?.name?.trim().orEmpty()
        val homeNorm = homeTeamName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val awayNorm = awayTeamName?.trim()?.lowercase(Locale.ROOT).orEmpty()

        // Explicit 12 (home or away, no draw)
        if (homeNorm.isNotEmpty() && awayNorm.isNotEmpty() &&
            homeNorm in adviceOutcomePart && awayNorm in adviceOutcomePart &&
            "draw" !in adviceOutcomePart
        ) {
            return "12"
        }

        // Pure draw pick
        if (winnerName.equals("draw", ignoreCase = true) ||
            adviceOutcomePart.endsWith(": draw") ||
            adviceOutcomePart == "draw"
        ) {
            return "X"
        }

        // Determine Home vs Away side (ID match first, then team name match, then advice phrasing)
        val isHome = when {
            winnerId != null && homeTeamId != null && winnerId == homeTeamId -> true
            winnerId != null && awayTeamId != null && winnerId == awayTeamId -> false
            homeNorm.isNotEmpty() && winnerName.equals(homeNorm, ignoreCase = true) -> true
            awayNorm.isNotEmpty() && winnerName.equals(awayNorm, ignoreCase = true) -> false
            homeNorm.isNotEmpty() && homeNorm in adviceOutcomePart &&
                (awayNorm.isEmpty() || awayNorm !in adviceOutcomePart) -> true
            awayNorm.isNotEmpty() && awayNorm in adviceOutcomePart &&
                (homeNorm.isEmpty() || homeNorm !in adviceOutcomePart) -> false
            "draw or " in adviceOutcomePart -> false
            " or draw" in adviceOutcomePart -> true
            else -> null
        }

        return when (isHome) {
            true -> if (isDoubleChance) "1X" else "1"
            false -> if (isDoubleChance) "X2" else "2"
            null -> null
        }
    }

    fun classifyMarkets(pred: DailyPredictionDto): Set<PredictionMarket> {
        val markets = mutableSetOf<PredictionMarket>()
        val adviceLower = pred.advice?.trim().orEmpty().lowercase(Locale.ROOT)
        val underOver = pred.underOver?.trim().orEmpty()
        val hasValidAdvice = adviceLower.isNotBlank() && adviceLower != "no predictions available"

        if (hasValidAdvice && (
                adviceLower.startsWith("combo") ||
                    (" and " in adviceLower && ("goals" in adviceLower || "+" in adviceLower || "-" in adviceLower))
                )
        ) {
            markets += PredictionMarket.COMBO
        }

        if ((hasValidAdvice && (
                "double chance" in adviceLower ||
                    "or draw" in adviceLower ||
                    "draw or" in adviceLower
                )) || pred.winOrDraw == true
        ) {
            markets += PredictionMarket.DOUBLE_CHANCE
        }

        if ((hasValidAdvice && (
                adviceLower.startsWith("winner") ||
                    adviceLower.startsWith("combo winner")
                )) || (pred.winOrDraw == false && !pred.winner?.name.isNullOrBlank())
        ) {
            markets += PredictionMarket.WINNER
        }

        if (underOver.startsWith("+") ||
            underOver.startsWith("-") ||
            (hasValidAdvice && (
                OVER_GOAL_PATTERN.containsMatchIn(adviceLower) ||
                    UNDER_GOAL_PATTERN.containsMatchIn(adviceLower)
                ))
        ) {
            markets += PredictionMarket.OVER_UNDER
        }

        return markets
    }

    fun parsePercent(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val digits = raw.trim().removeSuffix("%").trim()
        return digits.toIntOrNull()?.coerceIn(0, 100) ?: 0
    }

    /**
     * Evaluates a compact symbolic pick (e.g. "1", "X", "2", "1X", "X2", "12", "O1.5", "U3.5",
     * "1X + O1.5", "X2 + U3.5") against the finished match score.
     */
    fun evaluatePickOutcome(item: DailyGameItem, pickText: String?): PickOutcome {
        if (!item.isFinished) return PickOutcome.PENDING
        val home = item.homeGoals ?: return PickOutcome.PENDING
        val away = item.awayGoals ?: return PickOutcome.PENDING
        val normalized = pickText?.trim()?.uppercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty()) return PickOutcome.PENDING

        val parts = normalized.split("+").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return PickOutcome.PENDING

        for (part in parts) {
            val partResult = evaluateSinglePickToken(part, home, away) ?: return PickOutcome.PENDING
            if (!partResult) return PickOutcome.LOST
        }
        return PickOutcome.WON
    }

    private fun evaluateSinglePickToken(token: String, home: Int, away: Int): Boolean? {
        return when (token) {
            "1" -> home > away
            "X" -> home == away
            "2" -> away > home
            "1X" -> home >= away
            "X2" -> away >= home
            "12" -> home != away
            else -> {
                val totalGoals = home + away
                when {
                    token.startsWith("O") -> {
                        val line = token.drop(1).toDoubleOrNull() ?: return null
                        totalGoals > line
                    }
                    token.startsWith("U") -> {
                        val line = token.drop(1).toDoubleOrNull() ?: return null
                        totalGoals < line
                    }
                    else -> null
                }
            }
        }
    }

    /**
     * Picks up to [maxCount] preview cards for a locked date tab:
     * 1. Finished matches whose displayed prediction WON (highest priority — e.g. Yesterday)
     * 2. Upcoming fixtures (e.g. Tomorrow when no matches are finished yet)
     * 3. Any remaining fixtures as fallback so the preview never looks empty when games exist
     */
    fun selectLockedPreviewItems(
        items: List<DailyGameItem>,
        predictions: Map<Int, GamePredictionState>,
        maxCount: Int = 2,
    ): List<DailyGameItem> {
        if (items.isEmpty() || maxCount <= 0) return emptyList()

        val selected = ArrayList<DailyGameItem>(maxCount)
        val selectedIds = HashSet<Int>(maxCount)

        // 1. Prioritize finished matches with successful picks
        for (item in items) {
            if (selected.size >= maxCount) break
            val loaded = predictions[item.fixtureId] as? GamePredictionState.Loaded ?: continue
            if (evaluatePickOutcome(item, loaded.summary.pickText) == PickOutcome.WON) {
                selected += item
                selectedIds += item.fixtureId
            }
        }

        // 2. Fill remaining slots with upcoming fixtures (already sorted with top leagues first)
        if (selected.size < maxCount) {
            for (item in items) {
                if (selected.size >= maxCount) break
                if (item.isUpcoming && selectedIds.add(item.fixtureId)) {
                    selected += item
                }
            }
        }

        // 3. Fallback to any remaining items if neither won nor upcoming filled the slots
        if (selected.size < maxCount) {
            for (item in items) {
                if (selected.size >= maxCount) break
                if (selectedIds.add(item.fixtureId)) {
                    selected += item
                }
            }
        }

        return selected
    }

    fun hasApiErrors(errors: Any?): Boolean = when (errors) {
        null -> false
        is Map<*, *> -> errors.isNotEmpty()
        is Collection<*> -> errors.isNotEmpty()
        is String -> errors.isNotBlank()
        else -> false
    }

    fun isRateLimitError(errors: Any?): Boolean {
        val text = errors?.toString()?.lowercase(Locale.ROOT).orEmpty()
        return text.contains("rate") ||
            text.contains("limit") ||
            text.contains("requests") ||
            text.contains("too many")
    }
}
