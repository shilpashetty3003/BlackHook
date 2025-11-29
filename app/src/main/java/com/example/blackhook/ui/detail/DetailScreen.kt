package com.example.blackhook.ui.detail

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.blackhook.data.model.AppDetailsUiState
import com.example.blackhook.data.model.AppInfo
import com.example.blackhook.data.model.AppStatus
import com.example.blackhook.data.model.XPrefsRepository
import com.example.blackhook.data.utils.Helper
import com.example.blackhook.ui.home.StatusBadge
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import de.robv.android.xposed.XSharedPreferences

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun AppSignatureDetailsScreen(
    state: AppDetailsUiState,
    onSaveOriginal: () -> Unit,
    onApplyHook: () -> Unit,
    onRemoveHook: () -> Unit,
    navController: NavController,
    onRemoveOriginal: () -> Unit
) {
    val appInfo = state.appInfo ?: return
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            AppIcon(packageName = appInfo.packageName)
            Spacer(Modifier.height(16.dp))

            Text(appInfo.appName, style = MaterialTheme.typography.titleLarge)
            Text(appInfo.packageName, color = Color.Gray)

            Spacer(Modifier.height(24.dp))

            SignatureCard(
                title = "Original Signature",
                signature = state.originalSignature ?: "Not saved",
                onCopy = {
                    clipboardManager.setText(AnnotatedString(state.originalSignature!!))
                    showToast(context = context, message = "Copied!")
                }
            )

            Spacer(Modifier.height(16.dp))


            SignatureCard(
                title = "Current Signature",
                signature = state.currentSignature ?: "",
                onCopy = {
                    clipboardManager.setText(AnnotatedString(state.currentSignature!!))
                    showToast(context = context, message = "Copied!")
                }
            )

            Spacer(Modifier.height(24.dp))

            AppStatusView(appInfo.copy(status = state.status))

            Spacer(Modifier.height(20.dp))

            ActionButtons(
                status = state.status,
                hookApply = state.hookApplied,
                onSaveOriginal = {
                    onSaveOriginal()
                    showToast(context, "Original Signature saved for future hooking!!")
                },
                onApplyHook = {
                    onApplyHook()
                    showToast(context, "Hooking has been apply successfully!!")
                },
                onRemoveHook = {
                    onRemoveHook()
                    showToast(context, "Hooking Removed!!")
                },
                onRemoveOriginal = {
                    onRemoveOriginal()
                    showToast(context, "Original Signature Removed!!")
                }
            )
        }
    }
}


fun showToast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

@Composable
fun AppStatusView(appInfo: AppInfo) {

    val statusData = when (appInfo.status) {
        AppStatus.ORIGINAL_SAVED -> Triple(
            Icons.Default.CheckCircle,
            Color(0xFF4CAF50),
            "App is Original"
        )

        AppStatus.TAMPERED -> Triple(
            Icons.Default.Warning,
            Color(0xFFF44336),
            "App is Modified / Tampered"
        )

        else -> Triple(
            Icons.Default.Info,
            Color.Gray,
            "Not Saved"
        )
    }
    val (statusIcon, statusColor, statusText) = statusData

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(statusColor.copy(alpha = 0.12f))
            .padding(vertical = 18.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(28.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = statusColor
        )
    }
}

@Composable
fun SignatureCard(
    title: String,
    signature: String,
    onCopy: () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E1E1E))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = signature,
                modifier = Modifier.weight(1f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = Color.White
            )
            if(!signature.isNullOrEmpty()){
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Default.CopyAll,
                        contentDescription = "Copy",
             )
                }
            }
        }
    }
}

@Composable
fun ActionButtons(
    status: AppStatus,
    hookApply: Boolean,
    onSaveOriginal: () -> Unit,
    onApplyHook: () -> Unit,
    onRemoveHook: () -> Unit,
    onRemoveOriginal: () -> Unit
) {
    when (status) {

        AppStatus.NOT_SAVED -> {
            Button(
                onClick = onSaveOriginal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text("Save Original Signature")
            }
        }

        AppStatus.TAMPERED -> {
            Button(
                onClick = if (hookApply) onRemoveHook else onApplyHook,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Red
                )
            ) {
                if (hookApply) {
                    Text("Remove Hook Signature")
                } else {
                    Text("Hook Signature (Restore Original)")
                }
            }
        }

        AppStatus.ORIGINAL_SAVED -> {
            Spacer(modifier = Modifier.height(0.dp))
            Button(onClick = onRemoveOriginal) {
                Text("Remove Original Signature")
            }
        }
    }
}

@Composable
fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val appIcon by produceState<Drawable?>(initialValue = null, packageName) {
        value = try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            null
        }
    }

    if (appIcon != null) {
        Image(
            painter = rememberDrawablePainter(drawable = appIcon),
            contentDescription = null,
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(20.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1A1A1A))
        )
    }
}


