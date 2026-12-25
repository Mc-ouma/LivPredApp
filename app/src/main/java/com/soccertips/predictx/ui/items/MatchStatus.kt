package com.soccertips.predictx.ui.items

import com.soccertips.predictx.R
import java.util.Locale

internal fun matchStatusLabel(status: String?): Int = when (status?.trim()?.uppercase(Locale.ROOT)) {
    "FT", "FINISHED", "COMPLETE", "MATCH FINISHED" -> R.string.match_status_finished
    "AET" -> R.string.match_status_after_extra_time
    "PEN" -> R.string.match_status_penalties
    "HT", "HALFTIME", "HALF TIME" -> R.string.match_status_half_time
    "1H", "2H", "ET", "BT", "P", "LIVE", "IN PLAY" -> R.string.match_status_live
    "PST", "POSTPONED", "MATCH POSTPONED" -> R.string.match_status_postponed
    "CANC", "CANCELLED", "CANCELED", "ABD", "ABANDONED" -> R.string.match_status_cancelled
    "NS", "NOT STARTED", "TBD" -> R.string.match_status_upcoming
    else -> R.string.unknown
}
