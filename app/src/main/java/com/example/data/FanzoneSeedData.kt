package com.example.data

/**
 * Single source of truth for demo teams and fixtures.
 * All `crestUrl` values stay empty by default so `TeamCrest` displays crisp circular
 * monogram badges in each club's primary colour until a storage bucket or licensed
 * sports data API is connected in [FanzoneMediaConfig].
 */
fun defaultFanzoneTeams(): List<Team> = listOf(
  Team(id = "arsenal", name = "Arsenal", shortName = "ARS", primaryColorHex = "#EF0107", crestUrl = ""),
  Team(id = "spurs", name = "Tottenham Hotspur", shortName = "TOT", primaryColorHex = "#132257", crestUrl = ""),
  Team(id = "bayern", name = "Bayern Munich", shortName = "FCB", primaryColorHex = "#DC052D", crestUrl = ""),
  Team(id = "liverpool", name = "Liverpool", shortName = "LIV", primaryColorHex = "#C8102E", crestUrl = ""),
  Team(id = "mancity", name = "Manchester City", shortName = "MCI", primaryColorHex = "#6CABDD", crestUrl = ""),
  Team(id = "chelsea", name = "Chelsea", shortName = "CHE", primaryColorHex = "#034694", crestUrl = ""),
  Team(id = "barcelona", name = "FC Barcelona", shortName = "BAR", primaryColorHex = "#A50044", crestUrl = ""),
  Team(id = "realmadrid", name = "Real Madrid", shortName = "RMA", primaryColorHex = "#1F2A56", crestUrl = ""),
  Team(id = "manutd", name = "Manchester United", shortName = "MUN", primaryColorHex = "#DA291C", crestUrl = ""),
  Team(id = "inter", name = "Inter Milan", shortName = "INT", primaryColorHex = "#0068A8", crestUrl = ""),
)

fun defaultFanzoneFixtures(): List<Fixture> = listOf(
  Fixture(
    id = "fix_derby",
    homeTeamId = "arsenal",
    awayTeamId = "spurs",
    competition = "Premier League",
    dateGroup = "Sun, 27 Dec",
    kickoffLabel = "19:30 IST",
    venueHint = "Pitchside Taproom · Bandra",
    linkedEventId = "ev_derby",
    homeScore = 2,
    awayScore = 1,
    isFinished = false,
  ),
  Fixture(
    id = "fix_chelsea_mun",
    homeTeamId = "chelsea",
    awayTeamId = "manutd",
    competition = "Premier League",
    dateGroup = "Sun, 27 Dec",
    kickoffLabel = "22:00 IST",
    venueHint = "Screening slots open",
    linkedEventId = "ev_derby",
    isFinished = false,
  ),
  Fixture(
    id = "fix_ucl_bayern",
    homeTeamId = "arsenal",
    awayTeamId = "bayern",
    competition = "Champions League",
    dateGroup = "Wed, 30 Dec",
    kickoffLabel = "01:30 IST",
    venueHint = "Pitchside Taproom · Bandra",
    linkedEventId = "ev_ucl",
    isFinished = false,
  ),
  Fixture(
    id = "fix_inter_barca",
    homeTeamId = "inter",
    awayTeamId = "barcelona",
    competition = "Champions League",
    dateGroup = "Wed, 30 Dec",
    kickoffLabel = "01:30 IST",
    venueHint = "Extra Time Courtyard · Pune",
    linkedEventId = "ev_ucl",
    isFinished = false,
  ),
  Fixture(
    id = "fix_clasico",
    homeTeamId = "realmadrid",
    awayTeamId = "barcelona",
    competition = "La Liga",
    dateGroup = "Sat, 2 Jan",
    kickoffLabel = "23:30 IST",
    venueHint = "Dribble Lounge · Bengaluru",
    linkedEventId = "ev_ucl",
    isFinished = false,
  ),
  Fixture(
    id = "fix_liv_mci",
    homeTeamId = "liverpool",
    awayTeamId = "mancity",
    competition = "Premier League",
    dateGroup = "Sat, 19 Dec",
    kickoffLabel = "22:30 IST",
    venueHint = "Dribble Lounge · Indiranagar",
    linkedEventId = "ev_elclasico",
    homeScore = 3,
    awayScore = 2,
    isFinished = true,
  ),
)
