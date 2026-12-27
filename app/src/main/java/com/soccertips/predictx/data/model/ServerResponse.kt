package com.soccertips.predictx.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.google.gson.annotations.SerializedName

@Immutable
data class ServerResponse(
    @SerializedName("m_time") val mTime: String? = null,
    @SerializedName("pick") val pick: String? = null,
    @SerializedName("country") val country: String? = null,
    @SerializedName("league") val league: String? = null,
    @SerializedName("m_date") val mDate: String? = null,
    @SerializedName("home_team") val homeTeam: String? = null,
    @SerializedName("away_team") val awayTeam: String? = null,
    @SerializedName("bet_odds") val betOdds: String? = null,
    @SerializedName("outcome") val outcome: String? = null,
    @SerializedName("ht_score") val htScore: String? = null,
    @SerializedName("result") val result: String? = null,
    @SerializedName("h_logo_path") val hLogoPath: String? = null,
    @SerializedName("a_logo_path") val aLogoPath: String? = null,
    @SerializedName("league_logo") val leagueLogo: String? = null,
    @SerializedName("fixture_id") val fixtureId: String? = null,
    @SerializedName("m_status") val mStatus: String? = null,
    val color: Color = Color.Unspecified,
    val completedTimestamp: Long = 0L,
)
