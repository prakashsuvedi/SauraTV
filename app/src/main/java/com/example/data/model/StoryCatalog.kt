package com.example.data.model

import java.util.Calendar

enum class StoryLanguage(
    val label: String,
    val shortLabel: String,
    val flagEmoji: String,
    val ttsLanguageTag: String
) {
    ALL("All Languages", "All", "🌐", "en-US"),
    HINDI("हिन्दी (Hindi)", "Hindi", "🇮🇳", "hi-IN"),
    ENGLISH("English", "English", "🇬🇧", "en-US"),
    NEPALI("नेपाली (Nepali)", "Nepali", "🇳🇵", "ne-NP")
}

enum class StoryAudience(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    ALL(
        label = "All Stories",
        shortLabel = "All",
        description = "Every Hindi, English & Nepali story across kids, family & night reading."
    ),
    KIDS(
        label = "Kids & Children",
        shortLabel = "Kids & Children",
        description = "Imaginative, gentle moral tales crafted for children & joyful family bedtime."
    ),
    GENERAL(
        label = "Normal & Everyday",
        shortLabel = "Everyone",
        description = "Heartwarming life stories, cultural wisdom & inspiring everyday human moments."
    ),
    DAILY_NIGHT(
        label = "Daily Night Stories",
        shortLabel = "Night Stories",
        description = "High-end atmospheric nocturnal prose designed for calm reflection and peaceful sleep."
    )
}

data class StoryEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val language: StoryLanguage,
    val audience: StoryAudience,
    val readMinutes: Int,
    val moodTag: String,
    val moral: String,
    val authorNote: String,
    val paragraphs: List<String>,
    val isFeaturedNight: Boolean = false
)

object StoryCatalog {
    val allStories: List<StoryEntry> by lazy {
        HindiStoriesData.stories +
            EnglishStoriesData.stories +
            NepaliStoriesData.stories
    }

    fun filterStories(
        language: StoryLanguage,
        audience: StoryAudience,
        query: String = "",
        favoriteOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet()
    ): List<StoryEntry> {
        val cleanQuery = query.trim()
        return allStories.filter { story ->
            val langOk = language == StoryLanguage.ALL || story.language == language
            val audienceOk = audience == StoryAudience.ALL || story.audience == audience
            val favOk = !favoriteOnly || story.id in favoriteIds
            val queryOk = cleanQuery.isEmpty() ||
                story.title.contains(cleanQuery, ignoreCase = true) ||
                story.subtitle.contains(cleanQuery, ignoreCase = true) ||
                story.moodTag.contains(cleanQuery, ignoreCase = true) ||
                story.moral.contains(cleanQuery, ignoreCase = true) ||
                story.paragraphs.any { it.contains(cleanQuery, ignoreCase = true) }
            langOk && audienceOk && favOk && queryOk
        }
    }

    fun selectDailyNightStory(
        language: StoryLanguage = StoryLanguage.ALL,
        dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    ): StoryEntry {
        val scopedNight = allStories.filter {
            it.audience == StoryAudience.DAILY_NIGHT &&
                (language == StoryLanguage.ALL || it.language == language)
        }.ifEmpty {
            allStories.filter {
                language == StoryLanguage.ALL || it.language == language
            }
        }.ifEmpty { allStories }

        val idx = ((dayOfYear - 1).coerceAtLeast(0)) % scopedNight.size
        return scopedNight[idx]
    }

    fun countByLanguage(stories: List<StoryEntry> = allStories): Map<StoryLanguage, Int> {
        val map = LinkedHashMap<StoryLanguage, Int>()
        map[StoryLanguage.ALL] = stories.size
        StoryLanguage.entries.filter { it != StoryLanguage.ALL }.forEach { lang ->
            map[lang] = stories.count { it.language == lang }
        }
        return map
    }

    fun countByAudience(
        stories: List<StoryEntry> = allStories,
        language: StoryLanguage = StoryLanguage.ALL
    ): Map<StoryAudience, Int> {
        val scoped = if (language == StoryLanguage.ALL) stories else stories.filter { it.language == language }
        val map = LinkedHashMap<StoryAudience, Int>()
        map[StoryAudience.ALL] = scoped.size
        StoryAudience.entries.filter { it != StoryAudience.ALL }.forEach { aud ->
            map[aud] = scoped.count { it.audience == aud }
        }
        return map
    }
}
