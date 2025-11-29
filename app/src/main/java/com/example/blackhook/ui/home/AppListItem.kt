package com.example.blackhook.ui.home

import android.R.attr.bitmap
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.blackhook.R
import com.example.blackhook.data.model.AppInfo
import com.example.blackhook.data.model.AppStatus
import com.example.blackhook.ui.theme.DarkBlue
import com.example.blackhook.ui.theme.DarkBlueBorder
import com.example.blackhook.ui.theme.Green
import com.example.blackhook.ui.theme.Grey
import com.example.blackhook.ui.theme.LightGray
import com.example.blackhook.ui.theme.Red
import com.example.blackhook.ui.theme.White
import com.google.accompanist.drawablepainter.rememberDrawablePainter


@Composable
fun AppListItem(
    appInfo: AppInfo,
    onClick: () -> Unit
) {

//    val pm = LocalContext.current.packageManager
//    val icon = remember(appInfo.packageName) {
//        pm.getApplicationIcon(appInfo.packageName)
//    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = DarkBlue),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
//            AsyncImage(
//                model = ImageRequest.Builder(context = LocalContext.current).data(icon)
//                    .crossfade(true).build(),
//                contentDescription = "",
//                modifier = Modifier
//                    .size(54.dp)
//                    .clip(RoundedCornerShape(12.dp))
//            )
//
//            Spacer(Modifier.width(16.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    appInfo.appName,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    appInfo.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }

            Spacer(Modifier.width(10.dp))

            StatusBadge(appInfo.status)
        }
    }
}


@Composable
fun StatusBadge(status: AppStatus) {
    val bgColor = when (status) {
        AppStatus.ORIGINAL_SAVED -> Color(0xFF2E7D32)
        AppStatus.TAMPERED -> Color(0xFFC62828)
        AppStatus.NOT_SAVED -> Color(0xFF546E7A)
    }

    val textColor = Color.White

    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            status.name.replace("_", " "),
            color = textColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
