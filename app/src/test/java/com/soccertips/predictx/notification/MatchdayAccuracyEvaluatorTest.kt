package com.soccertips.predictx.notification

import com.soccertips.predictx.data.model.ServerResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchdayAccuracyEvaluatorTest {

    private fun match(
        id: String,
        home: String,
        away: String,
        result: String?,
        outcome: String?,
        pick: String = "Home Win"
    ) = ServerResponse(
        fixtureId = id,
        homeTeam = home,
        awayTeam = away,
        result = result,
        outcome = outcome,
        pick = pick
    )

    @Test
    fun `does not trigger prematurely when 4 of 5 matches are won and 1 is still unplayed`() {
        val matches = listOf(
            match("1", "Arsenal", "Chelsea", "2-1", "win"),
            match("2", "Inter", "Milan", "1-0", "win"),
            match("3", "Porto", "Benfica", "2-0", "win"),
            match("4", "Ajax", "PSV", "3-1", "win"),
            match("5", "Real Madrid", "Sevilla", "-", "Unknown")
        )

        val analysis = BettingSuccessChecker.evaluateMatchResults(matches)

        assertFalse(analysis.shouldSendCongratulations)
        assertEquals(5, analysis.totalMatches)
        assertEquals(4, analysis.matchesWithResults)
        assertEquals(4, analysis.winningMatches)
    }

    @Test
    fun `triggers when 100 percent of matches in category finish confirmed and formats clean lines`() {
        val matches = listOf(
            match("1", "Arsenal", "Chelsea", "2-1", "win", "1X"),
            match("2", "Inter", "Milan", "1-0", "win", "Over 0.5"),
            match("3", "Porto", "Benfica", "2-0", "win", "Home Win")
        )

        val analysis = BettingSuccessChecker.evaluateMatchResults(matches)

        assertTrue(analysis.shouldSendCongratulations)
        assertEquals(100, analysis.successRate)
        assertEquals(3, analysis.matchDetails.size)
        assertTrue(analysis.matchDetails[0].contains("[1X]"))
        assertFalse(analysis.matchDetails[0].contains("- win"))
        assertTrue(analysis.matchDetails[2].contains("Porto vs Benfica"))
        assertTrue(analysis.matchDetails[2].contains("2-0"))
        assertTrue(analysis.matchDetails[2].contains("[Home Win]"))
    }

    @Test
    fun `does not trigger when any match in category misses or fewer than 3 matches exist`() {
        val withLoss = listOf(
            match("1", "A", "B", "2-1", "win"),
            match("2", "C", "D", "1-0", "win"),
            match("3", "E", "F", "0-2", "lose")
        )
        assertFalse(BettingSuccessChecker.evaluateMatchResults(withLoss).shouldSendCongratulations)

        val tooFew = listOf(
            match("1", "A", "B", "2-1", "win"),
            match("2", "C", "D", "1-0", "win")
        )
        assertFalse(BettingSuccessChecker.evaluateMatchResults(tooFew).shouldSendCongratulations)
    }
}
