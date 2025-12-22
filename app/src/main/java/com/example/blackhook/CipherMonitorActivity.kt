package com.example.blackhook

import android.os.Bundle
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.blackhook.utils.CipherState
import com.example.blackhook.utils.CompleteCipherProvider
import com.example.blackhook.utils.CompleteCryptoUtils
import com.example.blackhook.utils.CryptoUtils
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.Cipher
import kotlin.let

class CipherMonitorActivity : ComponentActivity() {
    private var cipherData by mutableStateOf<List<CipherState>>(emptyList())
    private val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    private val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            loadCipherData()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadCipherData()
        contentResolver.registerContentObserver(
            CompleteCipherProvider.CONTENT_URI,
            true,
            contentObserver
        )

        setContent {
            MaterialTheme {
                CipherMonitorApp(
                    cipherData = cipherData,
                    onRefresh = { loadCipherData() },
                    onClear = { clearCipherData() }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        contentResolver.unregisterContentObserver(contentObserver)
    }

    private fun loadCipherData() {
        val cursor = contentResolver.query(
            CompleteCipherProvider.CONTENT_URI,
            null, null, null, null
        )

        val data = mutableListOf<CipherState>()
        cursor?.use {
            val colIndices = CompleteCipherProvider.COLUMNS.mapIndexed { index, _ -> index }

            while (it.moveToNext()) {
                data.add(
                    CipherState(
                        id = it.getLong(0),
                        packageName = it.getString(1),
                        algorithm = it.getString(2),
                        mode = it.getString(3),
                        padding = it.getString(4),
                        operation = it.getString(5),
                        provider = it.getString(6),
                        keyAlgorithm = it.getString(7),
                        key = it.getString(8),
                        keySize = it.getInt(9),
                        iv = it.getString(10),
                        ivSize = it.getInt(11),
                        gcmTagLength = it.getInt(12),
                        blockSize = it.getInt(13),
                        isRSA = it.getInt(14) == 1,
                        rsaKeySize = it.getInt(15),
                        rsaModulus = it.getString(16),
                        rsaPublicExponent = it.getString(17),
                        rsaPrivateExponent = it.getString(18),
                        rsaPadding = it.getString(19),
                        oaepHashAlgorithm = it.getString(20),
                        oaepMGF = it.getString(21),
                        oaepMGFHash = it.getString(22),
                        oaepLabel = it.getString(23),
                        secureRandomAlgorithm = it.getString(24),
                        input = it.getString(25),
                        output = it.getString(26),
                        inputSize = 0,
                        outputSize = 0,
                        inputHex = it.getString(27),
                        outputHex = it.getString(28),
                        inputBase64 = it.getString(29),
                        inputUtf8 = it.getString(30),
                        inputAscii = it.getString(31),
                        inputType = it.getString(32),
                        inputIsPrintable = it.getString(33),
                        inputEntropy = it.getString(34),
                        outputBase64 = it.getString(35),
                        outputUtf8 = it.getString(36),
                        outputAscii = it.getString(37),
                        outputType = it.getString(38),
                        outputIsPrintable = it.getString(39),
                        outputEntropy = it.getString(40),
                        timestamp = it.getLong(41)
                    )
                )
            }
        }

        cipherData = data.reversed()
    }

    private fun clearCipherData() {
        contentResolver.delete(CompleteCipherProvider.CONTENT_URI, null, null)
        loadCipherData()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CipherMonitorApp(
    cipherData: List<CipherState>,
    onRefresh: () -> Unit,
    onClear: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    var filterType by remember { mutableStateOf("All") }
    val tabs = listOf("Operations", "Playground")

    val filteredData = remember(cipherData, filterType) {
        when (filterType) {
            "AES" -> cipherData.filter { it.isAES }
            "RSA" -> cipherData.filter { it.isRSA }
            "Base64" -> cipherData.filter { it.isBase64 }
            "ENCRYPT" -> cipherData.filter { it.operation.contains("ENCRYPT") }
            "DECRYPT" -> cipherData.filter { it.operation.contains("DECRYPT") }
            else -> cipherData
        }
    }

    Scaffold(
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = { Text("Cipher Monitor") },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    actions = {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, "Refresh")
                        }
                        IconButton(onClick = onClear) {
                            Icon(Icons.Default.Delete, "Clear All")
                        }
                    }
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> CipherOperationsScreen(
                filteredData,
                filterType,
                onFilterChange = { filterType = it },
                modifier = Modifier.padding(padding)
            )

            1 -> CipherPlaygroundScreen(
                cipherData,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
fun CipherOperationsScreen(
    cipherData: List<CipherState>,
    currentFilter: String,
    onFilterChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var selectedCipher by remember { mutableStateOf<CipherState?>(null) }

    Column(modifier = modifier.fillMaxSize()) {

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("All", "AES", "RSA", "Base64","MessageDigest", "ENCRYPT", "DECRYPT")
            items(filters.size) { index ->
                FilterChip(
                    selected = currentFilter == filters[index],
                    onClick = { onFilterChange(filters[index]) },
                    label = { Text(filters[index]) },
                    leadingIcon = {
                        when (filters[index]) {
                            "AES" -> Icon(Icons.Default.Lock, null, Modifier.size(18.dp))
                            "RSA" -> Icon(Icons.Default.Key, null, Modifier.size(18.dp))
                            "ENCRYPT" -> Icon(Icons.Default.LockOpen, null, Modifier.size(18.dp))
                            "DECRYPT" -> Icon(Icons.Default.LockClock, null, Modifier.size(18.dp))
                            else -> null
                        }
                    }
                )
            }
        }

        // Stats bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${cipherData.size} operations captured",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Filter: $currentFilter",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        if (cipherData.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No cipher operations captured yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Enable module and use target apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cipherData) { cipher ->
                    CipherOperationCard(
                        data = cipher,
                        onClick = { selectedCipher = it }
                    )
                }
            }
        }
    }

    // Detail Dialog
    selectedCipher?.let { cipher ->
        CipherDetailDialog(
            data = cipher,
            onDismiss = { selectedCipher = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CipherOperationCard(
    data: CipherState,
    onClick: (CipherState) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(data) },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Icon
                    Icon(
                        if (data.isRSA) Icons.Default.Key else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (data.operation.contains("ENCRYPT"))
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )

                    // Operation
                    Text(
                        text = data.operation,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (data.operation.contains("ENCRYPT"))
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.secondary
                    )
                }

                // Timestamp
                Text(
                    text = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                        .format(Date(data.timestamp)),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Package name
            Text(
                text = data.packageName,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Algorithm chip
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = data.algorithm,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))


            if (data.isRSA) {
                InfoRow("Key Size", "${data.rsaKeySize} bits")
                if (data.rsaPadding.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoRow("Padding", data.rsaPadding)
                }
            } else {
                InfoRow("Key", data.key.take(32) + if (data.key.length > 32) "..." else "")
                if (data.iv.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoRow("IV", data.iv.take(32) + if (data.iv.length > 32) "..." else "")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Data sizes
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.spacedBy(16.dp)
//            ) {
//                DataSizeChip("Input", data.inputSize)
//                DataSizeChip("Output", data.outputSize)
//            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$label:",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(60.dp)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DataSizeChip(label: String, size: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$size B",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CipherDetailDialog(
    data: CipherState,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (data.isRSA) "RSA Operation Details" else "AES Operation Details",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Basic info
                    item { DetailSection("Package", data.packageName) }
                    item { DetailSection("Algorithm", data.algorithm) }
                    item { DetailSection("Operation", data.operation) }

                    if (data.provider.isNotEmpty()) {
                        item { DetailSection("Provider", data.provider) }
                    }

                    // AES specific
                    if (!data.isRSA) {
                        item {
                            DetailSection(
                                "Key (${data.keySize} bits) as HexFormat",
                                data.key,
                                isMonospace = true
                            )
                        }

                        if (data.iv.isNotEmpty()) {
                            item {
                                DetailSection(
                                    "IV (${data.ivSize} bytes) as HexFormat",
                                    data.iv,
                                    isMonospace = true
                                )
                            }
                        }

                        if (data.gcmTagLength > 0) {
                            item { DetailSection("GCM Tag Length", "${data.gcmTagLength} bits") }
                        }

                        if (data.blockSize > 0) {
                            item { DetailSection("Block Size", "${data.blockSize} bytes") }
                        }
                    }

                    // RSA specific
                    if (data.isRSA) {
                        item { DetailSection("Key Size", "${data.rsaKeySize} bits") }

                        if (data.rsaModulus.isNotEmpty()) {
                            item {
                                DetailSection(
                                    "Modulus",
                                    data.rsaModulus,
                                    isMonospace = true
                                )
                            }
                        }

                        if (data.rsaPublicExponent.isNotEmpty()) {
                            item {
                                DetailSection(
                                    "Public Exponent",
                                    data.rsaPublicExponent,
                                    isMonospace = true
                                )
                            }
                        }

                        if (data.rsaPrivateExponent.isNotEmpty()) {
                            item {
                                DetailSection(
                                    "Private Exponent",
                                    data.rsaPrivateExponent,
                                    isMonospace = true
                                )
                            }
                        }

                        if (data.rsaPadding.isNotEmpty()) {
                            item { DetailSection("Padding", data.rsaPadding) }
                        }

                        if (data.oaepHashAlgorithm.isNotEmpty()) {
                            item { DetailSection("OAEP Hash", data.oaepHashAlgorithm) }
                            item { DetailSection("OAEP MGF", data.oaepMGF) }
                            item { DetailSection("OAEP MGF Hash", data.oaepMGFHash) }
                        }
                    }

                    // Input/Output
                    if (data.input.isNotEmpty()) {
                        val inputType = data.inputType
                        val input = when (inputType) {
                            "ascii-text", "utf8-text" -> {
                                data.inputUtf8
                            }

                            else -> {
                                data.input
                            }
                        }
                        item {
                            DetailSection(
                                "Input as $inputType",
                                input,
                                isMonospace = true
                            )
                        }
                    }

                    item {
                        val outputType = data.outputType
                        val output = when (outputType) {
                            "ascii-text", "utf8-text" -> {
                                data.outputUtf8
                            }

                            else -> {
                                data.output
                            }
                        }
                        DetailSection(
                            "Output as $outputType",
                            output,
                            isMonospace = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSection(
    label: String,
    content: String,
    isMonospace: Boolean = false
) {
    Column {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        SelectionContainer {
            Text(
                text = content,
                fontSize = 11.sp,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(12.dp),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun CipherPlaygroundScreen(
    cipherData: List<CipherState>,
    modifier: Modifier = Modifier
) {
    var selectedCipher by remember { mutableStateOf<CipherState?>(null) }
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var isEncrypting by remember { mutableStateOf(true) }
    var inputMode by remember { mutableStateOf("Hex") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Cipher Selector Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Select Captured Operation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (cipherData.isEmpty()) {
                    Text(
                        "No operations captured yet. Enable module and use target apps.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(cipherData.take(10)) { cipher ->
                            CipherSelectorItem(
                                cipher = cipher,
                                isSelected = cipher == selectedCipher,
                                onClick = {
                                    selectedCipher = cipher
                                    isEncrypting = cipher.operation.contains("ENCRYPT")
                                    errorText = ""
                                    outputText = ""
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Playground Card
        if (selectedCipher != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Crypto Playground",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Mode selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isEncrypting,
                            onClick = {
                                isEncrypting = false
                                errorText = ""
                                outputText = ""
                            },
                            label = { Text("Decrypt") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.LockOpen,
                                    null,
                                    Modifier.size(18.dp)
                                )
                            }
                        )
                        FilterChip(
                            selected = isEncrypting,
                            onClick = {
                                isEncrypting = true
                                errorText = ""
                                outputText = ""
                            },
                            label = { Text("Encrypt") },
                            leadingIcon = { Icon(Icons.Default.Lock, null, Modifier.size(18.dp)) }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        // Input mode selector
                        FilterChip(
                            selected = inputMode == "Hex",
                            onClick = {
                                inputMode = if (inputMode == "Hex") "Text" else "Hex"
                                errorText = ""
                                outputText = ""
                            },
                            label = { Text(inputMode) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Input field
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = {
                            Text(
                                if (isEncrypting) {
                                    if (inputMode == "Hex") "Plaintext (Hex)" else "Plaintext (Text)"
                                } else {
                                    "Ciphertext (Hex)"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5,
                        placeholder = {
                            Text(
                                if (isEncrypting) {
                                    if (inputMode == "Hex") "Enter hex string..." else "Enter text..."
                                } else {
                                    "Enter hex ciphertext..."
                                }
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Execute button
                    Button(
                        onClick = {
                            errorText = ""
                            outputText = ""

                            selectedCipher?.let { cipher ->
                                try {
                                    val hexInput = if (inputMode == "Text" && isEncrypting) {
                                        CompleteCryptoUtils.bytesToHex(inputText.toByteArray())
                                    } else {
                                        inputText
                                    }

                                    val result = if (cipher.isRSA) {
                                        if (isEncrypting) {
                                            CompleteCryptoUtils.encryptRSA(
                                                cipher.algorithm,
                                                cipher.rsaModulus,
                                                cipher.rsaPublicExponent,
                                                hexInput,
                                                cipher.oaepHashAlgorithm.takeIf { it.isNotEmpty() },
                                                cipher.oaepMGFHash.takeIf { it.isNotEmpty() },
                                                cipher.oaepLabel.takeIf { it.isNotEmpty() }
                                            )
                                        } else {
                                            CompleteCryptoUtils.decryptRSA(
                                                cipher.algorithm,
                                                cipher.rsaModulus,
                                                cipher.rsaPrivateExponent,
                                                hexInput,
                                                cipher.oaepHashAlgorithm.takeIf { it.isNotEmpty() },
                                                cipher.oaepMGFHash.takeIf { it.isNotEmpty() },
                                                cipher.oaepLabel.takeIf { it.isNotEmpty() }
                                            )
                                        }
                                    } else {
                                        if (isEncrypting) {
                                            CompleteCryptoUtils.encryptAES(
                                                cipher.algorithm,
                                                cipher.key,
                                                cipher.iv.takeIf { it.isNotEmpty() },
                                                hexInput,
                                                cipher.gcmTagLength
                                            )
                                        } else {
                                            CompleteCryptoUtils.decryptAES(
                                                cipher.algorithm,
                                                cipher.key,
                                                cipher.iv.takeIf { it.isNotEmpty() },
                                                hexInput,
                                                cipher.gcmTagLength
                                            )
                                        }
                                    }

                                    result.fold(
                                        onSuccess = { outputText = it },
                                        onFailure = { errorText = "Error: ${it.message}" }
                                    )
                                } catch (e: Exception) {
                                    errorText = "Error: ${e.message}"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = inputText.isNotEmpty()
                    ) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEncrypting) "Encrypt" else "Decrypt")
                    }

                    // Error Display
                    if (errorText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    errorText,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Output Display
                    if (outputText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Result:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SelectionContainer {
                            Text(
                                text = outputText,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color(0xFF1B5E20).copy(alpha = 0.1f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Configuration Info
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Using Configuration:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Algorithm: ${selectedCipher!!.algorithm}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (selectedCipher!!.isRSA) {
                                Text(
                                    "Key Size: ${selectedCipher!!.rsaKeySize} bits",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "Padding: ${selectedCipher!!.rsaPadding.ifEmpty { "PKCS1" }}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            } else {
                                Text(
                                    "Key: ${selectedCipher!!.keySize} bits",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (selectedCipher!!.ivSize > 0) {
                                    Text(
                                        "IV: ${selectedCipher!!.ivSize} bytes",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Empty State
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Science,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Select an operation to start",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Choose a captured cipher from the list above",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CipherSelectorItem(
    cipher: CipherState,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = if (isSelected)
            MaterialTheme.colorScheme.primaryContainer
        else
            MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = if (isSelected)
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else
            null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (cipher.operation.contains("ENCRYPT"))
                            Icons.Default.Lock
                        else
                            Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (cipher.operation.contains("ENCRYPT"))
                            Color(0xFF1976D2)
                        else
                            Color(0xFF388E3C)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        cipher.algorithm,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${cipher.operation} • ${cipher.packageName}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


//@Composable
//fun CipherPlaygroundScreen(
//    cipherData: List<CipherState>,
//    modifier: Modifier = Modifier
//) {
//    var selectedCipher by remember { mutableStateOf<CipherState?>(null) }
//    var inputText by remember { mutableStateOf("") }
//    var outputText by remember { mutableStateOf("") }
//    var errorText by remember { mutableStateOf("") }
//    var isEncrypting by remember { mutableStateOf(true) }
//
//    Column(
//        modifier = modifier
//            .fillMaxSize()
//            .padding(16.dp),
//        verticalArrangement = Arrangement.spacedBy(16.dp)
//    ) {
//        // Cipher Selector
//        Card(
//            modifier = Modifier.fillMaxWidth(),
//            shape = RoundedCornerShape(12.dp)
//        ) {
//            Column(modifier = Modifier.padding(16.dp)) {
//                Text(
//                    "Select Captured Operation",
//                    style = MaterialTheme.typography.titleMedium,
//                    fontWeight = FontWeight.Bold
//                )
//                Spacer(modifier = Modifier.height(12.dp))
//
//                if (cipherData.isEmpty()) {
//                    Text(
//                        "No operations captured yet",
//                        fontSize = 13.sp,
//                        color = MaterialTheme.colorScheme.onSurfaceVariant
//                    )
//                } else {
//                    LazyColumn(
//                        modifier = Modifier.heightIn(max = 200.dp),
//                        verticalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        items(cipherData.take(10)) { cipher ->
//                            CipherSelectorItem(
//                                cipher = cipher,
//                                isSelected = cipher == selectedCipher,
//                                onClick = {
//                                    selectedCipher = cipher
//                                    isEncrypting = cipher.operation.contains("ENCRYPT")
//                                    errorText = ""
//                                    outputText = ""
//                                }
//                            )
//                        }
//                    }
//                }
//            }
//        }
//
//        // Playground
//        if (selectedCipher != null) {
//            Card(
//                modifier = Modifier.fillMaxWidth(),
//                shape = RoundedCornerShape(12.dp)
//            ) {
//                Column(modifier = Modifier.padding(16.dp)) {
//                    Text(
//                        "Crypto Playground",
//                        style = MaterialTheme.typography.titleMedium,
//                        fontWeight = FontWeight.Bold
//                    )
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Mode Toggle
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        FilterChip(
//                            selected = !isEncrypting,
//                            onClick = {
//                                isEncrypting = false
//                                errorText = ""
//                                outputText = ""
//                            },
//                            label = { Text("Decrypt") },
//                            leadingIcon = {
//                                Icon(Icons.Default.LockOpen, null, Modifier.size(18.dp))
//                            }
//                        )
//                        FilterChip(
//                            selected = isEncrypting,
//                            onClick = {
//                                isEncrypting = true
//                                errorText = ""
//                                outputText = ""
//                            },
//                            label = { Text("Encrypt") },
//                            leadingIcon = {
//                                Icon(Icons.Default.Lock, null, Modifier.size(18.dp))
//                            }
//                        )
//                    }
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Input Field
//                    OutlinedTextField(
//                        value = inputText,
//                        onValueChange = { inputText = it },
//                        label = { Text(if (isEncrypting) "Plaintext" else "Ciphertext (Hex)") },
//                        modifier = Modifier.fillMaxWidth(),
//                        minLines = 3,
//                        maxLines = 5,
//                        placeholder = {
//                            Text(
//                                if (isEncrypting)
//                                    "Enter text to encrypt..."
//                                else
//                                    "Enter hex string to decrypt..."
//                            )
//                        }
//                    )
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Execute Button
//                    Button(
//                        onClick = {
//                            try {
//                                errorText = ""
//                                outputText = ""
////                                    performCryptoOperation(
////                                    selectedCipher!!,
////                                    inputText,
////                                    isEncrypting
////                                )
//                            } catch (e: Exception) {
//                                errorText = "Error: ${e.message}"
//                                outputText = ""
//                            }
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        enabled = inputText.isNotEmpty()
//                    ) {
//                        Icon(
//                            if (isEncrypting) Icons.Default.Lock else Icons.Default.LockOpen,
//                            contentDescription = null,
//                            modifier = Modifier.size(20.dp)
//                        )
//                        Spacer(modifier = Modifier.width(8.dp))
//                        Text(if (isEncrypting) "Encrypt" else "Decrypt")
//                    }
//
//                    // Error Display
//                    if (errorText.isNotEmpty()) {
//                        Spacer(modifier = Modifier.height(12.dp))
//                        Surface(
//                            color = MaterialTheme.colorScheme.errorContainer,
//                            shape = RoundedCornerShape(8.dp),
//                            modifier = Modifier.fillMaxWidth()
//                        ) {
//                            Row(
//                                modifier = Modifier.padding(12.dp),
//                                verticalAlignment = Alignment.Top
//                            ) {
//                                Icon(
//                                    Icons.Default.Warning,
//                                    contentDescription = null,
//                                    tint = MaterialTheme.colorScheme.error,
//                                    modifier = Modifier.size(20.dp)
//                                )
//                                Spacer(modifier = Modifier.width(8.dp))
//                                Text(
//                                    errorText,
//                                    fontSize = 12.sp,
//                                    color = MaterialTheme.colorScheme.onErrorContainer
//                                )
//                            }
//                        }
//                    }
//
//                    // Output Display
//                    if (outputText.isNotEmpty()) {
//                        Spacer(modifier = Modifier.height(12.dp))
//                        Column {
//                            Text(
//                                "Output",
//                                fontSize = 12.sp,
//                                fontWeight = FontWeight.Bold,
//                                color = MaterialTheme.colorScheme.primary
//                            )
//                            Spacer(modifier = Modifier.height(4.dp))
//                            SelectionContainer {
//                                Surface(
//                                    color = MaterialTheme.colorScheme.surfaceVariant,
//                                    shape = RoundedCornerShape(8.dp),
//                                    modifier = Modifier.fillMaxWidth()
//                                ) {
//                                    Text(
//                                        outputText,
//                                        fontSize = 11.sp,
//                                        fontFamily = FontFamily.Monospace,
//                                        modifier = Modifier.padding(12.dp)
//                                    )
//                                }
//                            }
//                        }
//                    }
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Quick Info
//                    Surface(
//                        color = MaterialTheme.colorScheme.secondaryContainer,
//                        shape = RoundedCornerShape(8.dp),
//                        modifier = Modifier.fillMaxWidth()
//                    ) {
//                        Column(modifier = Modifier.padding(12.dp)) {
//                            Text(
//                                "Using Configuration:",
//                                fontSize = 11.sp,
//                                fontWeight = FontWeight.Bold,
//                                color = MaterialTheme.colorScheme.onSecondaryContainer
//                            )
//                            Spacer(modifier = Modifier.height(4.dp))
//                            Text(
//                                "Algorithm: ${selectedCipher!!.algorithm}",
//                                fontSize = 10.sp,
//                                color = MaterialTheme.colorScheme.onSecondaryContainer
//                            )
//                            Text(
//                                "Key: ${selectedCipher!!.keySize} bits",
//                                fontSize = 10.sp,
//                                color = MaterialTheme.colorScheme.onSecondaryContainer
//                            )
//                            if (selectedCipher!!.ivSize > 0) {
//                                Text(
//                                    "IV: ${selectedCipher!!.ivSize} bytes",
//                                    fontSize = 10.sp,
//                                    color = MaterialTheme.colorScheme.onSecondaryContainer
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        } else {
//            // Empty State
//            Card(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .weight(1f),
//                shape = RoundedCornerShape(12.dp)
//            ) {
//                Box(
//                    modifier = Modifier.fillMaxSize(),
//                    contentAlignment = Alignment.Center
//                ) {
//                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
//                        Icon(
//                            Icons.Default.Science,
//                            contentDescription = null,
//                            modifier = Modifier.size(64.dp),
//                            tint = MaterialTheme.colorScheme.onSurfaceVariant
//                        )
//                        Spacer(modifier = Modifier.height(16.dp))
//                        Text(
//                            "Select an operation to start",
//                            style = MaterialTheme.typography.bodyLarge,
//                            color = MaterialTheme.colorScheme.onSurfaceVariant
//                        )
//                    }
//                }
//            }
//        }
//    }
//}

//@Composable
//fun CipherSelectorItem(
//    cipher: CipherState,
//    isSelected: Boolean,
//    onClick: () -> Unit
//) {
//    Surface(
//        modifier = Modifier
//            .fillMaxWidth()
//            .clickable(onClick = onClick),
//        color = if (isSelected)
//            MaterialTheme.colorScheme.primaryContainer
//        else
//            MaterialTheme.colorScheme.surface,
//        shape = RoundedCornerShape(8.dp),
//        border = if (isSelected)
//            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
//        else
//            null
//    ) {
//        Row(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(12.dp),
//            horizontalArrangement = Arrangement.SpaceBetween,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            Column(modifier = Modifier.weight(1f)) {
//                Text(
//                    cipher.algorithm,
//                    fontSize = 13.sp,
//                    fontWeight = FontWeight.Bold,
//                    fontFamily = FontFamily.Monospace
//                )
//                Text(
//                    "${cipher.operation} • ${cipher.packageName}",
//                    fontSize = 11.sp,
//                    color = MaterialTheme.colorScheme.onSurfaceVariant
//                )
//            }
//            if (isSelected) {
//                Icon(
//                    Icons.Default.CheckCircle,
//                    contentDescription = "Selected",
//                    tint = MaterialTheme.colorScheme.primary,
//                    modifier = Modifier.size(20.dp)
//                )
//            }
//        }
//    }
//}


//@Composable
//fun CipherPlaygroundScreen(
//    cipherData: List<CipherState>,
//    modifier: Modifier = Modifier
//) {
//    var selectedCipher by remember { mutableStateOf<CipherState?>(null) }
//    var inputText by remember { mutableStateOf("") }
//    var outputText by remember { mutableStateOf("") }
//    var errorText by remember { mutableStateOf("") }
//    var isEncrypting by remember { mutableStateOf(true) }
//    var inputMode by remember { mutableStateOf("Hex") }
//
//    Column(
//        modifier = modifier
//            .fillMaxSize()
//            .padding(16.dp)
//    ) {
//
//        Card(
//            modifier = Modifier.fillMaxWidth(),
//            shape = RoundedCornerShape(12.dp)
//        ) {
//            Column(modifier = Modifier.padding(16.dp)) {
//                Text(
//                    "Select Captured Operation",
//                    style = MaterialTheme.typography.titleMedium,
//                    fontWeight = FontWeight.Bold
//                )
//                Spacer(modifier = Modifier.height(12.dp))
//
//                if (cipherData.isEmpty()) {
//                    Text(
//                        "No operations captured yet. Enable module and use target apps.",
//                        fontSize = 13.sp,
//                        color = MaterialTheme.colorScheme.onSurfaceVariant
//                    )
//                } else {
//                    LazyColumn(
//                        modifier = Modifier.heightIn(max = 200.dp),
//                        verticalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        items(cipherData.take(10)) { cipher ->
////                            CipherSelectorItem(
////                                cipher = cipher,
////                                isSelected = cipher == selectedCipher,
////                                onClick = {
////                                    selectedCipher = cipher
////                                    isEncrypting = cipher.operation.contains("ENCRYPT")
////                                    errorText = ""
////                                    outputText = ""
////                                }
////                            )
//                        }
//                    }
//                }
//            }
//        }
//
//        Spacer(modifier = Modifier.height(16.dp))
//    }
//}

// Playground card
//        if (selectedCipher != null) {
//            Card(
//                modifier = Modifier.fillMaxWidth(),
//                shape = RoundedCornerShape(12.dp)
//            ) {
//                Column(modifier = Modifier.padding(16.dp)) {
//                    Text(
//                        "Crypto Playground",
//                        style = MaterialTheme.typography.titleMedium,
//                        fontWeight = FontWeight.Bold
//                    )
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Mode selector
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        FilterChip(
//                            selected = !isEncrypting,
//                            onClick = { isEncrypting = false },
//                            label = { Text("Decrypt") },
//                            leadingIcon = {
//                                Icon(
//                                    Icons.Default.LockOpen,
//                                    null,
//                                    Modifier.size(18.dp)
//                                )
//                            }
//                        )
//                        FilterChip(
//                            selected = isEncrypting,
//                            onClick = { isEncrypting = true },
//                            label = { Text("Encrypt") },
//                            leadingIcon = { Icon(Icons.Default.Lock, null, Modifier.size(18.dp)) }
//                        )
//
//                        Spacer(modifier = Modifier.weight(1f))
//
//                        // Input mode selector
//                        FilterChip(
//                            selected = inputMode == "Hex",
//                            onClick = { inputMode = if (inputMode == "Hex") "Text" else "Hex" },
//                            label = { Text(inputMode) }
//                        )
//                    }
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Input field
//                    OutlinedTextField(
//                        value = inputText,
//                        onValueChange = { inputText = it },
//                        label = {
//                            Text(
//                                if (isEncrypting) {
//                                    if (inputMode == "Hex") "Plaintext (Hex)" else "Plaintext (Text)"
//                                } else {
//                                    "Ciphertext (Hex)"
//                                }
//                            )
//                        },
//                        modifier = Modifier.fillMaxWidth(),
//                        minLines = 3,
//                        maxLines = 5
//                    )
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    // Execute button
//                    Button(
//                        onClick = {
//                            errorText = ""
//                            outputText = ""
//
//                            selectedCipher?.let { cipher ->
//                                try {
//                                    val hexInput = if (inputMode == "Text" && isEncrypting) {
//                                        CompleteCryptoUtils.bytesToHex(inputText.toByteArray())
//                                    } else {
//                                        inputText
//                                    }
//
//                                    val result = if (cipher.isRSA) {
//                                        if (isEncrypting) {
//                                            CompleteCryptoUtils.encryptRSA(
//                                                cipher.algorithm,
//                                                cipher.rsaModulus,
//                                                cipher.rsaPublicExponent,
//                                                hexInput,
//                                                cipher.oaepHashAlgorithm.takeIf { it.isNotEmpty() },
//                                                cipher.oaepMGFHash.takeIf { it.isNotEmpty() },
//                                                cipher.oaepLabel.takeIf { it.isNotEmpty() }
//                                            )
//                                        } else {
//                                            CompleteCryptoUtils.decryptRSA(
//                                                cipher.algorithm,
//                                                cipher.rsaModulus,
//                                                cipher.rsaPrivateExponent,
//                                                hexInput,
//                                                cipher.oaepHashAlgorithm.takeIf { it.isNotEmpty() },
//                                                cipher.oaepMGFHash.takeIf { it.isNotEmpty() },
//                                                cipher.oaepLabel.takeIf { it.isNotEmpty() }
//                                            )
//                                        }
//                                    } else {
//                                        if (isEncrypting) {
//                                            CompleteCryptoUtils.encryptAES(
//                                                cipher.algorithm,
//                                                cipher.key,
//                                                cipher.iv.takeIf { it.isNotEmpty() },
//                                                hexInput,
//                                                cipher.gcmTagLength
//                                            )
//                                        } else {
//                                            CompleteCryptoUtils.decryptAES(
//                                                cipher.algorithm,
//                                                cipher.key,
//                                                cipher.iv.takeIf { it.isNotEmpty() },
//                                                hexInput,
//                                                cipher.gcmTagLength
//                                            )
//                                        }
//                                    }
//
//                                    result.fold(
//                                        onSuccess = { outputText = it },
//                                        onFailure = { errorText = "Error: ${it.message}" }
//                                    )
//                                } catch (e: Exception) {
//                                    errorText = "Error: ${e.message}"
//                                }
//                            }
//                        },
//                        modifier = Modifier.fillMaxWidth()
//                    ) {
//                        Icon(Icons.Default.PlayArrow, null)
//                        Spacer(modifier = Modifier.width(8.dp))
//                        Text(if (isEncrypting) "Encrypt" else "Decrypt")
//                    }
//
//                    // Output
//                    if (outputText.isNotEmpty()) {
//                        Spacer(modifier = Modifier.height(12.dp))
//                        Text(
//                            "Result:",
//                            fontSize = 12.sp,
//                            fontWeight = FontWeight.Bold,
//                            color = MaterialTheme.colorScheme.primary
//                        )
//                        Spacer(modifier = Modifier.height(4.dp))
//                        SelectionContainer {
//                            Text(
//                                text = outputText,
//                                fontSize = 11.sp,
//                                fontFamily = FontFamily.Monospace,
//                                modifier = Modifier
//                                    .fillMaxWidth()
//                                    .background(
//                                        Color(0xFF1B5E20).copy(alpha = 0.1f),
//                                        RoundedCornerShape(8.dp)
//                                    )
//                                    .padding(12.dp)
//                            )
//                        }