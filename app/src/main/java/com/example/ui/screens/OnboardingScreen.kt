package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GenreCatalog
import com.example.ui.components.BrandLogoMark
import com.example.ui.theme.DeepCosmos
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NavyCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraIceBlue
import com.example.ui.theme.SauraPitchBlack
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.StreamingBlue
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val badge: String,
    val imageRes: Int,
    val showAcronymCard: Boolean = false,
    val showGenrePicker: Boolean = false
)

@Composable
fun OnboardingScreen(
    selectedGenres: List<String> = emptyList(),
    onToggleGenre: (String) -> Unit = {},
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = listOf(
        OnboardingPage(
            title = "One World. Endless Entertainment.",
            subtitle = "Stream Live TV, Movies, Series, YouTube creators, and open M3U8 feeds in one seamless mobile theater.",
            badge = "SAURATV VISION",
            imageRes = R.drawable.logo_sauratv_banner,
            showAcronymCard = true
        ),
        OnboardingPage(
            title = "Personalize Your Genres",
            subtitle = "Pick favorite genres for tailored Movies, Documentaries, and YouTube rails — change anytime in VOD or Settings.",
            badge = "FOR YOU FEED",
            imageRes = R.drawable.img_cinema_hero,
            showGenrePicker = true
        ),
        OnboardingPage(
            title = "Chromecast, PiP & Multi-Audio",
            subtitle = "Cast streams to any TV, multitask in Picture-in-Picture, and switch live audio tracks or captions effortlessly.",
            badge = "THEATER PLAYBACK",
            imageRes = R.drawable.img_onboarding_cast_pip
        ),
        OnboardingPage(
            title = "Verified HD Stream Catalog",
            subtitle = "Zero-storage aggregation from Archive.org, GitHub M3U8, and verified Live TV sources, with family 4-digit PIN safety.",
            badge = "OPEN ENTERTAINMENT",
            imageRes = R.drawable.img_vyora_splash_globe
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MidnightNavy, DeepCosmos, MidnightNavy)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val compact = maxHeight < 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogoMark(
                    subtitle = "WATCH • DISCOVER • ENJOY",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onFinishOnboarding,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip", color = SauraIceBlue)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIdx ->
                val page = pages[pageIdx]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (pageIdx == 0) 2.55f else 16f / 10f)
                            .heightIn(min = 132.dp, max = if (compact) 184.dp else 220.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.55f))
                    ) {
                        Image(
                            painter = painterResource(id = page.imageRes),
                            contentDescription = page.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (pageIdx == 0) SauraPitchBlack else Color.Transparent),
                            contentScale = if (pageIdx == 0) ContentScale.Fit else ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SauraCobaltBlue.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = page.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SauraSkyCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark,
                        textAlign = TextAlign.Center
                    )

                    if (page.showGenrePicker) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = NavyCard.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (selectedGenres.isEmpty()) {
                                        "Pick favorite genres or Skip anytime"
                                    } else {
                                        "${selectedGenres.size} genres selected for your For You feed"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SauraIceBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    GenreCatalog.personalizationGenres.forEach { genre ->
                                        val isSelected = selectedGenres.any { it.equals(genre, ignoreCase = true) }
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onToggleGenre(genre) },
                                            label = { Text(genre) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SauraCobaltBlue,
                                                selectedLabelColor = PureWhite
                                            ),
                                            modifier = Modifier.testTag("onboarding_genre_${genre.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (page.showAcronymCard) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = NavyCard.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "S" to "Stream",
                                    "A" to "Access",
                                    "U" to "Universal",
                                    "R" to "Rich Cinema",
                                    "A" to "Always Free"
                                ).forEach { (letter, word) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SauraSkyCyan
                                        )
                                        Text(
                                            text = "– $word",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (selected) 26.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (selected) SauraCobaltBlue else Color(0xFF334155))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val isLast = pagerState.currentPage == pages.lastIndex
            Button(
                onClick = {
                    if (isLast) {
                        onFinishOnboarding()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("onboarding_next_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SauraCobaltBlue,
                    contentColor = PureWhite
                )
            ) {
                Text(
                    text = if (isLast) "Enter SauraTV" else "Next",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
