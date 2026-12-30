package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraIceBlue
import com.example.ui.theme.SauraPitchBlack
import com.example.ui.theme.SauraSkyCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun VyoraLauncherSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beamProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.62f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringPulse = remember { Animatable(0.4f) }
    val ringAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(22f) }
    val sweepWidthFraction = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            beamProgress.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(220)
        launch {
            ringAlpha.snapTo(0.85f)
            launch { ringPulse.animateTo(2.1f, tween(durationMillis = 850, easing = FastOutSlowInEasing)) }
            ringAlpha.animateTo(0f, tween(durationMillis = 850, easing = LinearEasing))
        }
        delay(200)
        launch {
            wordmarkAlpha.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
        launch {
            wordmarkOffsetY.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120)
            sweepWidthFraction.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        delay(240)
        taglineAlpha.animateTo(1f, tween(durationMillis = 360))
        delay(560)
        onFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SauraPitchBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("vyora_launcher_splash")
    ) {
        val isCompact = maxWidth < 380.dp || maxHeight < 660.dp
        val emblemSize = if (isCompact) 92.dp else 112.dp
        val wordmarkHeight = if (isCompact) 64.dp else 76.dp

        // Bottom Glowing Earth Horizon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(640f / 296f)
                .align(Alignment.BottomCenter)
                .alpha(0.88f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vyora_splash_globe),
                contentDescription = "SauraTV Connected World Horizon",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SauraPitchBlack,
                                SauraPitchBlack.copy(alpha = 0.45f),
                                Color.Transparent,
                                MidnightNavy.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }

        // Optical Cobalt Blue & Sky Cyan Rays
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.40f
            val progress = beamProgress.value

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SauraCobaltBlue.copy(alpha = 0.30f * progress),
                        SauraSkyCyan.copy(alpha = 0.14f * progress),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.56f
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.56f
            )

            val rayColors = listOf(SauraCobaltBlue, SauraSkyCyan, SauraIceBlue)
            val startOffsets = listOf(
                Offset(0f, cy - 180.dp.toPx()),
                Offset(size.width, cy - 140.dp.toPx()),
                Offset(cx, size.height * 0.78f)
            )
            rayColors.forEachIndexed { idx, color ->
                val start = startOffsets[idx]
                val curX = start.x + (cx - start.x) * progress
                val curY = start.y + (cy - start.y) * progress
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, color.copy(alpha = 0.48f * (1f - progress * 0.4f))),
                        start = start,
                        end = Offset(curX, curY)
                    ),
                    start = start,
                    end = Offset(curX, curY),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            if (ringAlpha.value > 0f) {
                drawCircle(
                    color = SauraSkyCyan.copy(alpha = ringAlpha.value * 0.65f),
                    radius = 58.dp.toPx() * ringPulse.value,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Centered Emblem, Wordmark & Tagline
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-36).dp)
                .padding(horizontal = 24.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(emblemSize)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
                shape = RoundedCornerShape(26.dp),
                color = SauraPitchBlack,
                border = BorderStroke(1.5.dp, SauraCobaltBlue.copy(alpha = 0.8f)),
                shadowElevation = 20.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_sauratv_mark),
                    contentDescription = "SauraTV Emblem",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Image(
                painter = painterResource(id = R.drawable.logo_sauratv_wordmark),
                contentDescription = "SauraTV",
                modifier = Modifier
                    .offset { IntOffset(0, wordmarkOffsetY.value.roundToInt()) }
                    .alpha(wordmarkAlpha.value)
                    .height(wordmarkHeight)
                    .aspectRatio(960f / 380f),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width((164f * sweepWidthFraction.value).dp.coerceAtLeast(1.dp))
                    .height(3.dp)
                    .alpha(wordmarkAlpha.value)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, SauraCobaltBlue, SauraSkyCyan, Color.Transparent)
                        ),
                        shape = RoundedCornerShape(50)
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "One World. Endless Entertainment.",
                style = MaterialTheme.typography.bodyMedium,
                color = SauraIceBlue,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(taglineAlpha.value)
            )
        }

        // Bottom Loading Ring over Earth Horizon
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .alpha(taglineAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = SauraSkyCyan,
                trackColor = PureWhite.copy(alpha = 0.14f)
            )
            Text(
                text = "WATCH  •  DISCOVER  •  ENJOY",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun PrismLauncherSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) = VyoraLauncherSplash(onFinished = onFinished, modifier = modifier)
