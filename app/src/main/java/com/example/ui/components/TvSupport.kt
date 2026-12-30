package com.example.ui.components

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adaptive Android TV / STB helpers for single-APK support across phones, tablets,
 * and 10-foot D-pad living-room devices.
 */
object TvDeviceProfile {
    fun isTelevision(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }

    fun isLowRam(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return am?.isLowRamDevice == true
    }
}

@Composable
fun rememberIsTelevision(): Boolean {
    val context = LocalContext.current
    return remember(context) { TvDeviceProfile.isTelevision(context) }
}

@Composable
fun rememberIsLowRamDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) { TvDeviceProfile.isLowRam(context) }
}

/**
 * Adds visible high-contrast D-pad focus borders and subtle scale lift on TV/STB remotes.
 * Automatically skips heavy scale animations on low-RAM devices.
 */
fun Modifier.tvFocusHighlight(
    cornerRadius: Dp = 14.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 2.5.dp
): Modifier = composed {
    val context = LocalContext.current
    val lowRam = remember(context) { TvDeviceProfile.isLowRam(context) }
    val resolvedColor = borderColor ?: MaterialTheme.colorScheme.primary
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !lowRam) 1.035f else 1f,
        animationSpec = tween(durationMillis = if (lowRam) 0 else 130),
        label = "tv_focus_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused }
        .then(
            if (isFocused) {
                Modifier.border(
                    width = borderWidth,
                    color = resolvedColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
            } else {
                Modifier
            }
        )
        .focusable()
}
