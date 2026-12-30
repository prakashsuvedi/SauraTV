package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.auth.AuthSession
import com.example.auth.AuthSessionManager
import com.example.auth.GoogleAuthHelper
import com.example.auth.GoogleSignInResult
import com.example.ui.components.LegalAndContentPolicyDialog
import com.example.ui.theme.LiveCrimson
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLegalDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDemoLoginForm by rememberSaveable { mutableStateOf(false) }
    var demoEmail by rememberSaveable { mutableStateOf(AuthSession.DEMO_ADMIN_EMAIL) }
    var demoPasscode by rememberSaveable { mutableStateOf(AuthSession.DEMO_ADMIN_PASSCODE) }
    var showPasscode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val autoResult = GoogleAuthHelper.attemptAutoSignIn(context)
        if (autoResult is GoogleSignInResult.Success) {
            onSignedIn()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
    ) {
        // Subtle glowing Earth horizon at bottom
        Image(
            painter = painterResource(id = R.drawable.img_vyora_splash_globe),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(640f / 296f)
                .align(Alignment.BottomCenter),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightNavy.copy(alpha = 0.92f),
                            MidnightNavy.copy(alpha = 0.86f),
                            MidnightNavy.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Responsive Brand Promotional Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.85f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SauraPitchBlack),
                border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.65f))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_sauratv_banner),
                    contentDescription = "SauraTV — One World. Endless Entertainment.",
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SauraPitchBlack),
                    contentScale = ContentScale.Fit
                )
            }

            // Primary SauraTV Logo & Headline
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SauraPitchBlack,
                    border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.75f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_sauratv_mark),
                        contentDescription = "SauraTV Emblem",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
                Column {
                    Text(
                        text = "SauraTV",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "One World. Endless Entertainment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SauraSkyCyan
                    )
                }
            }

            // Headline & 5 SauraTV Pillars
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Watch. Discover. Enjoy.",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Global Live TV, Movies, Series, YouTube creators, and open M3U8 streams—managed seamlessly in one mobile hub.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AuthPillarChip(R.drawable.ic_vyora_live_tv, "Live TV", keepOriginal = false)
                    AuthPillarChip(R.drawable.ic_vyora_movies, "Movies", keepOriginal = false)
                    AuthPillarChip(R.drawable.ic_vyora_series, "Series", keepOriginal = false)
                    AuthPillarChip(R.drawable.ic_vyora_youtube, "YouTube", keepOriginal = true)
                    AuthPillarChip(R.drawable.ic_vyora_explore, "Explore", keepOriginal = true)
                }
            }

            // S-A-U-R-A Acronym Meaning Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NavyCard.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.30f))
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VyoraAcronymTag("S", "Stream")
                    VyoraAcronymTag("A", "Access")
                    VyoraAcronymTag("U", "Universal")
                    VyoraAcronymTag("R", "Rich Cinema")
                    VyoraAcronymTag("A", "Always Free")
                }
            }

            // Sign-In Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LiveCrimson.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLoading) return@Button
                        errorMessage = null
                        isLoading = true
                        scope.launch {
                            when (val res = GoogleAuthHelper.signInWithGoogle(context)) {
                                is GoogleSignInResult.Success -> {
                                    isLoading = false
                                    onSignedIn()
                                }
                                GoogleSignInResult.Cancelled -> {
                                    isLoading = false
                                }
                                is GoogleSignInResult.Failure -> {
                                    isLoading = false
                                    errorMessage = res.message
                                }
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SauraCobaltBlue,
                        contentColor = PureWhite
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Signing in...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = PureWhite,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "G",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StreamingBlue
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        AuthSessionManager.activateGuestViewer(context)
                        onSignedIn()
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("guest_continue_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                ) {
                    Text(
                        text = "Watch Free as Guest (No Login)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (BuildConfig.DEBUG) {
                    // Test Admin Account Sandbox Card (Debug builds only — excluded from Play Store release)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = NavyCard.copy(alpha = 0.94f)
                        ),
                        border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = SauraIceBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Test Admin Account",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${AuthSession.DEMO_ADMIN_EMAIL} • ${AuthSession.DEMO_ADMIN_PASSCODE}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SauraIceBlue
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { showDemoLoginForm = !showDemoLoginForm },
                                    modifier = Modifier.testTag("toggle_test_admin_form")
                                ) {
                                    Text(
                                        text = if (showDemoLoginForm) "Hide" else "Edit",
                                        color = SauraIceBlue
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showDemoLoginForm) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = demoEmail,
                                        onValueChange = { demoEmail = it },
                                        label = { Text("Test Admin Email") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("demo_admin_email_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = PureWhite,
                                            unfocusedTextColor = PureWhite
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = demoPasscode,
                                        onValueChange = { demoPasscode = it },
                                        label = { Text("Passcode") },
                                        singleLine = true,
                                        visualTransformation = if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showPasscode = !showPasscode }) {
                                                Icon(
                                                    imageVector = if (showPasscode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "Toggle passcode visibility",
                                                    tint = SauraIceBlue
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("demo_admin_passcode_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = PureWhite,
                                            unfocusedTextColor = PureWhite
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    if (showDemoLoginForm) {
                                        val ok = AuthSessionManager.signInWithDemoCredentials(
                                            context = context,
                                            email = demoEmail,
                                            passcode = demoPasscode
                                        )
                                        if (ok) {
                                            onSignedIn()
                                        } else {
                                            errorMessage = "Invalid Test Admin credentials. Use ${AuthSession.DEMO_ADMIN_EMAIL} and ${AuthSession.DEMO_ADMIN_PASSCODE}."
                                        }
                                    } else {
                                        AuthSessionManager.activateDemoAdmin(context)
                                        onSignedIn()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("test_admin_login_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = SauraIceBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showDemoLoginForm) "Sign In with Test Admin" else "Enter Test Admin Mode",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (BuildConfig.DEBUG) {
                        "Google Sign-In syncs to Cloud • Test Admin unlocks all controls locally"
                    } else {
                        "Google Sign-In syncs Watchlist & Studio across devices • Guest Mode needs no login"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = { showLegalDialog = true },
                    modifier = Modifier.testTag("auth_legal_policy_button")
                ) {
                    Text(
                        text = "Privacy Policy & Licensed Content Info",
                        style = MaterialTheme.typography.labelMedium,
                        color = SauraIceBlue
                    )
                }
            }
        }
    }

    if (showLegalDialog) {
        LegalAndContentPolicyDialog(onDismiss = { showLegalDialog = false })
    }
}

@Composable
private fun AuthPillarChip(iconRes: Int, label: String, keepOriginal: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = PureWhite.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (keepOriginal) Color.Unspecified else PureWhite,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite
            )
        }
    }
}

@Composable
private fun VyoraAcronymTag(letter: String, meaning: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = SauraSkyCyan
        )
        Text(
            text = "– $meaning",
            style = MaterialTheme.typography.labelMedium,
            color = PureWhite
        )
    }
}
