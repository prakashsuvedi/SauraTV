package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.media3.common.C
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.player.PlayerControllerManager
import com.example.player.SharedExoPlayerFactory
import com.example.player.VideoQualityPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SauraTV", appName)
    assertEquals("SauraTV", context.getString(R.string.brand_wordmark))
    assertTrue("Play Store app title must be <= 30 chars", appName.length <= 30)
  }

  @Test
  fun `manifest disables cleartext traffic for play compliance`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val flags = context.applicationInfo.flags
    assertEquals(0, flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC)
  }

  @Test
  fun `manifest declares reminder notifications receiver and vyora watch deep link`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager
    val pkgInfo = pm.getPackageInfo(
      context.packageName,
      PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS
    )
    val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
    assertTrue(Manifest.permission.POST_NOTIFICATIONS in permissions)

    val reminderReceiver = pkgInfo.receivers?.firstOrNull {
      it.name.endsWith("LiveReminderReceiver")
    }
    assertTrue("Expected LiveReminderReceiver in manifest", reminderReceiver != null)
    assertFalse("Reminder receiver must remain unexported", reminderReceiver!!.exported)

    val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vyora://watch/in_aaj_tak")).apply {
      `package` = context.packageName
    }
    val resolved = pm.queryIntentActivities(deepLinkIntent, 0)
    assertTrue("Expected MainActivity to resolve vyora://watch deep links", resolved.isNotEmpty())
  }

  @Test
  fun `shared exoplayer factory builds tuned players with audio focus for main and shorts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val mainPlayer = SharedExoPlayerFactory.buildPlayer(context, isShorts = false)
    val shortsPlayer = SharedExoPlayerFactory.buildPlayer(context, isShorts = true)
    try {
      assertEquals(C.USAGE_MEDIA, mainPlayer.audioAttributes.usage)
      assertEquals(C.AUDIO_CONTENT_TYPE_MOVIE, mainPlayer.audioAttributes.contentType)
      assertEquals(C.USAGE_MEDIA, shortsPlayer.audioAttributes.usage)
    } finally {
      mainPlayer.release()
      shortsPlayer.release()
    }
  }

  @Test
  fun `player controller manager switches smoothly across live hls, dash, vod, radio, and youtube`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork
    assertNotNull(network)
    val caps = ShadowNetworkCapabilities.newInstance()
    shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    shadowOf(cm).setNetworkCapabilities(network, caps)

    val manager = PlayerControllerManager(context)
    try {
      assertTrue(manager.hasActiveNetwork())
      manager.connect()

      val liveHls = ChannelEntity(
        id = "live_hls",
        name = "Aaj Tak Live",
        countryCode = "in",
        countryName = "India",
        flagEmoji = "🇮🇳",
        category = "News",
        language = "Hindi",
        streamUrl = "https://example.com/aajtak/master.m3u8",
        logoUrl = "https://example.com/logo.png",
        lyngsatPageUrl = "https://example.com",
        sourceType = ContentSourceType.LIVE_TV.name
      )
      val liveDash = liveHls.copy(
        id = "live_dash",
        name = "BBC Arabic DASH",
        streamUrl = "https://vs-cmaf-pushb-ww-live.akamaized.net/x=4/i=urn:bbc:pips:service:bbc_arabic_tv/pc_hd_abr_v2.mpd"
      )
      val vodMovie = liveHls.copy(
        id = "vod_movie",
        name = "Earth 4K",
        category = "Documentary",
        streamUrl = "https://archive.org/download/earth/earth.mp4",
        sourceType = ContentSourceType.VOD.name
      )
      val radioStation = liveHls.copy(
        id = "radio_fm",
        name = "Bollywood FM",
        category = "Music",
        streamUrl = "https://stream.zeno.fm/6n6ewddtad0uv",
        sourceType = ContentSourceType.RADIO_FM.name
      )
      val youtubeTitle = liveHls.copy(
        id = "yt_movie",
        name = "Pashupati Prasad",
        category = "Movies",
        streamUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        sourceType = ContentSourceType.YOUTUBE.name
      )

      manager.playChannel(liveHls, lowLatency = true)
      assertEquals("live_hls", manager.state.value.activeChannel?.id)
      assertNull(manager.state.value.errorMessage)
      assertFalse(manager.state.value.isOffline)

      manager.playChannel(liveDash, lowLatency = false)
      assertEquals("live_dash", manager.state.value.activeChannel?.id)
      assertNull(manager.state.value.errorMessage)

      manager.setPlaybackSpeed(1.5f)
      manager.selectVideoQuality(VideoQualityPreset.HD_720)
      manager.playChannel(vodMovie, resumePositionMs = 45_000L)
      assertEquals("vod_movie", manager.state.value.activeChannel?.id)
      assertEquals(1.5f, manager.state.value.playbackSpeed, 0.01f)
      assertEquals(VideoQualityPreset.HD_720, manager.state.value.selectedVideoQuality)

      manager.playChannel(radioStation)
      assertEquals("radio_fm", manager.state.value.activeChannel?.id)
      assertNull(manager.state.value.errorMessage)

      manager.playChannel(youtubeTitle)
      assertEquals("yt_movie", manager.state.value.activeChannel?.id)
      assertTrue(manager.state.value.isPlaying)
      assertFalse(manager.state.value.isBuffering)
      assertNull(manager.state.value.errorMessage)

      manager.stopPlayback()
      assertNull(manager.state.value.activeChannel)
      assertFalse(manager.state.value.isPlaying)
    } finally {
      manager.disconnect()
    }
  }
}
