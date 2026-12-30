package com.example.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthSession {
    val uid: String
    val email: String
    val isEmailVerified: Boolean
    val isDemoMode: Boolean
    val isGuest: Boolean
    val bypassCloudSync: Boolean get() = isDemoMode || isGuest

    data class GoogleUser(
        override val uid: String,
        override val email: String,
        override val isEmailVerified: Boolean
    ) : AuthSession {
        override val isDemoMode: Boolean = false
        override val isGuest: Boolean = false
    }

    data class GuestViewer(
        override val uid: String = GUEST_VIEWER_UID,
        override val email: String = GUEST_VIEWER_LABEL
    ) : AuthSession {
        override val isEmailVerified: Boolean = false
        override val isDemoMode: Boolean = false
        override val isGuest: Boolean = true
    }

    data class DemoAdmin(
        override val uid: String = DEMO_ADMIN_UID,
        override val email: String = DEMO_ADMIN_EMAIL
    ) : AuthSession {
        override val isEmailVerified: Boolean = true
        override val isDemoMode: Boolean = true
        override val isGuest: Boolean = false
    }

    companion object {
        const val DEMO_ADMIN_UID = "demo_admin_prismtv"
        const val DEMO_ADMIN_EMAIL = "admin@prismtv.test"
        const val DEMO_ADMIN_PASSCODE = "PRISM2026"
        const val GUEST_VIEWER_UID = "guest_viewer_vyora"
        const val GUEST_VIEWER_LABEL = "Guest Viewer"
    }
}

object AuthSessionManager {
    private const val PREFS_NAME = "prismtv_demo_session"
    private const val KEY_DEMO_ACTIVE = "demo_admin_active"
    private const val KEY_GUEST_BROWSE_ACTIVE = "guest_browse_active"

    private val _demoAdminActive = MutableStateFlow(false)
    val demoAdminActive: StateFlow<Boolean> = _demoAdminActive.asStateFlow()

    private val _guestBrowseActive = MutableStateFlow(true)
    val guestBrowseActive: StateFlow<Boolean> = _guestBrowseActive.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _demoAdminActive.value = prefs.getBoolean(KEY_DEMO_ACTIVE, false)
        // Default to true on first launch so viewers can start watching in under 15 seconds with zero login wall.
        _guestBrowseActive.value = prefs.getBoolean(KEY_GUEST_BROWSE_ACTIVE, true)
    }

    fun signInWithDemoCredentials(
        context: Context,
        email: String,
        passcode: String
    ): Boolean {
        val emailOk = email.trim().equals(AuthSession.DEMO_ADMIN_EMAIL, ignoreCase = true)
        val passOk = passcode.trim() == AuthSession.DEMO_ADMIN_PASSCODE
        if (!emailOk || !passOk) return false
        activateDemoAdmin(context)
        return true
    }

    fun activateDemoAdmin(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEMO_ACTIVE, true)
            .putBoolean(KEY_GUEST_BROWSE_ACTIVE, false)
            .apply()
        _demoAdminActive.value = true
        _guestBrowseActive.value = false
    }

    fun activateGuestViewer(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEMO_ACTIVE, false)
            .putBoolean(KEY_GUEST_BROWSE_ACTIVE, true)
            .apply()
        _demoAdminActive.value = false
        _guestBrowseActive.value = true
    }

    fun openExplicitSignInPrompt(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEMO_ACTIVE, false)
            .putBoolean(KEY_GUEST_BROWSE_ACTIVE, false)
            .apply()
        _demoAdminActive.value = false
        _guestBrowseActive.value = false
    }

    fun clearDemoAdmin(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEMO_ACTIVE, false)
            .apply()
        _demoAdminActive.value = false
    }
}
