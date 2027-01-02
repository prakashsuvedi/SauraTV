package com.example.data.network

import android.util.Xml
import com.example.data.model.BreakingHeadlineItem
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.ContentSourceType
import com.example.data.model.LiveMatchEvent
import com.example.data.model.MatchStatusState
import com.example.data.model.NewsRegionPillar
import com.example.data.model.SportKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class LiveSportsNewsSnapshot(
    val matches: List<LiveMatchEvent>,
    val headlines: List<BreakingHeadlineItem>
)

class LiveSportsAndNewsService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    companion object {
        private const val UA = "SauraTV-Android/2.1"

        private data class EspnTarget(
            val url: String,
            val sport: SportKind,
            val league: String,
            val region: NewsRegionPillar
        )

        private data class NewsFeedTarget(
            val name: String,
            val url: String,
            val region: NewsRegionPillar,
            val tag: String
        )

        private val ESPN_TARGETS = listOf(
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard",
                sport = SportKind.BASKETBALL,
                league = "NBA",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard",
                sport = SportKind.AMERICAN_FOOTBALL,
                league = "NFL",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/hockey/nhl/scoreboard",
                sport = SportKind.HOCKEY,
                league = "NHL",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard",
                sport = SportKind.FOOTBALL,
                league = "Premier League",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard",
                sport = SportKind.FOOTBALL,
                league = "La Liga",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/soccer/ita.1/scoreboard",
                sport = SportKind.FOOTBALL,
                league = "Serie A",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/soccer/ind.1/scoreboard",
                sport = SportKind.FOOTBALL,
                league = "Indian Super League",
                region = NewsRegionPillar.INDIA
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard",
                sport = SportKind.FOOTBALL,
                league = "UEFA Champions League",
                region = NewsRegionPillar.WEST
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/cricket/8044/scoreboard",
                sport = SportKind.CRICKET,
                league = "Big Bash League",
                region = NewsRegionPillar.GLOBAL
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/racing/f1/scoreboard",
                sport = SportKind.MOTORSPORT,
                league = "Formula 1",
                region = NewsRegionPillar.GLOBAL
            ),
            EspnTarget(
                url = "https://site.api.espn.com/apis/site/v2/sports/tennis/atp/scoreboard",
                sport = SportKind.TENNIS,
                league = "ATP Tennis",
                region = NewsRegionPillar.GLOBAL
            )
        )

        private val NEWS_TARGETS = listOf(
            NewsFeedTarget("OnlineKhabar Nepal", "https://english.onlinekhabar.com/feed", NewsRegionPillar.NEPAL, "Nepal"),
            NewsFeedTarget("Kathmandu Post", "https://kathmandupost.com/rss", NewsRegionPillar.NEPAL, "Nepal"),
            NewsFeedTarget("BBC Nepali", "https://feeds.bbci.co.uk/nepali/rss.xml", NewsRegionPillar.NEPAL, "नेपाली"),
            NewsFeedTarget("NDTV Top Stories", "https://feeds.feedburner.com/ndtvnews-top-stories", NewsRegionPillar.INDIA, "India"),
            NewsFeedTarget("Hindustan Times", "https://www.hindustantimes.com/feeds/rss/india-news/rssfeed.xml", NewsRegionPillar.INDIA, "India"),
            NewsFeedTarget("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", NewsRegionPillar.WEST, "World"),
            NewsFeedTarget("NPR Headlines", "https://feeds.npr.org/1001/rss.xml", NewsRegionPillar.WEST, "US & West"),
            NewsFeedTarget("Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", NewsRegionPillar.GLOBAL, "Global"),
            NewsFeedTarget("The Guardian World", "https://www.theguardian.com/world/rss", NewsRegionPillar.GLOBAL, "Global")
        )

        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val NEPAL_HINT = Regex("\\b(nepal|nepalese|kathmandu|npl|pokhara|biratnagar|janakpur)\\b", RegexOption.IGNORE_CASE)
        private val INDIA_HINT = Regex("\\b(india|indian|ipl|bcci|mumbai|chennai|bengaluru|kolkata|delhi|hyderabad)\\b", RegexOption.IGNORE_CASE)
        private val WEST_HINT = Regex("\\b(premier league|arsenal|liverpool|chelsea|manchester|real madrid|barcelona|champions league|england|usa)\\b", RegexOption.IGNORE_CASE)

        fun cleanFeedText(raw: String): String = raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace(HTML_TAG_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()

        private fun inferSportsRegion(text: String, fallback: NewsRegionPillar): NewsRegionPillar = when {
            NEPAL_HINT.containsMatchIn(text) -> NewsRegionPillar.NEPAL
            INDIA_HINT.containsMatchIn(text) -> NewsRegionPillar.INDIA
            WEST_HINT.containsMatchIn(text) -> NewsRegionPillar.WEST
            else -> fallback
        }

        private fun recommendSportQuery(sport: SportKind, region: NewsRegionPillar): String = when (sport) {
            SportKind.CRICKET -> when (region) {
                NewsRegionPillar.NEPAL -> "nepal kantipur sports"
                NewsRegionPillar.INDIA -> "dd sports cricket india"
                else -> "cricket sports live"
            }
            SportKind.BASKETBALL -> "nba basketball sports live"
            SportKind.AMERICAN_FOOTBALL -> "nfl football sports live"
            SportKind.HOCKEY -> "hockey nhl sports live"
            SportKind.MOTORSPORT -> "racing motorsport f1 sports"
            SportKind.TENNIS -> "tennis sports live"
            SportKind.BASEBALL -> "baseball mlb sports live"
            SportKind.FOOTBALL -> "sports football live"
        }

        private fun recommendNewsQuery(region: NewsRegionPillar): String = when (region) {
            NewsRegionPillar.NEPAL -> "kantipur ap1 news24 nepal"
            NewsRegionPillar.INDIA -> "ndtv dd news aaj tak india"
            NewsRegionPillar.WEST -> "bbc cnn france 24 news"
            NewsRegionPillar.GLOBAL -> "al jazeera dw bbc world news"
        }

        fun parseEspnScoreboardJson(
            rawJson: String,
            sport: SportKind,
            defaultLeague: String,
            defaultRegion: NewsRegionPillar
        ): List<LiveMatchEvent> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val collected = mutableListOf<Pair<JSONObject, String>>()

            val topEvents = root.optJSONArray("events")
            if (topEvents != null) {
                for (i in 0 until topEvents.length()) {
                    topEvents.optJSONObject(i)?.let { collected += it to defaultLeague }
                }
            }

            val sportsArr = root.optJSONArray("sports")
            if (sportsArr != null) {
                for (s in 0 until sportsArr.length()) {
                    val leagues = sportsArr.optJSONObject(s)?.optJSONArray("leagues") ?: JSONArray()
                    for (l in 0 until leagues.length()) {
                        val leagueObj = leagues.optJSONObject(l) ?: continue
                        val lgName = leagueObj.optString("name", defaultLeague).ifBlank { defaultLeague }
                        val events = leagueObj.optJSONArray("events") ?: JSONArray()
                        for (e in 0 until events.length()) {
                            events.optJSONObject(e)?.let { collected += it to lgName }
                        }
                    }
                }
            }

            return collected.mapNotNull { (ev, leagueName) ->
                val comps = ev.optJSONArray("competitions")
                val comp0 = comps?.optJSONObject(0)
                val competitors = comp0?.optJSONArray("competitors") ?: JSONArray()
                var homeObj: JSONObject? = null
                var awayObj: JSONObject? = null
                for (i in 0 until competitors.length()) {
                    val c = competitors.optJSONObject(i) ?: continue
                    when (c.optString("homeAway").lowercase()) {
                        "home" -> homeObj = c
                        "away" -> awayObj = c
                    }
                }
                if (homeObj == null && competitors.length() > 0) homeObj = competitors.optJSONObject(0)
                if (awayObj == null && competitors.length() > 1) awayObj = competitors.optJSONObject(1)

                val homeTeamObj = homeObj?.optJSONObject("team")
                val awayTeamObj = awayObj?.optJSONObject("team")
                val homeName = homeTeamObj?.optString("shortDisplayName").orEmpty()
                    .ifBlank { homeTeamObj?.optString("displayName").orEmpty() }
                    .ifBlank { "Home" }
                val awayName = awayTeamObj?.optString("shortDisplayName").orEmpty()
                    .ifBlank { awayTeamObj?.optString("displayName").orEmpty() }
                    .ifBlank { "Away" }
                if (homeName == "Home" && awayName == "Away") return@mapNotNull null

                val statusType = ev.optJSONObject("status")?.optJSONObject("type")
                val rawState = statusType?.optString("state").orEmpty().lowercase()
                val statusState = when (rawState) {
                    "in" -> MatchStatusState.LIVE
                    "post" -> MatchStatusState.FINAL
                    else -> MatchStatusState.UPCOMING
                }
                val statusDetail = statusType?.optString("shortDetail").orEmpty()
                    .ifBlank { statusType?.optString("detail").orEmpty() }
                    .ifBlank { statusState.label }
                val title = ev.optString("name").ifBlank { "$homeName vs $awayName" }
                val region = inferSportsRegion("$title $leagueName $homeName $awayName", defaultRegion)
                val defaultScore = if (statusState == MatchStatusState.UPCOMING) "-" else "0"

                LiveMatchEvent(
                    id = "sp_${sport.name.lowercase()}_${ev.optString("id", abs(title.hashCode()).toString())}",
                    sport = sport,
                    league = leagueName,
                    title = title,
                    homeTeam = homeName,
                    awayTeam = awayName,
                    homeScore = if (statusState == MatchStatusState.UPCOMING) "-" else homeObj?.optString("score").orEmpty().ifBlank { defaultScore },
                    awayScore = if (statusState == MatchStatusState.UPCOMING) "-" else awayObj?.optString("score").orEmpty().ifBlank { defaultScore },
                    homeAbbr = homeTeamObj?.optString("abbreviation").orEmpty().ifBlank { homeName.take(3) }.uppercase(),
                    awayAbbr = awayTeamObj?.optString("abbreviation").orEmpty().ifBlank { awayName.take(3) }.uppercase(),
                    statusState = statusState,
                    statusDetail = statusDetail,
                    startTimeIso = ev.optString("date"),
                    regionPillar = region,
                    venue = comp0?.optJSONObject("venue")?.optString("fullName")?.takeIf { it.isNotBlank() },
                    sourceName = "ESPN Live",
                    recommendedChannelQuery = recommendSportQuery(sport, region)
                )
            }
        }

        fun parseCricinfoRssXml(rawXml: String): List<LiveMatchEvent> {
            val out = mutableListOf<LiveMatchEvent>()
            runCatching {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(StringReader(rawXml))

                var insideItem = false
                var currentTag = ""
                var title = ""
                var desc = ""
                var link = ""
                var pubDate = ""

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT && out.size < 20) {
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            val name = parser.name.lowercase()
                            if (name == "item") {
                                insideItem = true
                                title = ""
                                desc = ""
                                link = ""
                                pubDate = ""
                            } else if (insideItem) {
                                currentTag = name
                            }
                        }
                        XmlPullParser.TEXT -> if (insideItem) {
                            when (currentTag) {
                                "title" -> title += parser.text
                                "description" -> desc += parser.text
                                "link" -> link += parser.text
                                "pubdate" -> pubDate += parser.text
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            val name = parser.name.lowercase()
                            currentTag = ""
                            if (name == "item" && insideItem) {
                                insideItem = false
                                val cleanTitle = cleanFeedText(title)
                                if (cleanTitle.isNotBlank()) {
                                    val vsParts = cleanTitle.split(Regex("\\s+v(?:s\\.?)?\\s+", RegexOption.IGNORE_CASE), limit = 2)
                                    val left = vsParts.getOrElse(0) { cleanTitle }.trim()
                                    val right = vsParts.getOrElse(1) { "" }.trim()
                                    val scoreRx = Regex("^(.*?)\\s+(\\d+(?:/\\d+)?(?:\\s*\\*)?(?:\\s*&\\s*\\d+(?:/\\d+)?)?)$")

                                    fun splitSide(side: String, fallback: String): Pair<String, String> {
                                        val m = scoreRx.find(side)
                                        return if (m != null) m.groupValues[1].trim() to m.groupValues[2].trim()
                                        else side.ifBlank { fallback } to "-"
                                    }

                                    val (homeTeam, homeScore) = splitSide(left, "Home XI")
                                    val (awayTeam, awayScore) = splitSide(right, "Away XI")
                                    val cleanDesc = cleanFeedText(desc)
                                    val combinedLow = "$cleanTitle $cleanDesc".lowercase()
                                    val isFinished = Regex("\\b(won by|drawn|tied|no result|abandoned)\\b").containsMatchIn(combinedLow)
                                    val isLive = '*' in cleanTitle || Regex("\\b(live|stumps|trail|lead|need)\\b").containsMatchIn(combinedLow)
                                    val status = when {
                                        isFinished -> MatchStatusState.FINAL
                                        isLive -> MatchStatusState.LIVE
                                        else -> MatchStatusState.UPCOMING
                                    }
                                    val region = inferSportsRegion(combinedLow, NewsRegionPillar.GLOBAL)
                                    out += LiveMatchEvent(
                                        id = "cric_${abs((link.ifBlank { cleanTitle }).hashCode())}",
                                        sport = SportKind.CRICKET,
                                        league = "International & League Cricket",
                                        title = cleanTitle,
                                        homeTeam = homeTeam,
                                        awayTeam = awayTeam,
                                        homeScore = homeScore,
                                        awayScore = awayScore,
                                        homeAbbr = homeTeam.take(3).uppercase(),
                                        awayAbbr = awayTeam.take(3).uppercase(),
                                        statusState = status,
                                        statusDetail = cleanDesc.take(90).ifBlank { status.label },
                                        startTimeIso = cleanFeedText(pubDate),
                                        regionPillar = region,
                                        sourceName = "ESPNcricinfo RSS",
                                        recommendedChannelQuery = recommendSportQuery(SportKind.CRICKET, region)
                                    )
                                }
                            }
                        }
                    }
                    eventType = parser.next()
                }
            }
            return out
        }

        fun parseBreakingNewsRssXml(
            rawXml: String,
            sourceName: String,
            region: NewsRegionPillar,
            categoryTag: String,
            limit: Int = 8
        ): List<BreakingHeadlineItem> {
            val out = mutableListOf<BreakingHeadlineItem>()
            runCatching {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(StringReader(rawXml))

                var insideEntry = false
                var currentTag = ""
                var title = ""
                var summary = ""
                var link = ""
                var pubDate = ""
                var imageUrl = ""

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT && out.size < limit) {
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            val name = parser.name.lowercase()
                            if (name == "item" || name == "entry") {
                                insideEntry = true
                                title = ""
                                summary = ""
                                link = ""
                                pubDate = ""
                                imageUrl = ""
                            } else if (insideEntry) {
                                currentTag = name
                                if (name == "link") {
                                    val href = parser.getAttributeValue(null, "href").orEmpty()
                                    if (href.startsWith("http")) link = href
                                } else if (name == "media:thumbnail" || name == "media:content" || name == "enclosure") {
                                    val urlAttr = parser.getAttributeValue(null, "url").orEmpty()
                                    val isPixel = Regex("pixel|1x1|spacer|tracking|beacon", RegexOption.IGNORE_CASE).containsMatchIn(urlAttr)
                                    if (urlAttr.startsWith("http") && !isPixel && imageUrl.isBlank()) imageUrl = urlAttr
                                }
                            }
                        }
                        XmlPullParser.TEXT -> if (insideEntry) {
                            when (currentTag) {
                                "title" -> title += parser.text
                                "description", "summary", "content" -> summary += parser.text
                                "link" -> if (link.isBlank()) link += parser.text
                                "pubdate", "updated", "published" -> pubDate += parser.text
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            val name = parser.name.lowercase()
                            currentTag = ""
                            if ((name == "item" || name == "entry") && insideEntry) {
                                insideEntry = false
                                val cleanTitle = cleanFeedText(title).take(180)
                                val cleanSummary = cleanFeedText(summary).take(260)
                                if (cleanTitle.length >= 10) {
                                    out += BreakingHeadlineItem(
                                        id = "news_${abs((link.ifBlank { "$sourceName:$cleanTitle" }).hashCode())}",
                                        title = cleanTitle,
                                        summary = cleanSummary.ifBlank { cleanTitle },
                                        sourceName = sourceName,
                                        url = cleanFeedText(link).ifBlank { "https://news.google.com" },
                                        publishedAtIso = cleanFeedText(pubDate),
                                        regionPillar = region,
                                        categoryTag = categoryTag,
                                        imageUrl = imageUrl.takeIf { it.isNotBlank() },
                                        recommendedChannelQuery = recommendNewsQuery(region)
                                    )
                                }
                            }
                        }
                    }
                    eventType = parser.next()
                }
            }
            return out
        }

        fun resolveChannelForSportOrNews(
            query: String,
            regionHint: NewsRegionPillar,
            catalog: List<ChannelWithPrograms>,
            isNews: Boolean
        ): ChannelWithPrograms? {
            val livePool = catalog.filter {
                it.channel.streamUrl.isNotBlank() &&
                    (it.channel.contentType == ContentSourceType.LIVE_TV || it.channel.contentType == ContentSourceType.YOUTUBE)
            }
            if (livePool.isEmpty()) return null

            val tokens = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
            val newsRx = Regex("\\b(news|24|samachar|khabar|jazeera|bbc|cnn|ndtv|aaj|kantipur)\\b")
            val sportRx = Regex("\\b(sport|cricket|football|soccer|tennis|dd sports|espn|racing)\\b")

            return livePool.maxByOrNull { item ->
                val ch = item.channel
                val hay = "${ch.name} ${ch.category} ${ch.genresCsv} ${ch.countryName} ${ch.description}".lowercase()
                var score = 0
                if (isNews && newsRx.containsMatchIn(hay)) score += 18
                if (!isNews && sportRx.containsMatchIn(hay)) score += 18
                if (ch.countryCode.equals(regionHint.countryCode, ignoreCase = true)) score += 8
                if (ch.contentType == ContentSourceType.LIVE_TV) score += 4
                for (t in tokens) {
                    if (t in hay) score += 6
                }
                score
            }
        }
    }

    private suspend fun fetchBodyOrNull(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    suspend fun fetchLiveSnapshot(): LiveSportsNewsSnapshot = coroutineScope {
        val espnJobs = ESPN_TARGETS.map { target ->
            async {
                val raw = fetchBodyOrNull(target.url) ?: return@async emptyList<LiveMatchEvent>()
                parseEspnScoreboardJson(raw, target.sport, target.league, target.region)
            }
        }
        val cricinfoJob = async {
            val xml = fetchBodyOrNull("https://static.cricinfo.com/rss/livescores.xml")
                ?: fetchBodyOrNull("https://www.espncricinfo.com/rss/livescores.xml")
                ?: return@async emptyList<LiveMatchEvent>()
            parseCricinfoRssXml(xml)
        }
        val newsJobs = NEWS_TARGETS.map { feed ->
            async {
                val xml = fetchBodyOrNull(feed.url) ?: return@async emptyList<BreakingHeadlineItem>()
                parseBreakingNewsRssXml(xml, feed.name, feed.region, feed.tag, limit = 8)
            }
        }

        val rawMatches = espnJobs.awaitAll().flatten() + cricinfoJob.await()
        val seenMatches = HashSet<String>()
        val dedupedMatches = rawMatches
            .filter { m ->
                seenMatches.add("${m.sport}:${m.homeTeam.lowercase()}:${m.awayTeam.lowercase()}")
            }
            .sortedBy { m ->
                when (m.statusState) {
                    MatchStatusState.LIVE -> 0
                    MatchStatusState.UPCOMING -> 1
                    MatchStatusState.FINAL -> 2
                }
            }
            .take(50)

        val rawHeadlines = newsJobs.awaitAll().flatten()
        val byRegion = NewsRegionPillar.entries.associateWith { mutableListOf<BreakingHeadlineItem>() }
        val seenTitles = HashSet<String>()
        for (h in rawHeadlines) {
            val normKey = h.title.lowercase().replace(Regex("[^a-z0-9\\u0900-\\u097f]"), "").take(48)
            if (seenTitles.add(normKey)) {
                byRegion[h.regionPillar]?.add(h)
            }
        }
        val balancedHeadlines = mutableListOf<BreakingHeadlineItem>()
        var row = 0
        while (balancedHeadlines.size < 40) {
            var added = false
            for (pillar in NewsRegionPillar.entries) {
                val bucket = byRegion[pillar].orEmpty()
                if (row < bucket.size) {
                    balancedHeadlines += bucket[row]
                    added = true
                }
            }
            if (!added) break
            row += 1
        }

        if (dedupedMatches.isEmpty() && balancedHeadlines.isEmpty()) {
            throw IllegalStateException("Live sports & news feeds are temporarily unreachable.")
        }

        LiveSportsNewsSnapshot(
            matches = dedupedMatches,
            headlines = balancedHeadlines
        )
    }
}
