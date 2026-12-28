package com.soccertips.predictx.data.model.standings

data class StandingsResponse(
    val get: String? = null,
    val parameters: Any? = null,
    val errors: Any? = null,
    val results: Int? = null,
    val paging: Paging? = null,
    val response: List<LeagueWrapper> = emptyList(),
)

data class Paging(
    val current: Int,
    val total: Int,
)

data class LeagueWrapper(
    val league: LeagueDetails,
)

data class LeagueDetails(
    val id: Int = 0,
    val name: String? = null,
    val country: String? = null,
    val logo: String? = null,
    val flag: String? = null,
    val season: Int = 0,
    val standings: List<List<TeamStanding>> = emptyList(),
)

data class TeamStanding(
    val rank: Int = 0,
    val team: TeamInfo? = null,
    val points: Int = 0,
    val goalsDiff: Int = 0,
    val group: String? = null,
    val form: String? = null,
    val status: String? = null,
    val description: String? = null,
    val all: OverallRecord? = null,
    val home: HomeAwayRecord? = null,
    val away: HomeAwayRecord? = null,
    val update: String? = null,
)

data class TeamInfo(
    val id: Int = 0,
    val name: String? = null,
    val logo: String? = null,
)

data class OverallRecord(
    val played: Int = 0,
    val win: Int = 0,
    val draw: Int = 0,
    val lose: Int = 0,
    val goals: Goals? = null,
)

data class HomeAwayRecord(
    val played: Int = 0,
    val win: Int = 0,
    val draw: Int = 0,
    val lose: Int = 0,
    val goals: Goals? = null,
)

data class Goals(
    val `for`: Int = 0,
    val against: Int = 0,
)
