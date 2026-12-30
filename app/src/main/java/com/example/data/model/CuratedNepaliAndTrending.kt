package com.example.data.model

/**
 * Curated top-rated recent Nepali cinema entries and balanced trending selector
 * uniting Nepali, Hindi, and English critically acclaimed recent releases so the
 * Home screen immediately surfaces high-demand content even before live RSS crawls finish.
 * Uses official YouTube trailer searches & OTT discovery links (zero fabricated stream URLs).
 */
object CuratedNepaliAndTrending {

    val recentTopNepaliMovies: List<CuratedMovieEntry> = listOf(
        CuratedMovieEntry(
            id = "curated_np_purna_bahadur_2024",
            title = "Purna Bahadur Ko Sarangi",
            year = 2024,
            genres = listOf("Drama", "Family", "Nepali"),
            primaryGenre = "Drama",
            languageBucket = "Nepali",
            bestRank = 1,
            genreRanks = mapOf("Drama" to 1, "Nepali" to 1),
            imdbRating = 8.9f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Record-breaking Nepali emotional drama celebrating a Gandharva father's sacrifice and music.",
            similarTitles = listOf("Jaari", "Mahapurush", "Prakash")
        ),
        CuratedMovieEntry(
            id = "curated_np_12_gaun_2024",
            title = "12 Gaun",
            year = 2024,
            genres = listOf("Action", "Thriller", "Nepali"),
            primaryGenre = "Action",
            languageBucket = "Nepali",
            bestRank = 2,
            genreRanks = mapOf("Action" to 1, "Thriller" to 1, "Nepali" to 2),
            imdbRating = 8.1f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "High-voltage Nepali action thriller starring Biraj Bhatta and Samir Bhatta.",
            similarTitles = listOf("Dimag Kharab", "Kabaddi 4")
        ),
        CuratedMovieEntry(
            id = "curated_np_shambhala_2024",
            title = "Shambhala",
            year = 2024,
            genres = listOf("Drama", "Mystery", "Nepali"),
            primaryGenre = "Mystery",
            languageBucket = "Nepali",
            bestRank = 3,
            genreRanks = mapOf("Mystery" to 1, "Drama" to 2, "Nepali" to 3),
            imdbRating = 7.9f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Berlinale Selection", "Official Guide"),
            synopsis = "Critically acclaimed Himalayan mystery drama following a pregnant woman searching for her missing husband.",
            similarTitles = listOf("Purna Bahadur Ko Sarangi", "Jaari")
        ),
        CuratedMovieEntry(
            id = "curated_np_chhakka_panja_5_2024",
            title = "Chhakka Panja 5",
            year = 2024,
            genres = listOf("Comedy", "Drama", "Nepali"),
            primaryGenre = "Comedy",
            languageBucket = "Nepali",
            bestRank = 4,
            genreRanks = mapOf("Comedy" to 1, "Nepali" to 4),
            imdbRating = 7.6f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Fifth installment of Nepal's blockbuster social satire and comedy franchise.",
            similarTitles = listOf("Mahapurush", "Kabaddi 4")
        ),
        CuratedMovieEntry(
            id = "curated_np_dimag_kharab_2023",
            title = "Dimag Kharab",
            year = 2023,
            genres = listOf("Thriller", "Drama", "Comedy", "Nepali"),
            primaryGenre = "Thriller",
            languageBucket = "Nepali",
            bestRank = 5,
            genreRanks = mapOf("Thriller" to 2, "Nepali" to 5),
            imdbRating = 8.0f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Sharp political-thriller drama starring Dayahang Rai and Khagendra Lamichhane.",
            similarTitles = listOf("Jaari", "12 Gaun")
        ),
        CuratedMovieEntry(
            id = "curated_np_jaari_2023",
            title = "Jaari",
            year = 2023,
            genres = listOf("Drama", "Romance", "Nepali"),
            primaryGenre = "Drama",
            languageBucket = "Nepali",
            bestRank = 6,
            genreRanks = mapOf("Romance" to 1, "Drama" to 3, "Nepali" to 6),
            imdbRating = 8.1f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Celebrated Limbu-culture romantic drama rooted in love, pride, and reconciliation.",
            similarTitles = listOf("Purna Bahadur Ko Sarangi", "Prakash")
        ),
        CuratedMovieEntry(
            id = "curated_np_mahapurush_2022",
            title = "Mahapurush",
            year = 2022,
            genres = listOf("Comedy", "Drama", "Family", "Nepali"),
            primaryGenre = "Comedy",
            languageBucket = "Nepali",
            bestRank = 7,
            genreRanks = mapOf("Comedy" to 2, "Nepali" to 7),
            imdbRating = 8.2f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Heartwarming Nepali comedy-drama about late-life companionship and family bonds.",
            similarTitles = listOf("Chhakka Panja 5", "Purna Bahadur Ko Sarangi")
        ),
        CuratedMovieEntry(
            id = "curated_np_prakash_2022",
            title = "Prakash",
            year = 2022,
            genres = listOf("Drama", "Nepali"),
            primaryGenre = "Drama",
            languageBucket = "Nepali",
            bestRank = 8,
            genreRanks = mapOf("Drama" to 4, "Nepali" to 8),
            imdbRating = 8.3f,
            hindiDubAvailable = false,
            ottPlatforms = listOf("Official Release Guide", "YouTube Trailer"),
            synopsis = "Powerful social drama following a young man from Jumla striving to become a teacher.",
            similarTitles = listOf("Purna Bahadur Ko Sarangi", "Jaari")
        )
    )

    /**
     * Produces a recency- and IMDb-ranked, language-balanced curated showcase across
     * Nepali, Hindi (Bollywood / Hindi Dub), and English (Hollywood).
     */
    fun buildBalancedTrendingCurated(
        catalog: CuratedCatalogData,
        maxItems: Int = 24
    ): List<CuratedMovieEntry> {
        fun score(entry: CuratedMovieEntry): Double {
            val yearBonus = when {
                entry.year >= 2024 -> 50.0
                entry.year >= 2021 -> 38.0
                entry.year >= 2016 -> 26.0
                entry.year >= 2010 -> 14.0
                else -> 0.0
            }
            val genreBonus = if (entry.genres.any {
                    it.equals("Thriller", true) || it.equals("Mystery", true) || it.equals("Crime", true)
                }
            ) 8.0 else 0.0
            val rankBonus = if (entry.bestRank in 1..20) (21 - entry.bestRank) * 1.2 else 0.0
            return entry.imdbRating * 12.0 + yearBonus + genreBonus + rankBonus
        }

        val nepali = recentTopNepaliMovies.sortedByDescending(::score)
        val hindi = catalog.allMovies
            .filter {
                it.languageBucket.contains("Hindi", true) ||
                    it.languageBucket.contains("Malayalam", true) ||
                    (it.hindiDubAvailable && !it.languageBucket.contains("English", true))
            }
            .sortedByDescending(::score)
        val english = catalog.allMovies
            .filter { it.languageBucket.contains("English", true) }
            .sortedByDescending(::score)

        return buildList {
            val seen = HashSet<String>()
            val limit = maxOf(nepali.size, hindi.size, english.size)
            for (i in 0 until limit) {
                if (size >= maxItems) break
                nepali.getOrNull(i)?.let { if (seen.add(it.id)) add(it) }
                if (size >= maxItems) break
                hindi.getOrNull(i)?.let { if (seen.add(it.id)) add(it) }
                if (size >= maxItems) break
                english.getOrNull(i)?.let { if (seen.add(it.id)) add(it) }
            }
        }
    }
}
