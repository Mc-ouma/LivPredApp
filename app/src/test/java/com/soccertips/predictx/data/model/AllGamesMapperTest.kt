package com.soccertips.predictx.data.model

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllGamesMapperTest {

    @Test
    fun `mapFixtures sorts live first then top leagues then chronological kickoff`() {
        val minorUpcoming = DailyFixtureDto(
            fixture = DailyFixtureInfoDto(id = 1, timestamp = 1_700_000_000L, status = DailyStatusDto(short = "NS")),
            league = DailyLeagueDto(id = 9999, name = "Regional Cup", country = "Testland"),
            teams = DailyTeamsDto(
                home = DailyTeamDto(id = 10, name = "Alpha FC"),
                away = DailyTeamDto(id = 11, name = "Beta FC"),
            ),
            goals = DailyGoalsDto(home = null, away = null),
        )
        val premierLeagueUpcoming = DailyFixtureDto(
            fixture = DailyFixtureInfoDto(id = 2, timestamp = 1_700_003_600L, status = DailyStatusDto(short = "NS")),
            league = DailyLeagueDto(id = 39, name = "Premier League", country = "England"),
            teams = DailyTeamsDto(
                home = DailyTeamDto(id = 20, name = "Arsenal"),
                away = DailyTeamDto(id = 21, name = "Chelsea"),
            ),
            goals = DailyGoalsDto(home = null, away = null),
        )
        val liveMatch = DailyFixtureDto(
            fixture = DailyFixtureInfoDto(id = 3, timestamp = 1_699_998_000L, status = DailyStatusDto(short = "2H", elapsed = 67)),
            league = DailyLeagueDto(id = 78, name = "Bundesliga", country = "Germany"),
            teams = DailyTeamsDto(
                home = DailyTeamDto(id = 30, name = "Bayern"),
                away = DailyTeamDto(id = 31, name = "Dortmund"),
            ),
            goals = DailyGoalsDto(home = 2, away = 1),
        )
        val finishedMatch = DailyFixtureDto(
            fixture = DailyFixtureInfoDto(id = 4, timestamp = 1_699_990_000L, status = DailyStatusDto(short = "FT")),
            league = DailyLeagueDto(id = 2, name = "UEFA Champions League", country = "World"),
            teams = DailyTeamsDto(
                home = DailyTeamDto(id = 40, name = "Real Madrid"),
                away = DailyTeamDto(id = 41, name = "Inter"),
            ),
            goals = DailyGoalsDto(home = 3, away = 0),
        )
        val malformedMissingTeam = DailyFixtureDto(
            fixture = DailyFixtureInfoDto(id = 5, timestamp = 1_700_000_000L, status = DailyStatusDto(short = "NS")),
            league = DailyLeagueDto(id = 39, name = "Premier League"),
            teams = DailyTeamsDto(home = DailyTeamDto(id = 50, name = null), away = DailyTeamDto(id = 51, name = "Everton")),
        )

        val mapped = DailyGamesMapper.mapFixtures(
            dtos = listOf(finishedMatch, minorUpcoming, malformedMissingTeam, premierLeagueUpcoming, liveMatch),
            zoneId = ZoneId.of("UTC"),
        )

        assertEquals(listOf(3, 2, 1, 4), mapped.map { it.fixtureId })
        assertTrue(mapped[0].isLive)
        assertEquals("2 : 1", mapped[0].formattedScore)
        assertTrue(mapped[1].isTopLeague)
        assertNull(mapped[1].formattedScore)
        assertFalse(mapped[2].isTopLeague)
        assertTrue(mapped[3].isFinished)
        assertEquals("3 : 0", mapped[3].formattedScore)
    }

    @Test
    fun `extractPredictionSummary converts advice into compact football symbols and parses percentages`() {
        val response = DailyPredictionResponse(
            response = listOf(
                DailyPredictionEnvelopeDto(
                    predictions = DailyPredictionDto(
                        winner = DailyWinnerDto(id = 42, name = "Arsenal", comment = "Win or draw"),
                        winOrDraw = true,
                        underOver = "+1.5",
                        advice = "Combo Double chance : Arsenal or draw and +1.5 goals",
                        percent = DailyPercentDto(home = "45%", draw = "35%", away = "20%"),
                    ),
                    teams = DailyTeamsDto(
                        home = DailyTeamDto(id = 42, name = "Arsenal"),
                        away = DailyTeamDto(id = 49, name = "Chelsea"),
                    ),
                )
            )
        )

        val summary = DailyGamesMapper.extractPredictionSummary(response)
        assertNotNull(summary)
        assertEquals("1X + O1.5", summary!!.pickText)
        assertEquals("O1.5", summary.underOver)
        assertEquals(45, summary.homePercent)
        assertEquals(35, summary.drawPercent)
        assertEquals(20, summary.awayPercent)
        assertTrue(summary.hasProbabilities)
        assertEquals(
            setOf(PredictionMarket.COMBO, PredictionMarket.DOUBLE_CHANCE, PredictionMarket.OVER_UNDER),
            summary.markets
        )
    }

    @Test
    fun `buildSymbolicPick maps 1, X, 2, 1X, X2, O, U, and combos cleanly`() {
        // Home win -> 1
        assertEquals(
            "1",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = DailyWinnerDto(id = 10, name = "FC Porto"),
                    winOrDraw = false,
                    advice = "Winner : FC Porto",
                ),
                homeTeamId = 10,
                homeTeamName = "FC Porto",
                awayTeamId = 20,
                awayTeamName = "Nacional",
            )
        )

        // Away win -> 2
        assertEquals(
            "2",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = DailyWinnerDto(id = 20, name = "Al Ula"),
                    winOrDraw = false,
                    advice = "Winner : Al Ula",
                ),
                homeTeamId = 10,
                homeTeamName = "Al Jandal",
                awayTeamId = 20,
                awayTeamName = "Al Ula",
            )
        )

        // Draw or Away -> X2
        assertEquals(
            "X2",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = DailyWinnerDto(id = 20, name = "Canberra United W"),
                    winOrDraw = true,
                    advice = "Double chance : draw or Canberra United W",
                ),
                homeTeamId = 10,
                homeTeamName = "Western Sydney Wanderers W",
                awayTeamId = 20,
                awayTeamName = "Canberra United W",
            )
        )

        // Draw -> X
        assertEquals(
            "X",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = DailyWinnerDto(id = null, name = "Draw"),
                    winOrDraw = false,
                    advice = "Winner : Draw",
                ),
                homeTeamId = 10,
                homeTeamName = "Team A",
                awayTeamId = 20,
                awayTeamName = "Team B",
            )
        )

        // Combo Away + Under 3.5 -> X2 + U3.5
        assertEquals(
            "X2 + U3.5",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = DailyWinnerDto(id = 20, name = "SC Braga"),
                    winOrDraw = true,
                    underOver = "-3.5",
                    advice = "Combo Double chance : draw or SC Braga and -3.5 goals",
                ),
                homeTeamId = 10,
                homeTeamName = "Maritimo",
                awayTeamId = 20,
                awayTeamName = "SC Braga",
            )
        )

        // Pure Over goals when no winner
        assertEquals(
            "O1.5",
            DailyGamesMapper.buildSymbolicPick(
                pred = DailyPredictionDto(
                    winner = null,
                    winOrDraw = null,
                    underOver = "+1.5",
                    advice = "No predictions available",
                )
            )
        )
    }

    @Test
    fun `classifyMarkets identifies winner, double chance, over_under, and combo accurately`() {
        val pureWinner = DailyPredictionDto(
            winner = DailyWinnerDto(id = 1, name = "Real Madrid"),
            winOrDraw = false,
            underOver = null,
            advice = "Winner : Real Madrid",
        )
        assertEquals(setOf(PredictionMarket.WINNER), DailyGamesMapper.classifyMarkets(pureWinner))

        val doubleChanceUnder = DailyPredictionDto(
            winner = DailyWinnerDto(id = 2, name = "SC Braga"),
            winOrDraw = true,
            underOver = "-3.5",
            advice = "Double chance : draw or SC Braga",
        )
        assertEquals(
            setOf(PredictionMarket.DOUBLE_CHANCE, PredictionMarket.OVER_UNDER),
            DailyGamesMapper.classifyMarkets(doubleChanceUnder)
        )

        val comboWinnerUnder = DailyPredictionDto(
            winner = DailyWinnerDto(id = 3, name = "Bayern"),
            winOrDraw = false,
            underOver = "-4.5",
            advice = "Combo Winner : Bayern and -4.5 goals",
        )
        assertEquals(
            setOf(PredictionMarket.COMBO, PredictionMarket.WINNER, PredictionMarket.OVER_UNDER),
            DailyGamesMapper.classifyMarkets(comboWinnerUnder)
        )
    }

    @Test
    fun `extractPredictionSummary falls back to symbolic winner when advice unavailable`() {
        val response = DailyPredictionResponse(
            response = listOf(
                DailyPredictionEnvelopeDto(
                    predictions = DailyPredictionDto(
                        winner = DailyWinnerDto(id = 50, name = "Liverpool", comment = null),
                        winOrDraw = true,
                        underOver = null,
                        advice = "No predictions available",
                        percent = DailyPercentDto(home = null, draw = "bad", away = "15%"),
                    ),
                    teams = DailyTeamsDto(
                        home = DailyTeamDto(id = 50, name = "Liverpool"),
                        away = DailyTeamDto(id = 60, name = "Everton"),
                    ),
                )
            )
        )

        val summary = DailyGamesMapper.extractPredictionSummary(response)
        assertNotNull(summary)
        assertEquals("1X", summary!!.pickText)
        assertEquals(0, summary.homePercent)
        assertEquals(0, summary.drawPercent)
        assertEquals(15, summary.awayPercent)
    }

    @Test
    fun `extractPredictionSummary returns null for empty response`() {
        assertNull(DailyGamesMapper.extractPredictionSummary(DailyPredictionResponse(response = emptyList())))
        assertNull(DailyGamesMapper.extractPredictionSummary(null))
    }

    @Test
    fun `api error and rate limit helpers handle list and map error payloads`() {
        assertFalse(DailyGamesMapper.hasApiErrors(emptyList<Any>()))
        assertFalse(DailyGamesMapper.hasApiErrors(null))
        assertTrue(DailyGamesMapper.hasApiErrors(mapOf("requests" to "You have reached the request limit for the day")))
        assertTrue(DailyGamesMapper.isRateLimitError(mapOf("requests" to "You have reached the request limit for the day")))
        assertFalse(DailyGamesMapper.isRateLimitError(emptyList<Any>()))
    }

    @Test
    fun `mapCachedGames parses server payload into sorted fixtures and preloaded symbolic predictions`() {
        val response = CachedAllGamesResponse(
            date = "2026-12-28",
            count = 3,
            games = listOf(
                CachedAllGameDto(
                    fixtureId = 101,
                    matchDate = "2026-12-28",
                    timestamp = 1_798_480_800L,
                    statusShort = "NS",
                    leagueId = 39,
                    leagueName = "Premier League",
                    leagueCountry = "England",
                    homeTeamId = 42,
                    homeTeam = "Arsenal",
                    awayTeamId = 49,
                    awayTeam = "Chelsea",
                    predictionFetched = true,
                    winnerId = 42,
                    winnerName = "Arsenal",
                    winOrDraw = true,
                    underOver = "+1.5",
                    advice = "Combo Double chance : Arsenal or draw and +1.5 goals",
                    percentHome = 45,
                    percentDraw = 35,
                    percentAway = 20,
                ),
                CachedAllGameDto(
                    fixtureId = 102,
                    matchDate = "2026-12-28",
                    timestamp = 1_798_470_000L,
                    statusShort = "1H",
                    elapsed = 24,
                    homeGoals = 1,
                    awayGoals = 0,
                    leagueId = 9999,
                    leagueName = "Friendly Cup",
                    leagueCountry = "World",
                    homeTeamId = 1,
                    homeTeam = "Home FC",
                    awayTeamId = 2,
                    awayTeam = "Away FC",
                    predictionFetched = true,
                    advice = null,
                ),
            )
        )

        val (items, predictions) = DailyGamesMapper.mapCachedGames(response, ZoneId.of("UTC"))

        assertEquals(listOf(102, 101), items.map { it.fixtureId })
        assertTrue(items[0].isLive)
        assertEquals("1 : 0", items[0].formattedScore)
        assertEquals(GamePredictionState.Unavailable, predictions[102])

        val loaded = predictions[101] as? GamePredictionState.Loaded
        assertNotNull(loaded)
        assertEquals("1X + O1.5", loaded!!.summary.pickText)
        assertEquals("O1.5", loaded.summary.underOver)
        assertEquals(45, loaded.summary.homePercent)
        assertEquals(
            setOf(PredictionMarket.COMBO, PredictionMarket.DOUBLE_CHANCE, PredictionMarket.OVER_UNDER),
            loaded.summary.markets
        )
    }

    @Test
    fun `evaluatePickOutcome grades single, double chance, over_under, and combo picks accurately`() {
        val finishedHomeWin = DailyGameItem(
            fixtureId = 1,
            leagueId = 39,
            leagueName = "Premier League",
            leagueCountry = "England",
            leagueLogo = null,
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            homeLogo = null,
            awayLogo = null,
            kickoffDate = "2026-12-27",
            kickoffTime = "15:00",
            timestamp = 1_798_383_600L,
            statusShort = "FT",
            elapsed = 90,
            homeGoals = 2,
            awayGoals = 1,
            isTopLeague = true,
        )
        assertEquals(PickOutcome.WON, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "1"))
        assertEquals(PickOutcome.WON, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "1X"))
        assertEquals(PickOutcome.WON, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "1X + O1.5"))
        assertEquals(PickOutcome.WON, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "U3.5"))
        assertEquals(PickOutcome.LOST, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "2"))
        assertEquals(PickOutcome.LOST, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "X2"))
        assertEquals(PickOutcome.LOST, DailyGamesMapper.evaluatePickOutcome(finishedHomeWin, "1X + U2.5"))

        val upcoming = finishedHomeWin.copy(statusShort = "NS", homeGoals = null, awayGoals = null)
        assertEquals(PickOutcome.PENDING, DailyGamesMapper.evaluatePickOutcome(upcoming, "1"))
    }

    @Test
    fun `selectLockedPreviewItems prioritizes finished wins then falls back to upcoming fixtures`() {
        fun sampleGame(id: Int, status: String, hg: Int?, ag: Int?) = DailyGameItem(
            fixtureId = id,
            leagueId = 39,
            leagueName = "Premier League",
            leagueCountry = "England",
            leagueLogo = null,
            homeTeam = "Home $id",
            awayTeam = "Away $id",
            homeLogo = null,
            awayLogo = null,
            kickoffDate = "2026-12-27",
            kickoffTime = "15:00",
            timestamp = 1_798_383_600L + id,
            statusShort = status,
            elapsed = if (status == "FT") 90 else null,
            homeGoals = hg,
            awayGoals = ag,
            isTopLeague = true,
        )

        val lostGame = sampleGame(1, "FT", 0, 2)
        val wonGame1 = sampleGame(2, "FT", 2, 0)
        val wonGame2 = sampleGame(3, "FT", 1, 1)
        val upcoming1 = sampleGame(4, "NS", null, null)
        val upcoming2 = sampleGame(5, "NS", null, null)

        val predictions = mapOf(
            1 to GamePredictionState.Loaded(GamePredictionSummary("1", 50, 30, 20, null)),
            2 to GamePredictionState.Loaded(GamePredictionSummary("1", 60, 25, 15, null)),
            3 to GamePredictionState.Loaded(GamePredictionSummary("1X", 45, 40, 15, null)),
            4 to GamePredictionState.Loaded(GamePredictionSummary("1", 50, 30, 20, null)),
            5 to GamePredictionState.Loaded(GamePredictionSummary("X2", 20, 35, 45, null)),
        )

        // When 2 winning finished matches exist, both are selected ahead of lost or upcoming matches
        val winsPreview = DailyGamesMapper.selectLockedPreviewItems(
            items = listOf(lostGame, upcoming1, wonGame1, wonGame2),
            predictions = predictions,
            maxCount = 2,
        )
        assertEquals(listOf(2, 3), winsPreview.map { it.fixtureId })

        // When no winning finished matches exist (e.g. Tomorrow), selects 2 upcoming fixtures
        val upcomingPreview = DailyGamesMapper.selectLockedPreviewItems(
            items = listOf(upcoming1, upcoming2),
            predictions = predictions,
            maxCount = 2,
        )
        assertEquals(listOf(4, 5), upcomingPreview.map { it.fixtureId })

        // When only 1 winning finished match exists, fills the 2nd slot with an upcoming match
        val mixedPreview = DailyGamesMapper.selectLockedPreviewItems(
            items = listOf(lostGame, wonGame1, upcoming1, upcoming2),
            predictions = predictions,
            maxCount = 2,
        )
        assertEquals(listOf(2, 4), mixedPreview.map { it.fixtureId })
    }
}
