package com.example.data.model

import android.content.Context
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale

data class CuratedRankedRow(
    val genre: String,
    val languageBucket: String,
    val rank: Int,
    val title: String,
    val year: Int,
    val imdbRating: Float,
    val hindiDubAvailable: Boolean,
    val ottPlatforms: List<String>,
    val movieId: String
)

data class CuratedMovieEntry(
    val id: String,
    val title: String,
    val year: Int,
    val genres: List<String>,
    val primaryGenre: String,
    val languageBucket: String,
    val bestRank: Int,
    val genreRanks: Map<String, Int>,
    val imdbRating: Float,
    val hindiDubAvailable: Boolean,
    val ottPlatforms: List<String>,
    val synopsis: String,
    val similarTitles: List<String>,
    val playableChannelId: String? = null,
    val isAdditionalRecommendation: Boolean = false
) {
    val shortLanguageLabel: String
        get() = when {
            languageBucket.contains("Nepali", ignoreCase = true) -> "Nepali"
            languageBucket.contains("Malayalam", ignoreCase = true) -> "Malayalam (Hindi Dub)"
            languageBucket.contains("Hindi", ignoreCase = true) -> "Hindi"
            languageBucket.contains("English", ignoreCase = true) -> "English"
            else -> languageBucket
        }

    val formattedImdb: String
        get() = String.format(Locale.US, "%.1f", imdbRating.coerceIn(5.0f, 9.9f))

    val ottSummary: String
        get() = if (ottPlatforms.isEmpty()) "Official Trailer & OTT Guide" else ottPlatforms.joinToString(" • ")

    val trailerSearchUrl: String
        get() {
            val encoded = java.net.URLEncoder.encode("$title $year official trailer", "UTF-8")
            return "https://www.youtube.com/results?search_query=$encoded"
        }

    val justWatchSearchUrl: String
        get() {
            val encoded = java.net.URLEncoder.encode("$title $year", "UTF-8")
            return "https://www.justwatch.com/in/search?q=$encoded"
        }
}

data class CuratedCatalogData(
    val allMovies: List<CuratedMovieEntry> = emptyList(),
    val rankedRows: List<CuratedRankedRow> = emptyList(),
    val genres: List<String> = CuratedCinemaDirectory.DEFAULT_GENRES,
    val languageBuckets: List<String> = CuratedCinemaDirectory.DEFAULT_LANGUAGE_BUCKETS
) {
    private val byId: Map<String, CuratedMovieEntry> = allMovies.associateBy { it.id }

    fun findById(id: String): CuratedMovieEntry? = byId[id]

    fun rankedMoviesFor(
        genre: String,
        languageBucket: String,
        includeSimilar: Boolean = true,
        playableOnly: Boolean = false
    ): List<CuratedMovieEntry> {
        val ranked = rankedRows
            .filter { row ->
                (genre.equals("All", ignoreCase = true) || row.genre.equals(genre, ignoreCase = true)) &&
                    (languageBucket.equals("All", ignoreCase = true) || row.languageBucket.equals(languageBucket, ignoreCase = true))
            }
            .sortedWith(compareBy<CuratedRankedRow> { it.rank }.thenByDescending { it.imdbRating })
            .mapNotNull { row ->
                byId[row.movieId]?.let { entry ->
                    entry.copy(bestRank = row.rank, primaryGenre = row.genre)
                }
            }
            .filter { !playableOnly || !it.playableChannelId.isNullOrBlank() }
            .distinctBy { it.id }

        if (!includeSimilar) return ranked

        val existingIds = ranked.map { it.id }.toHashSet()
        val extraSimilar = allMovies
            .filter { entry ->
                entry.id !in existingIds &&
                    entry.isAdditionalRecommendation &&
                    (!playableOnly || !entry.playableChannelId.isNullOrBlank()) &&
                    (genre.equals("All", ignoreCase = true) || entry.genres.any { it.equals(genre, ignoreCase = true) }) &&
                    (languageBucket.equals("All", ignoreCase = true) || entry.languageBucket.equals(languageBucket, ignoreCase = true))
            }
            .sortedByDescending { it.imdbRating }

        return ranked + extraSimilar
    }

    fun moviesByGenre(genre: String): List<CuratedMovieEntry> {
        return allMovies
            .filter { entry ->
                genre.equals("All", ignoreCase = true) ||
                    entry.genres.any { it.equals(genre, ignoreCase = true) } ||
                    entry.languageBucket.contains(genre, ignoreCase = true)
            }
            .sortedWith(
                compareBy<CuratedMovieEntry> { it.isAdditionalRecommendation }
                    .thenBy { it.bestRank }
                    .thenByDescending { it.imdbRating }
            )
    }

    fun similarMoviesFor(entry: CuratedMovieEntry, limit: Int = 10): List<CuratedMovieEntry> {
        val explicitNames = entry.similarTitles.map { it.lowercase() }
        val explicitMatches = allMovies.filter { candidate ->
            candidate.id != entry.id &&
                explicitNames.any { candidate.title.equals(it, ignoreCase = true) }
        }
        val sameGenreAndLang = allMovies.filter { candidate ->
            candidate.id != entry.id &&
                candidate !in explicitMatches &&
                candidate.languageBucket == entry.languageBucket &&
                candidate.genres.any { g -> entry.genres.any { it.equals(g, ignoreCase = true) } }
        }.sortedByDescending { it.imdbRating }

        val crossLangSameGenre = allMovies.filter { candidate ->
            candidate.id != entry.id &&
                candidate !in explicitMatches &&
                candidate !in sameGenreAndLang &&
                candidate.genres.any { g -> entry.genres.any { it.equals(g, ignoreCase = true) } }
        }.sortedByDescending { it.imdbRating }

        return (explicitMatches + sameGenreAndLang + crossLangSameGenre).take(limit)
    }

    fun search(
        query: String,
        limit: Int = 80,
        playableOnly: Boolean = false
    ): List<CuratedMovieEntry> {
        val clean = query.trim().lowercase()
        val base = if (playableOnly) {
            allMovies.filter { !it.playableChannelId.isNullOrBlank() }
        } else {
            allMovies
        }
        if (clean.isBlank()) {
            return base.sortedWith(
                compareBy<CuratedMovieEntry> { it.bestRank }.thenByDescending { it.imdbRating }
            ).take(limit)
        }
        return base.filter { entry ->
            entry.title.lowercase().contains(clean) ||
                entry.genres.any { it.lowercase().contains(clean) } ||
                entry.languageBucket.lowercase().contains(clean) ||
                entry.year.toString() == clean ||
                entry.ottPlatforms.any { it.lowercase().contains(clean) } ||
                entry.synopsis.lowercase().contains(clean)
        }.sortedWith(
            compareByDescending<CuratedMovieEntry> { it.title.lowercase().startsWith(clean) }
                .thenBy { it.bestRank }
                .thenByDescending { it.imdbRating }
        ).take(limit)
    }
}

object CuratedCinemaDirectory {

    private const val ASSET_FILENAME = "ott_all_movies_combined.csv"

    val DEFAULT_GENRES = listOf(
        "Crime",
        "Thriller",
        "Mystery",
        "Comedy",
        "Time Travel",
        "Horror",
        "History"
    )

    val DEFAULT_LANGUAGE_BUCKETS = listOf(
        "Hindi (Bollywood)",
        "Malayalam (Hindi dubbed)",
        "English (Hollywood)"
    )

    private val canonicalTitleMap = mapOf(
        "dhrishyam" to "Drishyam",
        "mamankam" to "Mamangam"
    )

    private val playableSeedLinkMap = mapOf(
        "chalti ka naam gaadi|1958" to "yt_hindi_chalti_ka_naam_gaadi",
        "anand|1971" to "yt_hindi_anand",
        "nadiya ke paar|1982" to "yt_hindi_nadiya_ke_paar"
    )

    private val referenceImdbMap = mapOf(
        "andhadhun" to 8.2f,
        "drishyam" to 8.3f,
        "gangs of wasseypur" to 8.2f,
        "kahaani" to 8.1f,
        "a wednesday" to 8.1f,
        "black friday" to 8.4f,
        "badla" to 7.8f,
        "drishyam 2" to 8.2f,
        "paan singh tomar" to 8.2f,
        "talvar" to 8.1f,
        "pink" to 8.1f,
        "satya" to 8.3f,
        "company" to 8.0f,
        "vaastav" to 8.0f,
        "special 26" to 8.0f,
        "johnny gaddaar" to 7.9f,
        "sarkar" to 7.6f,
        "talaash" to 7.2f,
        "raazi" to 7.7f,
        "baby" to 7.9f,
        "neerja" to 7.6f,
        "ugly" to 7.9f,
        "bhool bhulaiyaa" to 7.5f,
        "jaane bhi do yaaro" to 8.3f,
        "3 idiots" to 8.4f,
        "hera pheri" to 8.2f,
        "andaz apna apna" to 8.0f,
        "chupke chupke" to 8.3f,
        "golmaal" to 8.5f,
        "munna bhai mbbs" to 8.1f,
        "padosan" to 8.0f,
        "chalti ka naam gaadi" to 8.0f,
        "jab we met" to 7.9f,
        "pk" to 8.1f,
        "chashme buddoor" to 7.9f,
        "stree" to 7.5f,
        "tumbbad" to 8.2f,
        "raaz" to 6.6f,
        "bhoot" to 6.4f,
        "mughal-e-azam" to 8.1f,
        "lagaan" to 8.1f,
        "jodhaa akbar" to 7.5f,
        "sardar udham" to 8.4f,
        "the legend of bhagat singh" to 8.1f,
        "gandhi" to 8.0f,
        "mother india" to 7.8f,
        "shershaah" to 8.3f,
        "uri" to 8.2f,
        "chhaava" to 7.9f,
        "sam bahadur" to 7.7f,
        "kalki 2898 ad" to 7.2f,
        "aditya 369 (dub)" to 7.9f,
        "mr. india" to 7.7f,
        "anjaam pathiraa" to 7.9f,
        "joseph" to 8.0f,
        "memories" to 8.0f,
        "iratta" to 7.7f,
        "kannur squad" to 7.6f,
        "nayattu" to 8.1f,
        "jana gana mana" to 8.3f,
        "aavesham" to 7.9f,
        "manichitrathazhu" to 8.7f,
        "bramayugam" to 7.9f,
        "manjummel boys" to 8.2f,
        "aadujeevitham" to 7.5f,
        "minnal murali" to 7.8f,
        "nadodikkattu" to 8.6f,
        "romancham" to 7.5f,
        "premam" to 8.3f,
        "the godfather" to 9.2f,
        "the godfather part ii" to 9.0f,
        "goodfellas" to 8.7f,
        "pulp fiction" to 8.9f,
        "the departed" to 8.5f,
        "heat" to 8.3f,
        "city of god" to 8.6f,
        "fargo" to 8.1f,
        "no country for old men" to 8.2f,
        "the silence of the lambs" to 8.6f,
        "se7en" to 8.6f,
        "psycho" to 8.5f,
        "shutter island" to 8.2f,
        "gone girl" to 8.1f,
        "prisoners" to 8.2f,
        "memento" to 8.4f,
        "the prestige" to 8.5f,
        "rear window" to 8.5f,
        "vertigo" to 8.3f,
        "oldboy" to 8.3f,
        "parasite" to 8.5f,
        "the usual suspects" to 8.5f,
        "knives out" to 7.9f,
        "chinatown" to 8.1f,
        "l.a. confidential" to 8.2f,
        "the sixth sense" to 8.2f,
        "superbad" to 7.6f,
        "the hangover" to 7.7f,
        "groundhog day" to 8.0f,
        "monty python and the holy grail" to 8.2f,
        "some like it hot" to 8.2f,
        "back to the future" to 8.5f,
        "back to the future part ii" to 7.8f,
        "interstellar" to 8.7f,
        "terminator 2" to 8.6f,
        "the terminator" to 8.1f,
        "12 monkeys" to 8.0f,
        "edge of tomorrow" to 7.9f,
        "avengers: endgame" to 8.4f,
        "the exorcist" to 8.1f,
        "the shining" to 8.4f,
        "hereditary" to 7.3f,
        "get out" to 7.8f,
        "alien" to 8.5f,
        "the thing" to 8.2f,
        "jaws" to 8.1f,
        "schindler's list" to 9.0f,
        "braveheart" to 8.3f,
        "gladiator" to 8.5f,
        "saving private ryan" to 8.6f,
        "oppenheimer" to 8.3f,
        "the pianist" to 8.5f,
        "1917" to 8.2f,
        "downfall" to 8.2f,
        "12 years a slave" to 8.1f
    )

    private val defaultPlatformsByLanguage = mapOf(
        "Hindi (Bollywood)" to listOf("Netflix", "Prime Video", "JioHotstar", "YouTube Movies"),
        "Malayalam (Hindi dubbed)" to listOf("Prime Video", "JioHotstar", "SonyLIV", "YouTube Hindi Dub"),
        "English (Hollywood)" to listOf("Netflix", "Prime Video", "Apple TV+", "JioHotstar")
    )

    private val additionalRecommendedMovies: List<CuratedMovieEntry> = listOf(
        CuratedMovieEntry(
            id = "sim_12th_fail",
            title = "12th Fail",
            year = 2023,
            genres = listOf("History", "Drama", "Thriller"),
            primaryGenre = "History",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 21,
            genreRanks = mapOf("History" to 21),
            imdbRating = 8.8f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("JioHotstar"),
            synopsis = "Acclaimed biographical drama of IPS officer Manoj Kumar Sharma's extraordinary perseverance from Chambal to UPSC.",
            similarTitles = listOf("Sardar Udham", "Lagaan", "3 Idiots"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_laapataa_ladies",
            title = "Laapataa Ladies",
            year = 2023,
            genres = listOf("Comedy", "Mystery"),
            primaryGenre = "Comedy",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 21,
            genreRanks = mapOf("Comedy" to 21, "Mystery" to 21),
            imdbRating = 8.4f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix"),
            synopsis = "Heartwarming satirical comedy-mystery sparked when two young brides get swapped on an express train.",
            similarTitles = listOf("3 Idiots", "Chupke Chupke", "Jaane Bhi Do Yaaro"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_maharaja_hindi",
            title = "Maharaja (Hindi Dubbed)",
            year = 2024,
            genres = listOf("Crime", "Thriller", "Mystery"),
            primaryGenre = "Thriller",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 21,
            genreRanks = mapOf("Crime" to 21, "Thriller" to 21, "Mystery" to 21),
            imdbRating = 8.5f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix"),
            synopsis = "A soft-spoken barber insists police recover his stolen iron dustbin, unravelling a razor-sharp non-linear crime puzzle.",
            similarTitles = listOf("Drishyam", "Andhadhun", "Oldboy"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_kill_2024",
            title = "Kill",
            year = 2024,
            genres = listOf("Crime", "Thriller"),
            primaryGenre = "Crime",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 22,
            genreRanks = mapOf("Crime" to 22, "Thriller" to 22),
            imdbRating = 7.6f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("JioHotstar"),
            synopsis = "An NSG commando battles armed train dacoits across cramped sleeper coaches in relentless kinetic suspense.",
            similarTitles = listOf("NH10", "Baby", "Johnny Gaddaar"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_kantara",
            title = "Kantara (Hindi Dubbed)",
            year = 2022,
            genres = listOf("Horror", "Mystery", "History"),
            primaryGenre = "Horror",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 21,
            genreRanks = mapOf("Horror" to 21, "Mystery" to 22, "History" to 22),
            imdbRating = 8.2f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix", "Prime Video"),
            synopsis = "Folklore, spirit possession, and forest land conflict collide in a thunderous supernatural thriller.",
            similarTitles = listOf("Tumbbad", "Bramayugam", "Manichitrathazhu"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_maanaadu",
            title = "Maanaadu (Hindi Dubbed)",
            year = 2021,
            genres = listOf("Time Travel", "Thriller", "Mystery"),
            primaryGenre = "Time Travel",
            languageBucket = "Hindi (Bollywood)",
            bestRank = 21,
            genreRanks = mapOf("Time Travel" to 21, "Thriller" to 23),
            imdbRating = 8.3f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("SonyLIV", "Prime Video"),
            synopsis = "Caught in a relentless political assassination time loop, an ordinary traveller must outwit a cunning cop each reset.",
            similarTitles = listOf("Source Code", "Edge of Tomorrow", "Aditya 369 (dub)"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_kumbalangi_nights",
            title = "Kumbalangi Nights",
            year = 2019,
            genres = listOf("Comedy", "Thriller"),
            primaryGenre = "Comedy",
            languageBucket = "Malayalam (Hindi dubbed)",
            bestRank = 21,
            genreRanks = mapOf("Comedy" to 21),
            imdbRating = 8.5f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Prime Video", "YouTube Official"),
            synopsis = "Four estranged brothers in an island fishing hamlet mend ties while confronting a menacing guest.",
            similarTitles = listOf("Manjummel Boys", "Premam", "Jaya Jaya Jaya Jaya Hey"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_2018_kerala",
            title = "2018: Everyone Is a Hero",
            year = 2023,
            genres = listOf("History", "Thriller"),
            primaryGenre = "History",
            languageBucket = "Malayalam (Hindi dubbed)",
            bestRank = 20,
            genreRanks = mapOf("History" to 20, "Thriller" to 21),
            imdbRating = 8.3f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("SonyLIV"),
            synopsis = "True-to-life chronicle of ordinary villagers and fishermen uniting during the devastating 2018 floods.",
            similarTitles = listOf("Aadujeevitham", "Manjummel Boys", "Traffic"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_kishkindha_kaandam",
            title = "Kishkindha Kaandam",
            year = 2024,
            genres = listOf("Mystery", "Thriller", "Crime"),
            primaryGenre = "Mystery",
            languageBucket = "Malayalam (Hindi dubbed)",
            bestRank = 21,
            genreRanks = mapOf("Mystery" to 21, "Thriller" to 22),
            imdbRating = 8.1f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("JioHotstar"),
            synopsis = "Strange disappearances in a monkey-inhabited forest reserve unearth fragile memories and buried family secrets.",
            similarTitles = listOf("Drishyam", "Anweshippin Kandethum", "Kooman"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_bhoothakaalam",
            title = "Bhoothakaalam",
            year = 2022,
            genres = listOf("Horror", "Mystery"),
            primaryGenre = "Horror",
            languageBucket = "Malayalam (Hindi dubbed)",
            bestRank = 21,
            genreRanks = mapOf("Horror" to 21),
            imdbRating = 7.6f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("SonyLIV"),
            synopsis = "From the director of Bramayugam — grief inside an old house mutates into suffocating psychological dread.",
            similarTitles = listOf("Bramayugam", "Ezra", "Hereditary"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_dark_knight",
            title = "The Dark Knight",
            year = 2008,
            genres = listOf("Crime", "Thriller"),
            primaryGenre = "Crime",
            languageBucket = "English (Hollywood)",
            bestRank = 21,
            genreRanks = mapOf("Crime" to 21, "Thriller" to 21),
            imdbRating = 9.0f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix", "Prime Video"),
            synopsis = "Gotham's crime syndicate unleashes chaos through the Joker, pushing Batman's code to the edge.",
            similarTitles = listOf("Heat", "The Departed", "Se7en"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_inception",
            title = "Inception",
            year = 2010,
            genres = listOf("Thriller", "Mystery", "Time Travel"),
            primaryGenre = "Thriller",
            languageBucket = "English (Hollywood)",
            bestRank = 22,
            genreRanks = mapOf("Thriller" to 22, "Mystery" to 21, "Time Travel" to 21),
            imdbRating = 8.8f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix", "Prime Video", "Apple TV+"),
            synopsis = "Corporate dream-heist specialists dive across nested subconscious layers where time dilates exponentially.",
            similarTitles = listOf("Interstellar", "Tenet", "Memento"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_arrival",
            title = "Arrival",
            year = 2016,
            genres = listOf("Time Travel", "Mystery"),
            primaryGenre = "Time Travel",
            languageBucket = "English (Hollywood)",
            bestRank = 22,
            genreRanks = mapOf("Time Travel" to 22, "Mystery" to 22),
            imdbRating = 7.9f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Prime Video", "Netflix"),
            synopsis = "A linguist decoding alien pictograms begins experiencing time non-linearly across past and future.",
            similarTitles = listOf("Interstellar", "Predestination", "About Time"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_knives_out_glass",
            title = "All Quiet on the Western Front",
            year = 2022,
            genres = listOf("History"),
            primaryGenre = "History",
            languageBucket = "English (Hollywood)",
            bestRank = 21,
            genreRanks = mapOf("History" to 21),
            imdbRating = 7.8f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Netflix"),
            synopsis = "Academy Award-winning WWI epic chronicling trench survival and the devastating human cost of war.",
            similarTitles = listOf("1917", "Saving Private Ryan", "Dunkirk"),
            isAdditionalRecommendation = true
        ),
        CuratedMovieEntry(
            id = "sim_nice_guys",
            title = "The Nice Guys",
            year = 2016,
            genres = listOf("Comedy", "Crime", "Mystery"),
            primaryGenre = "Comedy",
            languageBucket = "English (Hollywood)",
            bestRank = 21,
            genreRanks = mapOf("Comedy" to 21, "Mystery" to 23),
            imdbRating = 7.4f,
            hindiDubAvailable = true,
            ottPlatforms = listOf("Prime Video"),
            synopsis = "Two mismatched 1977 Los Angeles private investigators stumble into a wild conspiracy with razor-sharp laughs.",
            similarTitles = listOf("Knives Out", "Superbad", "Clue"),
            isAdditionalRecommendation = true
        )
    )

    fun loadFromAssets(context: Context): CuratedCatalogData {
        return runCatching {
            context.assets.open(ASSET_FILENAME).use { stream ->
                loadFromStream(stream)
            }
        }.getOrElse {
            loadFromStream(ByteArray(0).inputStream())
        }
    }

    fun loadFromStream(inputStream: InputStream): CuratedCatalogData {
        val rawRows = mutableListOf<CuratedRankedRow>()
        val genresSeen = linkedSetOf<String>()
        val langsSeen = linkedSetOf<String>()

        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            reader.lineSequence().forEachIndexed { lineIdx, rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty()) return@forEachIndexed
                if (lineIdx == 0 && line.startsWith("genre,", ignoreCase = true)) return@forEachIndexed
                val cols = parseCsvLine(line)
                if (cols.size < 5) return@forEachIndexed

                val genre = cols[0].trim()
                val languageBucket = cols[1].trim()
                val rank = cols[2].trim().toIntOrNull() ?: 99
                val rawTitle = cols[3].trim()
                val title = canonicalTitleMap[rawTitle.lowercase()] ?: rawTitle
                val year = cols[4].trim().toIntOrNull() ?: 0
                val csvImdb = cols.getOrNull(5)?.trim()?.toFloatOrNull()
                val csvHindiDub = cols.getOrNull(6)?.trim()
                val csvOtt = cols.getOrNull(7)?.trim().orEmpty()

                val imdb = csvImdb
                    ?: referenceImdbMap[title.lowercase()]
                    ?: referenceImdbMap[rawTitle.lowercase()]
                    ?: defaultImdbForRank(rank)

                val hindiDub = when {
                    csvHindiDub.equals("true", true) || csvHindiDub.equals("yes", true) -> true
                    languageBucket.contains("Hindi", ignoreCase = true) -> true
                    else -> false
                }

                val platforms = if (csvOtt.isNotBlank()) {
                    csvOtt.split("|", ";", "/").map { it.trim() }.filter { it.isNotEmpty() }
                } else {
                    defaultPlatformsByLanguage[languageBucket] ?: listOf("Netflix", "Prime Video")
                }

                val movieId = buildMovieId(title, year, languageBucket)
                genresSeen += genre
                langsSeen += languageBucket

                rawRows += CuratedRankedRow(
                    genre = genre,
                    languageBucket = languageBucket,
                    rank = rank,
                    title = title,
                    year = year,
                    imdbRating = imdb,
                    hindiDubAvailable = hindiDub,
                    ottPlatforms = platforms,
                    movieId = movieId
                )
            }
        }

        val grouped = rawRows.groupBy { it.movieId }
        val csvMovies = grouped.values.map { group ->
            val first = group.minByOrNull { it.rank }!!
            val distinctGenres = group.map { it.genre }.distinct()
            val genreRankMap = group.associate { it.genre to it.rank }
            val playableId = playableSeedLinkMap["${first.title.lowercase()}|${first.year}"]
            val langDesc = if (first.languageBucket.contains("Malayalam", true)) {
                "Malayalam cinema acclaimed pick with Hindi dubbed audio availability."
            } else {
                "${first.languageBucket} top-ranked ${distinctGenres.joinToString("/")} feature ($first.year)."
            }.replace("(${first.year})", "(${first.year})")

            CuratedMovieEntry(
                id = first.movieId,
                title = first.title,
                year = first.year,
                genres = distinctGenres,
                primaryGenre = first.genre,
                languageBucket = first.languageBucket,
                bestRank = group.minOf { it.rank },
                genreRanks = genreRankMap,
                imdbRating = first.imdbRating,
                hindiDubAvailable = group.any { it.hindiDubAvailable },
                ottPlatforms = first.ottPlatforms,
                synopsis = buildSynopsis(first.title, first.year, first.languageBucket, distinctGenres, first.rank, langDesc),
                similarTitles = emptyList(),
                playableChannelId = playableId,
                isAdditionalRecommendation = false
            )
        }

        val existingIds = csvMovies.map { it.id }.toHashSet()
        val combinedMovies = csvMovies + additionalRecommendedMovies.filter { it.id !in existingIds }

        val finalGenres = if (genresSeen.isNotEmpty()) genresSeen.toList() else DEFAULT_GENRES
        val finalLanguages = if (langsSeen.isNotEmpty()) langsSeen.toList() else DEFAULT_LANGUAGE_BUCKETS

        return CuratedCatalogData(
            allMovies = combinedMovies.sortedWith(
                compareBy<CuratedMovieEntry> { it.isAdditionalRecommendation }
                    .thenBy { it.bestRank }
                    .thenByDescending { it.imdbRating }
            ),
            rankedRows = rawRows,
            genres = finalGenres,
            languageBuckets = finalLanguages
        )
    }

    private fun buildSynopsis(
        title: String,
        year: Int,
        languageBucket: String,
        genres: List<String>,
        rank: Int,
        fallback: String
    ): String {
        val label = genres.joinToString(" • ")
        return when {
            languageBucket.contains("Malayalam", true) ->
                "#$rank in Malayalam Top 20 ($label, $year) — Celebrated regional cinema available in Hindi dubbed format across major platforms."
            languageBucket.contains("Hindi", true) ->
                "#$rank in Bollywood Top 20 ($label, $year) — High-acclaim Hindi cinema showcase curated for genre fans."
            else ->
                "#$rank in Hollywood Top 20 ($label, $year) — Critically acclaimed cinema standout featured on SauraTV."
        }.ifBlank { fallback }
    }

    private fun defaultImdbForRank(rank: Int): Float = when {
        rank <= 3 -> 8.2f
        rank <= 8 -> 7.8f
        rank <= 14 -> 7.4f
        else -> 7.1f
    }

    private fun buildMovieId(title: String, year: Int, languageBucket: String): String {
        val langTag = when {
            languageBucket.contains("Hindi (Bollywood)", true) -> "hi"
            languageBucket.contains("Malayalam", true) -> "ml"
            else -> "en"
        }
        val slug = title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
        return "cur_${langTag}_${slug}_$year"
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result += current.toString()
        return result
    }
}
