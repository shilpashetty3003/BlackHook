package com.example.blackhook

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.*
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.blackhook.CryptoActivity.Companion.formatTime
import com.example.blackhook.ui.theme.BlackHookTheme
import com.example.blackhook.utils.CryptoLogProvider.Companion.clearLogs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CryptoActivity : ComponentActivity() {

    val TAG = javaClass.simpleName

    companion object {
        private const val PROVIDER_AUTHORITY = "com.example.blackhook.provider"
        private val CONTENT_URI = Uri.parse("content://$PROVIDER_AUTHORITY/crypto_logs")


        private val CRYPTO_TYPES = listOf(
            "All", "Base64", "Cipher", "MessageDigest", "Mac",
            "KeyGenerator", "KeyPairGenerator", "SecretKeyFactory",
            "Signature", "KeyStore"
        )

        fun loadCryptoLogs(filter: String, context: Context): List<CryptoLogItem> {
            val logs = mutableListOf<CryptoLogItem>()
            val PROVIDER_AUTHORITY = "com.example.blackhook.provider"
            val CONTENT_URI = Uri.parse("content://$PROVIDER_AUTHORITY/crypto_logs")
            try {
                val selection = if (filter == "All") null else "type='$filter'"
                val cursor: Cursor? =
                    context.contentResolver.query(CONTENT_URI, null, selection, null, null)

                Log.i("TAG", "cursor: $cursor")
                cursor?.use {
                    while (it.moveToNext()) {
                        Log.i("TAG", "CursorData: $it")
                        logs.add(
                            CryptoLogItem(
                                id = it.getLong(it.getColumnIndexOrThrow("_id")),
                                type = it.getString(it.getColumnIndexOrThrow("type")),
                                method = it.getString(it.getColumnIndexOrThrow("method")),
                                input = it.getString(it.getColumnIndexOrThrow("input")),
                                output = it.getString(it.getColumnIndexOrThrow("output")),
                                packageName = it.getString(it.getColumnIndexOrThrow("package_name")),
                                timestamp = it.getLong(it.getColumnIndexOrThrow("timestamp"))
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            return logs.reversed()
        }

        private fun clearLogs(context: Context) {
            try {
                context.contentResolver.delete(CONTENT_URI, null, null)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun formatTime(timestamp: Long): String {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CryptoMonitorTheme {
                CryptoMonitorScreen()
            }
        }
    }
}

@Composable
fun CryptoMonitorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF2196F3),
            secondary = Color(0xFF03DAC6),
            tertiary = Color(0xFFFF6B6B),
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            surfaceVariant = Color(0xFF2A2A2A),
            onPrimary = Color.White,
            onSecondary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        content = content
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CryptoMonitorScreen() {
    var logs by remember { mutableStateOf<List<CryptoLogItem>>(emptyList()) }
    var selectedFilter by remember { mutableStateOf("All") }
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val CRYPTO_TYPES = listOf(
        "All", "Base64", "Cipher", "MessageDigest", "Mac",
        "KeyGenerator", "KeyPairGenerator", "SecretKeyFactory",
        "Signature", "KeyStore"
    )

    LaunchedEffect(selectedFilter) {
//        while (true) {
        logs = CryptoActivity.loadCryptoLogs(selectedFilter, context)
//            delay(2000)
//        }
    }

    val filteredLogs = remember(logs, searchQuery) {
        if (searchQuery.isBlank()) {
            logs
        } else {
            logs.filter {
                it.type.contains(searchQuery, ignoreCase = true) ||
                        it.method.contains(searchQuery, ignoreCase = true) ||
                        it.packageName.contains(searchQuery, ignoreCase = true) ||
                        it.input.contains(searchQuery, ignoreCase = true) ||
                        it.output.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crypto Monitor") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { showStats = !showStats }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Stats",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                clearLogs()
                                logs = emptyList()
                                Toast.makeText(context, "Logs cleared", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Search logs...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp)
                )
            }

            // Stats Panel
            AnimatedVisibility(visible = showStats) {
                StatsPanel(logs)
            }

            // Filter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedFilter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Filter") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        CRYPTO_TYPES.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    selectedFilter = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${filteredLogs.size}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Logs List
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching logs" else "No logs yet",
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredLogs) { log ->
                        CryptoLogCard(log)
                    }
                }
            }
        }
    }
}

@Composable
fun StatsPanel(logs: List<CryptoLogItem>) {
    val stats = remember(logs) {
        logs.groupBy { it.type }.mapValues { it.value.size }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Statistics",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            stats.forEach { (type, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .padding(end = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        getColorForType(type),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            )
                        }
                        Text(text = type, fontSize = 14.sp)
                    }
                    Text(
                        text = count.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = getColorForType(type)
                    )
                }
            }
        }
    }
}

@Composable
fun CryptoLogCard(log: CryptoLogItem) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                getColorForType(log.type),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = log.type,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = getColorForType(log.type)
                    )
                }
                Text(
                    text = formatTime(log.timestamp),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Method
            Text(
                text = log.method,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Package
            Text(
                text = log.packageName,
                fontSize = 12.sp,
                color = Color(0xFFAAAAAA),
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )

            // Expandable Details
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Divider(color = Color(0xFF333333))

                    Spacer(modifier = Modifier.height(12.dp))

                    // Input
                    Text(
                        text = "Input:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = log.input,
                        fontSize = 11.sp,
                        color = Color(0xFFCCCCCC),
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Output
                    Text(
                        text = "Output:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                    Text(
                        text = log.output,
                        fontSize = 11.sp,
                        color = Color(0xFFCCCCCC),
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )
                }
            }

            if (!expanded) {
                // Preview when collapsed
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "Input: ${log.input}",
                        fontSize = 11.sp,
                        color = Color(0xFFAAAAAA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Output: ${log.output}",
                        fontSize = 11.sp,
                        color = Color(0xFFAAAAAA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


private fun getColorForType(type: String): Color {
    return when (type) {
        "Base64" -> Color(0xFF2196F3)
        "Cipher" -> Color(0xFFF44336)
        "MessageDigest" -> Color(0xFF4CAF50)
        "Mac" -> Color(0xFFFF9800)
        "KeyGenerator" -> Color(0xFF9C27B0)
        "KeyPairGenerator" -> Color(0xFFE91E63)
        "SecretKeyFactory" -> Color(0xFF00BCD4)
        "Signature" -> Color(0xFFFFEB3B)
        "KeyStore" -> Color(0xFF795548)
        else -> Color(0xFF757575)
    }
}

data class CryptoLogItem(
    val id: Long,
    val type: String,
    val method: String,
    val input: String,
    val output: String,
    val packageName: String,
    val timestamp: Long
)
