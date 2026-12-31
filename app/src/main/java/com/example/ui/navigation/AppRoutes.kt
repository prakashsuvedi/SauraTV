package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object ShortsRoute

@Serializable
object GuideRoute

@Serializable
object SearchRoute

@Serializable
object StudioRoute

@Serializable
object FavoritesRoute

@Serializable
object ReviewsRoute

@Serializable
object StudyGroupsRoute

@Serializable
object SportsNewsRoute

@Serializable
object SettingsRoute

@Serializable
data class PlayerRoute(val channelId: String)
