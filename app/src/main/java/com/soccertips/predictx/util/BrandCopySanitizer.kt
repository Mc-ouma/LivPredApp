package com.soccertips.predictx.util

/**
 * Formats category names, subtitle tags, and prediction labels for display while
 * preserving the original remote category names familiar to core users.
 *
 * Underlying category URLs and API keys are never modified.
 */
object BrandCopySanitizer {

    fun sanitizeCategoryName(rawName: String): String {
        val trimmed = rawName.trim()
        return if (trimmed.isEmpty()) "Matches" else trimmed
    }

    fun categorySubtitleTag(rawName: String, url: String): String {
        val nameLower = rawName.lowercase()
        val pathLower = url.substringAfterLast('/').lowercase()
        val combined = "$nameLower $pathLower"
        return when {
            combined.contains("over") || combined.contains("under") || combined.contains("ov_un") -> "GOALS"
            combined.contains("btts") || combined.contains("gg") -> "BOTH TO SCORE"
            combined.contains("ht/ft") || combined.contains("ht / ft") || combined.contains("htft") || combined.contains("half") -> "HALF / FULL TIME"
            combined.contains("home") || combined.contains("away") -> "HOME / AWAY"
            combined.contains("bonus") || combined.contains("extra") -> "FEATURED"
            combined.contains("combo") -> "MULTI-MATCH"
            combined.contains("2") || combined.contains("sure") || combined.contains("betofday") -> "TOP PICKS"
            combined.contains("today") -> "TODAY"
            else -> "MATCHES"
        }
    }

    fun sanitizeOutlookValue(rawPick: String?): String {
        if (rawPick.isNullOrBlank()) return "—"
        return rawPick.trim()
    }
}
