package com.example.blackhook.ui.navigation

import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.blackhook.data.model.SignatureRepository
import com.example.blackhook.data.model.XPrefsRepository
import com.example.blackhook.data.utils.Logger
import com.example.blackhook.ui.detail.AppSignatureDetailsScreen
import com.example.blackhook.ui.home.HomeScreen
import com.example.blackhook.viewmodel.AppViewModel


@SuppressLint("ViewModelConstructorInComposable")
@Composable
fun AppNavGraph() {
    val TAG = "AppNavGraph"

    val sharedViewModel: AppViewModel = hiltViewModel()
    val navController = rememberNavController()

    Logger.info(TAG, "Inside AppNavGraph")

    NavHost(
        navController = navController,
        startDestination = NavRoute.Home.route
    ) {

        composable(NavRoute.Home.route) {
            HomeScreen(
                sharedViewModel,
                onAppClick = {
                    navController.navigate(
                        NavRoute.Details.route
                    )
                }, navController
            )
        }

        composable(NavRoute.Details.route) { backStackEntry ->

            LaunchedEffect(Unit) {
                sharedViewModel.loadAppDetails(sharedViewModel.selectedApp!!)
            }
            val state by sharedViewModel.uiState.collectAsState()

            AppSignatureDetailsScreen(
                state = state,
                onSaveOriginal = { sharedViewModel.saveOriginalSignature() },
                onApplyHook = { sharedViewModel.applyHook() },
                onRemoveHook = { sharedViewModel.removeHook() },
                navController = navController,
                onRemoveOriginal = { sharedViewModel.removeOriginalSignature() },
            )
        }
    }
}
