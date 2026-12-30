package com.example.ui.components

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.monetization.VodPreRollRequest
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
fun AdFreeStatusPill(
    remainingMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = VerifiedEmerald.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.55f)),
        modifier = modifier.testTag("ad_free_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = "Ad-Free Pass Active",
                tint = VerifiedEmerald,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "AD-FREE • ${remainingMinutes}m",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = VerifiedEmerald,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NativeAdFeedCard(
    nativeAd: NativeAd?,
    isAdFreePassActive: Boolean,
    modifier: Modifier = Modifier
) {
    val visible = nativeAd != null && !isAdFreePassActive
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.toArgb()
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f).toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary.toArgb()
    val titleColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val badgeBgColor = WarningAmber.copy(alpha = 0.2f).toArgb()
    val badgeTextColor = WarningAmber.toArgb()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        if (nativeAd != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("native_ad_feed_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                androidx.compose.runtime.key(surfaceColor, primaryColor, titleColor) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    factory = { ctx ->
                        val density = ctx.resources.displayMetrics.density
                        fun dp(v: Int): Int = (v * density).toInt()

                        val adView = NativeAdView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }

                        val root = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }

                        // Header row: Badge + Icon + Headline/Advertiser
                        val headerRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }

                        val iconView = ImageView(ctx).apply {
                            id = View.generateViewId()
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                                marginEnd = dp(10)
                            }
                            background = GradientDrawable().apply {
                                setColor(surfaceColor)
                                cornerRadius = dp(10).toFloat()
                                setStroke(dp(1), borderColor)
                            }
                            clipToOutline = true
                        }

                        val titleColumn = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        }

                        val badgeRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                bottomMargin = dp(3)
                            }
                        }

                        val adBadge = TextView(ctx).apply {
                            text = "AD • SPONSORED"
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(badgeTextColor)
                            setPadding(dp(7), dp(2), dp(7), dp(2))
                            background = GradientDrawable().apply {
                                setColor(badgeBgColor)
                                cornerRadius = dp(50).toFloat()
                            }
                        }

                        val advertiserView = TextView(ctx).apply {
                            id = View.generateViewId()
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                            setTextColor(bodyColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            setPadding(dp(8), 0, 0, 0)
                        }

                        badgeRow.addView(adBadge)
                        badgeRow.addView(advertiserView)

                        val headlineView = TextView(ctx).apply {
                            id = View.generateViewId()
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(titleColor)
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                        }

                        titleColumn.addView(badgeRow)
                        titleColumn.addView(headlineView)
                        headerRow.addView(iconView)
                        headerRow.addView(titleColumn)

                        val mediaView = MediaView(ctx).apply {
                            id = View.generateViewId()
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(164)
                            ).apply {
                                topMargin = dp(10)
                                bottomMargin = dp(8)
                            }
                        }

                        val bodyView = TextView(ctx).apply {
                            id = View.generateViewId()
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            setTextColor(bodyColor)
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                bottomMargin = dp(10)
                            }
                        }

                        val ctaButton = Button(ctx).apply {
                            id = View.generateViewId()
                            isAllCaps = false
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onPrimaryColor)
                            backgroundTintList = ColorStateList.valueOf(primaryColor)
                            minHeight = dp(48)
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(48)
                            )
                        }

                        root.addView(headerRow)
                        root.addView(mediaView)
                        root.addView(bodyView)
                        root.addView(ctaButton)
                        adView.addView(root)

                        adView.iconView = iconView
                        adView.advertiserView = advertiserView
                        adView.headlineView = headlineView
                        adView.mediaView = mediaView
                        adView.bodyView = bodyView
                        adView.callToActionView = ctaButton
                        adView
                    },
                    update = { adView ->
                        (adView.headlineView as? TextView)?.text = nativeAd.headline.orEmpty()
                        val bodyTv = adView.bodyView as? TextView
                        if (!nativeAd.body.isNullOrBlank()) {
                            bodyTv?.visibility = View.VISIBLE
                            bodyTv?.text = nativeAd.body
                        } else {
                            bodyTv?.visibility = View.GONE
                        }
                        val advTv = adView.advertiserView as? TextView
                        if (!nativeAd.advertiser.isNullOrBlank()) {
                            advTv?.visibility = View.VISIBLE
                            advTv?.text = nativeAd.advertiser
                        } else {
                            advTv?.visibility = View.GONE
                        }
                        val ctaBtn = adView.callToActionView as? Button
                        if (!nativeAd.callToAction.isNullOrBlank()) {
                            ctaBtn?.visibility = View.VISIBLE
                            ctaBtn?.text = nativeAd.callToAction
                        } else {
                            ctaBtn?.visibility = View.GONE
                        }
                        val iconImg = adView.iconView as? ImageView
                        val iconDrawable = nativeAd.icon?.drawable
                        if (iconDrawable != null) {
                            iconImg?.visibility = View.VISIBLE
                            iconImg?.setImageDrawable(iconDrawable)
                        } else {
                            iconImg?.visibility = View.GONE
                        }
                        adView.mediaView?.mediaContent = nativeAd.mediaContent
                        adView.setNativeAd(nativeAd)
                    }
                )
                }
            }
        }
    }
}

@Composable
fun VodPreRollGateDialog(
    request: VodPreRollRequest,
    isInterstitialReady: Boolean,
    isRewardedReady: Boolean,
    onUnlockAdFree: () -> Unit,
    onProceedPreRoll: () -> Unit,
    onSkipDirectly: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.vod_preroll_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ready to play \"${request.channel.name}\". SauraTV stays 100% free via viewer-friendly ads.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VerifiedEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = stringResource(R.string.vod_preroll_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = VerifiedEmerald,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isRewardedReady) {
                    Button(
                        onClick = onUnlockAdFree,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_ad_free_pass_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VerifiedEmerald,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.unlock_ad_free_cta),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Button(
                    onClick = if (isInterstitialReady) onProceedPreRoll else onSkipDirectly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("watch_short_preroll_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isInterstitialReady) {
                            stringResource(R.string.continue_with_preroll_cta)
                        } else {
                            "Start Stream Now"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun OnNowLiveHighlightStrip(
    highlights: List<ChannelWithPrograms>,
    reminderIds: Set<String>,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleReminder: (String) -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (highlights.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "On Now & Tonight on Live TV",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to tune live or set reminders for upcoming broadcasts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onOpenGuide,
                modifier = Modifier.testTag("open_live_guide_from_highlights")
            ) {
                Text(
                    text = "Full Guide",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(highlights, key = { "on_now_${it.channel.id}" }) { item ->
                val ch = item.channel
                val restricted = isChannelRestricted(ch)
                val reminded = ch.id in reminderIds
                val nowTitle = item.currentProgram?.title ?: "${ch.category} Live Broadcast"
                val nextTitle = item.nextProgram?.title ?: "24/7 Live Feed"

                Card(
                    modifier = Modifier
                        .width(268.dp)
                        .clickable { onWatchChannel(ch) }
                        .testTag("on_now_card_${ch.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = BorderStroke(
                        0.75.dp,
                        if (reminded) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChannelLogoBadge(
                                logoUrl = ch.logoUrl,
                                channelName = ch.name,
                                size = 42.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = LiveCrimson.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "ON NOW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiveCrimson,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${ch.flagEmoji} ${ch.language}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onToggleReminder(ch.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reminder_toggle_${ch.id}")
                            ) {
                                Icon(
                                    imageVector = if (reminded) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                    contentDescription = if (reminded) "Remove show reminder" else "Set show reminder",
                                    tint = if (reminded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = nowTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Up Next: $nextTitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ch.qualityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (restricted) Icons.Default.Lock else Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (restricted) "PIN" else "Tune Live",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
