package com.example

import com.example.data.model.ChannelWithPrograms
import com.example.data.model.MatchStatusState
import com.example.data.model.NewsRegionPillar
import com.example.data.model.SportKind
import com.example.data.network.LiveSportsAndNewsService
import com.example.data.network.LyngsatSeedCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveSportsAndNewsServiceTest {

    @Test
    fun `parses espn scoreboard json and cricinfo rss cleanly`() {
        val sampleJson = """
            {
              "events": [
                {
                  "id": "e100",
                  "name": "Arsenal vs Liverpool",
                  "date": "2026-12-31T15:00:00Z",
                  "status": { "type": { "state": "in", "shortDetail": "72'" } },
                  "competitions": [
                    {
                      "competitors": [
                        { "homeAway": "home", "score": "2", "team": { "shortDisplayName": "Arsenal", "abbreviation": "ARS" } },
                        { "homeAway": "away", "score": "1", "team": { "shortDisplayName": "Liverpool", "abbreviation": "LIV" } }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val football = LiveSportsAndNewsService.parseEspnScoreboardJson(
            rawJson = sampleJson,
            sport = SportKind.FOOTBALL,
            defaultLeague = "Premier League",
            defaultRegion = NewsRegionPillar.WEST
        )
        assertEquals(1, football.size)
        assertEquals(MatchStatusState.LIVE, football[0].statusState)
        assertEquals("2", football[0].homeScore)
        assertEquals("1", football[0].awayScore)

        val cricRss = """
            <rss><channel><item>
              <title>Nepal 178/6 * v India 175/9</title>
              <description>Nepal need 12 runs in 8 balls</description>
              <link>https://www.espncricinfo.com/match/99</link>
              <pubDate>Thu, 31 Dec 2026 11:00:00 GMT</pubDate>
            </item></channel></rss>
        """.trimIndent()

        val cricket = LiveSportsAndNewsService.parseCricinfoRssXml(cricRss)
        assertEquals(1, cricket.size)
        assertEquals(SportKind.CRICKET, cricket[0].sport)
        assertEquals(MatchStatusState.LIVE, cricket[0].statusState)
        assertEquals(NewsRegionPillar.NEPAL, cricket[0].regionPillar)
    }

    @Test
    fun `parses breaking news rss stripping html and resolves matching live tv channel`() {
        val newsRss = """
            <rss><channel><item>
              <title><![CDATA[Kathmandu hosts regional clean energy summit]]></title>
              <description><![CDATA[<p>Leaders meet in <strong>Kathmandu</strong> today.</p>]]></description>
              <link>https://english.onlinekhabar.com/energy-summit</link>
              <pubDate>Thu, 31 Dec 2026 10:00:00 GMT</pubDate>
            </item></channel></rss>
        """.trimIndent()

        val items = LiveSportsAndNewsService.parseBreakingNewsRssXml(
            rawXml = newsRss,
            sourceName = "OnlineKhabar Nepal",
            region = NewsRegionPillar.NEPAL,
            categoryTag = "Nepal",
            limit = 5
        )
        assertEquals(1, items.size)
        assertEquals("Leaders meet in Kathmandu today.", items[0].summary)
        assertEquals(NewsRegionPillar.NEPAL, items[0].regionPillar)

        val seedCatalog = LyngsatSeedCatalog.initialChannels().map { ChannelWithPrograms(it, null, null) }
        val resolvedNews = LiveSportsAndNewsService.resolveChannelForSportOrNews(
            query = "aaj tak ndtv news india",
            regionHint = NewsRegionPillar.INDIA,
            catalog = seedCatalog,
            isNews = true
        )
        assertNotNull(resolvedNews)
        assertTrue(resolvedNews!!.channel.streamUrl.startsWith("https://"))
    }
}
