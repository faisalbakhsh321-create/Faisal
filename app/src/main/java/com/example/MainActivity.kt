package com.example

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.db.PalmReadingEntity
import com.example.data.gemini.PalmReadingResult
import com.example.ui.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val app = LocalContext.current.applicationContext as Application
                val viewModel: PalmViewModel = viewModel(
                    factory = ViewModelFactory(app)
                )
                PalmAIApp(viewModel)
            }
        }
    }
}

@Composable
fun PalmAIApp(viewModel: PalmViewModel) {
    var activeTab by remember { mutableStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DeepSpaceBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepSpaceBg)
                    .statusBarsPadding()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Cosmic Logo",
                        tint = AstralSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PalmAI",
                        color = CosmicWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.SansSerif
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "✧ ✦  STELLAR PALMISTRY  ✦ ✧",
                        color = SoftStellar,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.5.sp
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = StellarCardBg,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Scan") },
                    label = { Text("Sanctuary", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StellarCardBg,
                        selectedTextColor = AmethystPrimary,
                        indicatorColor = AstralSecondary,
                        unselectedIconColor = SoftStellar,
                        unselectedTextColor = SoftStellar
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Archives") },
                    label = { Text("Archives", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StellarCardBg,
                        selectedTextColor = AmethystPrimary,
                        indicatorColor = AstralSecondary,
                        unselectedIconColor = SoftStellar,
                        unselectedTextColor = SoftStellar
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Info, contentDescription = "Guide") },
                    label = { Text("Manual", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StellarCardBg,
                        selectedTextColor = AmethystPrimary,
                        indicatorColor = AstralSecondary,
                        unselectedIconColor = SoftStellar,
                        unselectedTextColor = SoftStellar
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = activeTab,
                animationSpec = tween(350),
                label = "tabs"
            ) { tab ->
                when (tab) {
                    0 -> SanctuaryScreen(viewModel)
                    1 -> ArchivesScreen(viewModel)
                    2 -> ManualScreen()
                }
            }
        }
    }
}

// --- TAB 1: SANCTUARY SCANNING SCREEN ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SanctuaryScreen(viewModel: PalmViewModel) {
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    
    val readingState by viewModel.readingState.collectAsState()
    val selectedPresetId by viewModel.selectedPresetId.collectAsState()
    val customBitmap by viewModel.customBitmap.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCustomImage(uri, contentResolver)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            // Adaptive container width for tablets
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = readingState,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(400)) togetherWith fadeOut(animationSpec = tween(400))
                    },
                    label = "reading_panel"
                ) { state ->
                    when (state) {
                        is ReadingUiState.Idle -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // Mystic Canvas Header showing selected Preset line curves
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(280.dp)
                                        .padding(vertical = 12.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(StellarCardBg)
                                ) {
                                    if (customBitmap != null) {
                                        AsyncImage(
                                            model = customBitmap,
                                            contentDescription = "Custom Scanned Palm",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        // Tint overlay
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(StellarCardBg.copy(alpha = 0.2f))
                                        )
                                    } else {
                                        MysticHandCanvas(
                                            isScanning = false,
                                            handType = selectedPresetId
                                        )
                                        
                                        // Corner constellation marks
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = AstralSecondary.copy(alpha = 0.3f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(16.dp)
                                                .size(16.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = AstralSecondary.copy(alpha = 0.3f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(16.dp)
                                                .size(16.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = AstralSecondary.copy(alpha = 0.3f),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(16.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "Position your palm or select a cosmic template below",
                                    color = CosmicWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                Text(
                                    text = "PalmAI scans minor peaks and major lines to read personality traits, relationships, daily alignment and career directions.",
                                    color = SoftStellar,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // --- PRESET TEMPLATE SELECTION ---
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "COSMIC TEMPLATES",
                                        color = AstralSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "Select to simulate",
                                        color = SoftStellar,
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    viewModel.presets.forEach { preset ->
                                        val isSelected = selectedPresetId == preset.id
                                        Card(
                                            onClick = { viewModel.selectPreset(preset.id) },
                                            modifier = Modifier
                                                .width(130.dp)
                                                .height(135.dp)
                                                .testTag("preset_${preset.id}"),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) AmethystPrimary.copy(alpha = 0.15f) else StellarCardBg
                                            ),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) AstralSecondary else ZenitThemeBorder
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .background(
                                                            color = if (isSelected) AstralSecondary else AmethystPrimary.copy(alpha = 0.1f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val elementSymbol = when (preset.iconName) {
                                                        "water" -> "🜄"
                                                        "fire" -> "🜂"
                                                        "earth" -> "🜃"
                                                        else -> "🜁"
                                                    }
                                                    Text(
                                                        text = elementSymbol,
                                                        color = if (isSelected) DeepSpaceBg else CosmicWhite,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = preset.name,
                                                    color = CosmicWhite,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = preset.element,
                                                    color = SoftStellar,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Or upload photo section
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Custom Photo Uploader
                                    OutlinedButton(
                                        onClick = { filePickerLauncher.launch("image/*") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .testTag("upload_image_button"),
                                        border = BorderStroke(1.dp, AmethystPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmethystPrimary)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add")
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (customBitmap != null) "Change Photo" else "Upload Palm Photo",
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }

                                    // Scan Trigger
                                    Button(
                                        onClick = { viewModel.startScan() },
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(54.dp)
                                            .testTag("start_scan_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AstralSecondary,
                                            contentColor = DeepSpaceBg
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = "Scan")
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "GENERATE INSIGHTS",
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                }
                            }
                        }

                        is ReadingUiState.Scanning -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(300.dp)
                                        .clip(RoundedCornerShape(32.dp))
                                        .background(StellarCardBg)
                                ) {
                                    if (customBitmap != null) {
                                        AsyncImage(
                                            model = customBitmap,
                                            contentDescription = "Palm Scan",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        // Tint overlay
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(StellarCardBg.copy(alpha = 0.2f))
                                        )
                                    }
                                    
                                    MysticHandCanvas(
                                        isScanning = true,
                                        scanProgress = state.progress,
                                        handType = selectedPresetId
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Text(
                                    text = "SCANNING PALM LINES",
                                    color = AstralSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.5.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                LinearProgressIndicator(
                                    progress = { state.progress },
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = AstralSecondary,
                                    trackColor = StellarCardBg
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = state.phase,
                                    color = CosmicWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        is ReadingUiState.Success -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ReportDisplay(
                                    result = state.reading,
                                    isOffline = state.isMock,
                                    onReset = { viewModel.resetState() }
                                )
                            }
                        }

                        is ReadingUiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error Logo",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Celestial Connection Interrupted",
                                    color = CosmicWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    color = SoftStellar,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = { viewModel.resetState() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmethystPrimary)
                                ) {
                                    Text("Return to Sanctuary")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- DISPLAY THE COMPREHENSIVE PALM REPORT ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportDisplay(
    result: PalmReadingResult,
    isOffline: Boolean,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Celestial Shield Badge
        Box(
            modifier = Modifier
                .padding(top = 16.dp)
                .size(68.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AstralSecondary.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        ),
                        radius = size.width * 0.9f
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = AstralSecondary,
                modifier = Modifier.size(32.dp)
            )
        }

        Text(
            text = result.headline,
            color = CosmicWhite,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = AmethystPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = result.handType.uppercase(),
                color = AmethystPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        if (isOffline) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ZenithTertiary.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, ZenithTertiary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AstralSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Grounded local reading. Setup GEMINI_API_KEY in AI Studio's Secrets panel to enable real-time dynamic AI vision scans!",
                        color = CosmicWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Detailed Insight Cards
        InsightCard(
            title = "Personality & Lifepath",
            body = result.personality,
            icon = Icons.Default.Person,
            color = AmethystPrimary
        )

        InsightCard(
            title = "Heart & Attachment Flow",
            body = result.relationships,
            icon = Icons.Default.Favorite,
            color = Color(0xFFFF7BB0)
        )

        InsightCard(
            title = "Career, Brain, & Destiny",
            body = result.career,
            icon = Icons.Default.Build,
            color = AstralSecondary
        )

        InsightCard(
            title = "Oracle Daily Guidance",
            body = result.dailyGuidance,
            icon = Icons.Default.Star,
            color = ZenithTertiary
        )

        // Lucky Elements Card
        if (result.luckyElements.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StellarCardBg),
                border = BorderStroke(1.dp, ZenitThemeBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CELESTIAL CHIPS & NUMBERS",
                        color = AstralSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        result.luckyElements.forEach { element ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AmethystPrimary.copy(alpha = 0.1f))
                                    .border(BorderStroke(1.dp, AmethystPrimary.copy(alpha = 0.2f)), RoundedCornerShape(8.dp))
                                    .padding(vertical = 6.dp, horizontal = 12.dp)
                            ) {
                                Text(
                                    text = element,
                                    color = CosmicWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onReset,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("reset_reading_button"),
            colors = ButtonDefaults.buttonColors(containerColor = AmethystPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = "Reset")
            Spacer(modifier = Modifier.width(8.dp))
            Text("SCAN NEW PALM", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun InsightCard(
    title: String,
    body: String,
    icon: ImageVector,
    color: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = StellarCardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ZenitThemeBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(color.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title.uppercase(),
                    color = CosmicWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = body,
                color = CosmicWhite.copy(alpha = 0.88f),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Justify
            )
        }
    }
}

// --- TAB 2: ARCHIVES SCREEN (ROOM HISTORY & FAVORITES) ---
@Composable
fun ArchivesScreen(viewModel: PalmViewModel) {
    val history by viewModel.historyFlow.collectAsState()
    val favorites by viewModel.favoritesFlow.collectAsState()
    
    var viewFavoritesOnly by remember { mutableStateOf(false) }
    var selectedDetailsEntity by remember { mutableStateOf<PalmReadingEntity?>(null) }

    val listToDisplay = if (viewFavoritesOnly) favorites else history

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Reading Archives",
                    color = CosmicWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Reflect on your previous palm analysis logs at any time.",
                    color = SoftStellar,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Tab filters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !viewFavoritesOnly,
                        onClick = { viewFavoritesOnly = false },
                        label = { Text("All Scans (${history.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmethystPrimary,
                            selectedLabelColor = DeepSpaceBg,
                            containerColor = StellarCardBg,
                            labelColor = CosmicWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = ZenitThemeBorder,
                            enabled = true,
                            selected = !viewFavoritesOnly
                        ),
                        modifier = Modifier.testTag("all_scans_filter")
                    )
                    FilterChip(
                        selected = viewFavoritesOnly,
                        onClick = { viewFavoritesOnly = true },
                        label = { Text("Favorites (${favorites.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AstralSecondary,
                            selectedLabelColor = DeepSpaceBg,
                            containerColor = StellarCardBg,
                            labelColor = CosmicWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = ZenitThemeBorder,
                            enabled = true,
                            selected = viewFavoritesOnly
                        ),
                        modifier = Modifier.testTag("favorites_scans_filter")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (listToDisplay.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (viewFavoritesOnly) Icons.Default.FavoriteBorder else Icons.Default.List,
                        contentDescription = "Empty",
                        tint = SoftStellar.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (viewFavoritesOnly) "No Favorite Readings Yet" else "No Sacred Histories",
                        color = CosmicWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (viewFavoritesOnly) "Tap the heart icon on any archived scan to save it." else "Generate space reports inside the Sanctuary tab.",
                        color = SoftStellar,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            items(listToDisplay, key = { it.id }) { reading ->
                ArchiveReadingCard(
                    entity = reading,
                    onInspect = { selectedDetailsEntity = reading },
                    onToggleFavorite = { viewModel.toggleFavorite(reading) },
                    onDelete = { viewModel.deleteReading(reading) }
                )
            }
        }
    }

    // Modal Details Dialog Box for expanding previous records
    selectedDetailsEntity?.let { entity ->
        DetailsDialog(
            entity = entity,
            onDismiss = { selectedDetailsEntity = null },
            onToggleFavorite = { viewModel.toggleFavorite(entity) }
        )
    }
}

@Composable
fun ArchiveReadingCard(
    entity: PalmReadingEntity,
    onInspect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val sdf = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault())
    val formattedDate = sdf.format(Date(entity.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onInspect() }
            .testTag("archive_card_${entity.id}"),
        colors = CardDefaults.cardColors(containerColor = StellarCardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ZenitThemeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Little symbol depending on type
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AmethystPrimary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val elementSymbol = when (entity.presetId) {
                    "creative_water" -> "🜄"
                    "pioneer_fire" -> "🜂"
                    "healer_earth" -> "🜃"
                    "thinker_air" -> "🜁"
                    else -> "🝔"
                }
                Text(
                    text = elementSymbol,
                    color = AstralSecondary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.headline,
                    color = CosmicWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entity.handType,
                    color = SoftStellar,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    color = SoftStellar.copy(alpha = 0.65f),
                    fontSize = 9.sp
                )
            }

            // Quick Fav and Delete Buttons
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("archive_fav_${entity.id}")
            ) {
                Icon(
                    imageVector = if (entity.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (entity.isFavorite) Color(0xFFFF7BB0) else SoftStellar
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("archive_delete_${entity.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = SoftStellar.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun DetailsDialog(
    entity: PalmReadingEntity,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val elementsList = remember(entity.luckyElementsJoined) {
        if (entity.luckyElementsJoined.isEmpty()) emptyList() else entity.luckyElementsJoined.split(",")
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            colors = CardDefaults.cardColors(containerColor = DeepSpaceBg),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AstralSecondary.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header details
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StellarCardBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(end = 40.dp)) {
                        Text(
                            text = entity.headline,
                            color = CosmicWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = entity.handType,
                            color = AstralSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("close_details_dialog")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CosmicWhite)
                    }
                }

                // Scrollable bodies
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailsSection(title = "Personality & Trait Core", body = entity.personality, color = AmethystPrimary)
                    DetailsSection(title = "Relationships & Affinity", body = entity.relationships, color = Color(0xFFFF7BB0))
                    DetailsSection(title = "Destiny & Career Guidance", body = entity.career, color = AstralSecondary)
                    DetailsSection(title = "Daily Practical Intuition", body = entity.dailyGuidance, color = ZenithTertiary)

                    if (elementsList.isNotEmpty()) {
                        Column {
                            Text(
                                text = "LUCKY ELEMENT CHIPS",
                                color = AstralSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                elementsList.forEach { element ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AmethystPrimary.copy(alpha = 0.1f))
                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                    ) {
                                        Text(element, color = CosmicWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Call to actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StellarCardBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("BACK", color = SoftStellar, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onToggleFavorite()
                            onDismiss() // Close modal after toggling so state updates lists clean
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (entity.isFavorite) Color(0x33FF7BB0) else AmethystPrimary
                        )
                    ) {
                        val label = if (entity.isFavorite) "UNFAVORITE" else "BOOKMARK IN HISTORY"
                        Text(label, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsSection(title: String, body: String, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                color = CosmicWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            color = CosmicWhite.copy(alpha = 0.82f),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

// --- TAB 3: THE MANUAL / EDUCATION SCREEN ---
@Composable
fun ManualScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Astromancy Line Manual",
                    color = CosmicWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Unlock ancient palm readings directories and understand the structural lines.",
                    color = SoftStellar,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ManualCard(
                    title = "The Heart Line (Anatomy & Empathy)",
                    subtitle = "Governs feelings, relationships, and romance boundaries",
                    description = "Positioned across the upper hand palm, starting below the pinkie and curving towards index finger. It maps emotional attachment systems, sensitivity ratios, and how openly you receive and output cosmic love energy.",
                    lineSymbol = "❤",
                    color = Color(0xFFFF7BB0),
                    meaning = "A long sweeping curve near index finger points to generous, passionate giving. A short straight line highlights pragmatic self-preservation."
                )

                ManualCard(
                    title = "The Head Line (Anatomy & Cognition)",
                    subtitle = "Traces concentration indexes, wisdom capacity, and logic",
                    description = "Originates above the thumb and sweeps diagonally cutting through the palm center. It correlates directly to cognitive strength, analytical capacity, memory depth, and how the mind processes complex structures.",
                    lineSymbol = "🧠",
                    color = AmethystPrimary,
                    meaning = "A deep down-sloped curve suggests exceptional creative storytelling and abstract arts. A clean horizontal straight line points to strict objective systems design."
                )

                ManualCard(
                    title = "The Life Line (Anatomy & Vitality)",
                    subtitle = "Underlies physical constitution, grounding, and changes",
                    description = "A beautiful semi-circle enclosing the thumb base (Venus Mount). It represents raw vitality vectors, grounding in physical earth, life longevity stamina, and monumental shifts (re-locations, shifts). Contrary to myth, it doesn't represent date of death, but quality of physical energy.",
                    lineSymbol = "⚡",
                    color = AstralSecondary,
                    meaning = "An expansive loop wrapping far around indicates energetic presence, high endurance, and robust immune strength. High proximity to thumb signals exhaustion risks."
                )

                ManualCard(
                    title = "The Destiny Line (Path & External Impact)",
                    subtitle = "Tracks career callings, goals, and fortune structures",
                    description = "Runs vertically starting near the wrist rising up central palm valleys toward Saturn (middle) mount. It denotes external alignment, professional focus stability, and when external fortune meets internal grit.",
                    lineSymbol = "✦",
                    color = ZenithTertiary,
                    meaning = "A clean ascending vertical trunk shows clear destiny early from youth. A missing line points to dynamic multi-hyphenate path where you design your own coordinates!"
                )
            }
        }
    }
}

@Composable
fun ManualCard(
    title: String,
    subtitle: String,
    description: String,
    lineSymbol: String,
    color: Color,
    meaning: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = StellarCardBg),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ZenitThemeBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(color.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = lineSymbol, color = color, fontSize = 22.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        color = CosmicWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = SoftStellar,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = description,
                color = CosmicWhite.copy(alpha = 0.8f),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Justify
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeepSpaceBg)
                    .border(BorderStroke(1.dp, color.copy(alpha = 0.2f)), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "ASTRO INTERPRETATION SUMMARY",
                        color = color,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = meaning,
                        color = CosmicWhite.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

// Border styling constant
val ZenitThemeBorder = AmethystPrimary.copy(alpha = 0.12f)
val ColorBorderGradient = Brush.verticalGradient(listOf(AmethystPrimary.copy(alpha = 0.2f), Color.Transparent))
