package com.example.blackhook.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.blackhook.data.model.AppStatus
import com.example.blackhook.data.utils.Logger
import com.example.blackhook.viewmodel.AppViewModel

const val TAG = "HomeScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onAppClick: () -> Unit,
    navController: NavController
) {

    LaunchedEffect(Unit) { viewModel.loadApps() }

    val isLoading by viewModel.isLoading.collectAsState()
    val apps by viewModel.filteredList.collectAsState()
    val searchText by viewModel.searchText.collectAsState()
    var showFilterDialog by remember { mutableStateOf(false) }


    Logger.info(TAG, "Inside HomeScreen")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Signature Hook") },
                actions = {
                    IconButton(onClick = {showFilterDialog  = true}) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "filter",
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {

            if (showFilterDialog) {

                AppStatusFilterDialog(
                    selected = viewModel.selectedFilters.collectAsState().value,
                    onStatusToggle = { viewModel.toggleFilter(it) },
                    onDismiss = { showFilterDialog = false })
            }
            OutlinedTextField(
                value = searchText,
                onValueChange = viewModel::updateSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                label = { Text("Search apps…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
            )
            LazyColumn {
                Logger.info(TAG, "Inside if Block")
                if (isLoading) {
                    items(10) {
                        AppListItemShimmer()
                    }
                } else {
                    Logger.info(TAG, "Inside Else Block")
                    items(apps.size) { index ->
                        AppListItem(
                            appInfo = apps[index],
                            onClick = {
                                viewModel.selectedApp = apps[index]
                                onAppClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppListItemShimmer() {
    val shimmerBrush = ShimmerEffect()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(shimmerBrush)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .height(16.dp)
                    .fillMaxWidth(0.5f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerBrush)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .height(14.dp)
                    .fillMaxWidth(0.3f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerBrush)
            )
        }
    }
}

@Composable
fun AppStatusFilterDialog(
    selected: Set<AppStatus>,
    onStatusToggle: (AppStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter by Status") },
        text = {
            Column {

                AppStatus.values().forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Checkbox(
                            checked = selected.contains(status),
                            onCheckedChange = { onStatusToggle(status) }
                        )

                        Text(
                            text = status.name.lowercase().replaceFirstChar { it.uppercase() },
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}


@Composable
fun ShimmerEffect(): Brush {
    val transition = rememberInfiniteTransition()
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    return Brush.linearGradient(
        colors = listOf(
            Color(0xFF1A1A1A),
            Color(0xFF2A2A2A),
            Color(0xFF1A1A1A)
        ),
        start = Offset.Zero,
        end = Offset(translate, translate)
    )
}


