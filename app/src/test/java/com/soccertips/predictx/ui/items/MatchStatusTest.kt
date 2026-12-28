package com.soccertips.predictx.ui.items

import com.soccertips.predictx.R
import org.junit.Assert.assertEquals
import org.junit.Test

class MatchStatusTest {
    @Test fun liveScoresAreNotMarkedAsFinished() {
        listOf("1H", "2H", "ET", "LIVE").forEach {
            assertEquals(R.string.match_status_live, matchStatusLabel(it))
        }
    }

    @Test fun halfTimeIsDistinctFromFullTime() {
        assertEquals(R.string.match_status_half_time, matchStatusLabel("HT"))
        assertEquals(R.string.match_status_finished, matchStatusLabel("FT"))
    }

    @Test fun finishedAliasesAreNormalized() {
        listOf("FT", "finished", "Match Finished", " complete ").forEach {
            assertEquals(R.string.match_status_finished, matchStatusLabel(it))
        }
    }

    @Test fun unknownStatusNeverImpliesFullTime() {
        listOf(null, "", "Unknown", "unrecognized").forEach {
            assertEquals(R.string.unknown, matchStatusLabel(it))
        }
    }

    @Test fun postponementsAndCancellationsAreDistinct() {
        assertEquals(R.string.match_status_postponed, matchStatusLabel("PST"))
        assertEquals(R.string.match_status_cancelled, matchStatusLabel("CANC"))
        assertEquals(R.string.match_status_upcoming, matchStatusLabel("NS"))
    }

    @Test fun extraTimeAndPenaltiesRetainTheirMeaning() {
        assertEquals(R.string.match_status_after_extra_time, matchStatusLabel("AET"))
        assertEquals(R.string.match_status_penalties, matchStatusLabel("PEN"))
    }
}
