package com.example.blackhook.ui.navigation

import com.example.blackhook.data.model.AppInfo

sealed class NavRoute(val route: String) {

    object Home : NavRoute("home")

    object Details : NavRoute("details")
}
