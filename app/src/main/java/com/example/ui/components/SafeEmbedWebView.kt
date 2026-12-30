package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraIceBlue
import com.example.ui.theme.SauraPitchBlack
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.StreamingBlue
import com.example.util.DeviceEnvironment
import java.io.File

private const val MOBILE_WEBVIEW_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

private fun supportsHardwareRenderNode(): Boolean {
    if (DeviceEnvironment.isEmulator()) return false
    val driDir = File("/dev/dri")
    return runCatching { driDir.exists() && (driDir.listFiles()?.isNotEmpty() == true) }.getOrDefault(false)
}

private fun escapeHtmlAttr(value: String): String =
    value.replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

private fun loadEmbedContent(webView: WebView, embedUrl: String, allowAutoplay: Boolean) {
    val cleanUrl = embedUrl.trim()
    val lower = cleanUrl.lowercase()
    when {
        lower.contains("youtube-nocookie.com/embed/") || lower.contains("youtube.com/embed/") -> {
            val resolvedUrl = if (allowAutoplay) {
                if (cleanUrl.contains("autoplay=", true)) cleanUrl else "$cleanUrl&autoplay=1"
            } else {
                cleanUrl.replace("autoplay=1", "autoplay=0")
            }
            val safeSrc = escapeHtmlAttr(resolvedUrl)
            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
                  <style>
                    html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #080B24; overflow: hidden; }
                    iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; }
                  </style>
                </head>
                <body>
                  <iframe
                    src="$safeSrc"
                    referrerpolicy="strict-origin-when-cross-origin"
                    allow="autoplay; accelerometer; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                    allowfullscreen>
                  </iframe>
                </body>
                </html>
            """.trimIndent()
            webView.loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "utf-8", null)
        }
        lower.contains("tiktok.com/embed") -> {
            val safeSrc = escapeHtmlAttr(cleanUrl)
            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
                  <style>
                    html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #080B24; overflow: hidden; }
                    iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; }
                  </style>
                </head>
                <body>
                  <iframe
                    src="$safeSrc"
                    allow="encrypted-media; fullscreen; picture-in-picture"
                    allowfullscreen>
                  </iframe>
                </body>
                </html>
            """.trimIndent()
            webView.loadDataWithBaseURL("https://www.tiktok.com", html, "text/html", "utf-8", null)
        }
        else -> {
            webView.loadUrl(cleanUrl)
        }
    }
    webView.tag = cleanUrl
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SafeEmbedWebView(
    embedUrl: String,
    externalUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hwSupported = remember { supportsHardwareRenderNode() }
    var forceSoftwareLayer by remember { mutableStateOf(!hwSupported) }
    var userRequestedEmbed by remember(embedUrl) { mutableStateOf(hwSupported) }
    var initiatedByUserTap by remember(embedUrl) { mutableStateOf(false) }
    var rendererCrashed by remember(embedUrl) { mutableStateOf(false) }
    var loadError by remember(embedUrl) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(embedUrl) { mutableIntStateOf(0) }

    val isExternalPortal = remember(embedUrl, externalUrl) {
        com.example.player.StreamUrlUtils.isLivePortalUrl(embedUrl) ||
            com.example.player.StreamUrlUtils.isLivePortalUrl(externalUrl)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
    ) {
        if (isExternalPortal) {
            Image(
                painter = painterResource(id = R.drawable.img_banner_live_sports),
                contentDescription = "Official Partner Broadcast Portal",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MidnightNavy.copy(alpha = 0.65f),
                                MidnightNavy.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SauraCobaltBlue.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "OFFICIAL PARTNER PORTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = SauraIceBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Watch on Official Rights-Holder Website",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "This portal requires viewing and sign-in directly on the broadcaster's official site.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SauraCobaltBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Official Portal", fontWeight = FontWeight.Bold)
                }
            }
        } else if (!userRequestedEmbed && !rendererCrashed && loadError == null) {
            // On GPU-less / software-only devices, show a crisp SauraTV native stage first so
            // Chromium's MSE/WebGL video renderer is never spun up unsolicited.
            Image(
                painter = painterResource(id = R.drawable.logo_sauratv_banner),
                contentDescription = "SauraTV Web Video Preview",
                modifier = Modifier
                    .fillMaxSize()
                    .background(SauraPitchBlack),
                contentScale = ContentScale.Fit
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                SauraPitchBlack.copy(alpha = 0.55f),
                                MidnightNavy.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SauraCobaltBlue.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "WEB VIDEO READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = SauraSkyCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Stream Ready for Safe Playback",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            initiatedByUserTap = true
                            userRequestedEmbed = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SauraCobaltBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watch in App", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                            }
                        },
                        border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("Open Browser", color = Color.White)
                    }
                }
            }
        } else if (rendererCrashed || loadError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = SauraSkyCyan,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = if (rendererCrashed) "Web Player Switched to Safe Mode" else "Unable to Load Web Embed",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = loadError ?: "The embedded web video engine reset. Open in the native app or tap Reload.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SauraIceBlue,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            forceSoftwareLayer = true
                            rendererCrashed = false
                            loadError = null
                            reloadNonce++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SauraCobaltBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reload", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Link", color = Color.White)
                    }
                }
            }
        } else {
            key(embedUrl, forceSoftwareLayer, reloadNonce) {
                var webViewRef by remember { mutableStateOf<WebView?>(null) }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, webViewRef) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                            Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(AndroidColor.parseColor("#080B24"))
                            keepScreenOn = true
                            setLayerType(
                                if (forceSoftwareLayer) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE,
                                null
                            )
                            runCatching {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            }
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = !initiatedByUserTap
                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.setSupportZoom(false)
                            settings.builtInZoomControls = false
                            settings.setSupportMultipleWindows(false)
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.userAgentString = MOBILE_WEBVIEW_UA
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = false

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        loadError = error?.description?.toString()
                                            ?: "Check your internet connection and tap Reload."
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    forceSoftwareLayer = true
                                    rendererCrashed = true
                                    runCatching {
                                        view?.stopLoading()
                                        (view?.parent as? ViewGroup)?.removeView(view)
                                        view?.destroy()
                                    }
                                    webViewRef = null
                                    return true
                                }
                            }
                            loadEmbedContent(this, embedUrl, initiatedByUserTap)
                        }.also { webViewRef = it }
                    },
                    update = { view ->
                        view.keepScreenOn = !rendererCrashed && loadError == null
                        val cleanUrl = embedUrl.trim()
                        if (view.tag != cleanUrl) {
                            loadEmbedContent(view, cleanUrl, initiatedByUserTap)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MidnightNavy)
                )
                DisposableEffect(embedUrl, forceSoftwareLayer, reloadNonce) {
                    onDispose {
                        runCatching {
                            webViewRef?.stopLoading()
                            webViewRef?.loadUrl("about:blank")
                            webViewRef?.clearHistory()
                            webViewRef?.removeAllViews()
                            webViewRef?.onPause()
                            webViewRef?.destroy()
                        }
                        webViewRef = null
                    }
                }
            }
        }
    }
}
