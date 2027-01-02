package com.example.data.model

enum class SportKind(val label: String) {
    CRICKET("Cricket"),
    FOOTBALL("Football"),
    BASKETBALL("Basketball"),
    AMERICAN_FOOTBALL("NFL"),
    HOCKEY("NHL"),
    BASEBALL("MLB"),
    MOTORSPORT("F1"),
    TENNIS("Tennis")
}

enum class MatchStatusState(val label: String) {
    LIVE("LIVE"),
    UPCOMING("UPCOMING"),
    FINAL("FINAL")
}

enum class NewsRegionPillar(val label: String, val countryCode: String) {
    NEPAL("Nepal", "np"),
    INDIA("India", "in"),
    WEST("West", "us"),
    GLOBAL("Global", "un")
}

data class LiveMatchEvent(
    val id: String,
    val sport: SportKind,
    val league: String,
    val title: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String,
    val awayScore: String,
    val homeAbbr: String,
    val awayAbbr: String,
    val statusState: MatchStatusState,
    val statusDetail: String,
    val startTimeIso: String,
    val regionPillar: NewsRegionPillar,
    val venue: String? = null,
    val sourceName: String,
    val recommendedChannelQuery: String
)

data class BreakingHeadlineItem(
    val id: String,
    val title: String,
    val summary: String,
    val sourceName: String,
    val url: String,
    val publishedAtIso: String,
    val regionPillar: NewsRegionPillar,
    val categoryTag: String,
    val imageUrl: String? = null,
    val recommendedChannelQuery: String
)

sealed interface SportsNewsUiState {
    data object Idle : SportsNewsUiState
    data object Loading : SportsNewsUiState
    data class Ready(
        val matches: List<LiveMatchEvent>,
        val headlines: List<BreakingHeadlineItem>,
        val updatedAtLabel: String
    ) : SportsNewsUiState
    data class Error(val message: String) : SportsNewsUiState
}

data class MoodPlaylistPick(
    val channel: ChannelWithPrograms,
    val whyItFits: String
)

sealed interface AiMoodUiState {
    data object Idle : AiMoodUiState
    data object Loading : AiMoodUiState
    data class Success(
        val moodPrompt: String,
        val rationale: String,
        val picks: List<MoodPlaylistPick>
    ) : AiMoodUiState
    data class Error(val message: String) : AiMoodUiState
}

data class EpisodeRecapData(
    val itemId: String,
    val title: String,
    val spoilerSafeSummary: String,
    val keyHighlights: List<String>,
    val resumeContextNote: String
)

sealed interface EpisodeRecapUiState {
    data object Idle : EpisodeRecapUiState
    data object Loading : EpisodeRecapUiState
    data class Ready(val recap: EpisodeRecapData) : EpisodeRecapUiState
    data class Error(val message: String) : EpisodeRecapUiState
}

data class BreakingDigestData(
    val summary: String,
    val bullets: List<String>
)

sealed interface NewsDigestUiState {
    data object Idle : NewsDigestUiState
    data object Loading : NewsDigestUiState
    data class Ready(val digest: BreakingDigestData) : NewsDigestUiState
    data class Error(val message: String) : NewsDigestUiState
}
