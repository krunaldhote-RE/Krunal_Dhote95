package com.example.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import kotlinx.coroutines.launch

// ---------- Brand Assets & Styling Constants ----------
val SlateDarkBg = Color(0xFFFDF8F7)
val DarkGlassBody = Color(0xFFFFFFFF)
val DarkGlassBorder = Color(0x66CAC4D0)
val LightGlassBody = Color(0xFFF7F2FA)

val BrandCoral = Color(0xFF6750A4)
val BrandOrange = Color(0xFFB3261E)
val BrandGreen = Color(0xFF4FBE5F)

val LinearBrandBrush = Brush.linearGradient(
    colors = listOf(BrandCoral, BrandOrange, BrandGreen)
)

// Helper to decode Base64 string to a Compose ImageBitmap
fun decodeBase64ToBitmap(base64Str: String?): ImageBitmap? {
    if (base64Str.isNullOrBlank()) return null
    return try {
        val cleanBase64 = base64Str.substringAfter("base64,")
        val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        bitmap?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

// Custom Glassmorphic Card styled for the Professional Polish design
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(DarkGlassBody)
            .border(1.dp, DarkGlassBorder, RoundedCornerShape(24.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(16.dp)
    ) {
        Column {
            content()
        }
    }
}

// Glowing Custom Arc Ring for biometric/health score tracking
@Composable
fun ProgressRing(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    strokeWidth: Dp = 6.dp,
    textColor: Color = Color(0xFF1D1B20),
    labelColor: Color = Color(0xFF49454F),
    customBrush: Brush? = null
) {
    val defaultBrush = Brush.sweepGradient(
        colors = listOf(BrandCoral, BrandOrange, BrandGreen, BrandCoral)
    )
    val ringBrush = customBrush ?: defaultBrush

    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size)) {
                // Background outline ring
                drawCircle(
                    color = Color(0xFFCAC4D0).copy(alpha = 0.25f),
                    radius = (size.toPx() - strokeWidth.toPx()) / 2f,
                    style = Stroke(width = strokeWidth.toPx())
                )

                // Sweep progress arc
                val sweepAngle = (value.toFloat() / 100f) * 360f
                drawArc(
                    brush = ringBrush,
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$value",
                color = textColor,
                fontSize = if (size > 70.dp) 18.sp else 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = label,
            color = labelColor,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

// Badge view
@Composable
fun PrimaryBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(LightGlassBody)
            .border(0.5.dp, DarkGlassBorder, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

enum class ScreenTab {
    HOME, REPORTS, NUTRITION, FITNESS, COACH, PROFILE
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun CrazyDietAppShell(viewModel: HealthViewModel) {
    val activeTabState = remember { mutableStateOf(ScreenTab.HOME) }
    val profileState by viewModel.profile.collectAsState()
    val reportState by viewModel.report.collectAsState()
    val chatState by viewModel.chatMessages.collectAsState()
    val preferencesState by viewModel.preferences.collectAsState()

    val context = LocalContext.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDarkBg),
        containerColor = SlateDarkBg,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFFF3EDF7),
                tonalElevation = 8.dp,
                modifier = Modifier.border(0.5.dp, Color(0xFFCAC4D0).copy(alpha = 0.2f))
            ) {
                listOf(
                    Triple(ScreenTab.HOME, "Home", Icons.Default.Home),
                    Triple(ScreenTab.REPORTS, "Reports", Icons.Default.List),
                    Triple(ScreenTab.NUTRITION, "Nutrition", Icons.Default.Info),
                    Triple(ScreenTab.FITNESS, "Fitness", Icons.Default.Star),
                    Triple(ScreenTab.COACH, "Coach", Icons.Default.Face),
                    Triple(ScreenTab.PROFILE, "Profile", Icons.Default.AccountCircle)
                ).forEach { (tab, label, icon) ->
                    val isSelected = activeTabState.value == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { activeTabState.value = tab },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) Color(0xFF21005D) else Color(0xFF1D1B20).copy(alpha = 0.6f)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF21005D) else Color(0xFF1D1B20).copy(alpha = 0.6f)
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color(0xFFE8DEF8)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color.White.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rounded Logo Icon in Soft Pink
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFD8E4)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Logo",
                        tint = Color(0xFF31111D),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "CrazyDiet",
                    color = Color(0xFF1D1B20),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-0.5).sp
                )
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Top-Right User Avatar Badge with initials
                val initials = if (profileState.name.isNotBlank()) {
                    profileState.name.trim().split("\\s+".toRegex()).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("").take(2)
                } else "JD"
                
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEADDFF))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color(0xFF21005D),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = activeTabState.value,
                    transitionSpec = {
                        slideInHorizontally { width -> -width } + fadeIn() with
                                slideOutHorizontally { width -> width } + fadeOut()
                    }
                ) { targetScreen ->
                    when (targetScreen) {
                        ScreenTab.HOME -> HomeScreen(
                            profile = profileState,
                            report = reportState,
                            onTabNavigate = { activeTabState.value = it },
                            onUploadClick = { activeTabState.value = ScreenTab.REPORTS }
                        )
                        ScreenTab.REPORTS -> ReportsScreen(
                            viewModel = viewModel,
                            report = reportState
                        )
                        ScreenTab.NUTRITION -> NutritionScreen(
                            viewModel = viewModel,
                            preferences = preferencesState,
                            report = reportState
                        )
                        ScreenTab.FITNESS -> FitnessScreen(
                            viewModel = viewModel,
                            preferences = preferencesState
                        )
                        ScreenTab.COACH -> CoachScreen(
                            viewModel = viewModel,
                            messages = chatState
                        )
                        ScreenTab.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            profile = profileState
                        )
                    }
                }
            }
        }
    }
}

// ==================== SCREEN IMPLS ====================

@Composable
fun HomeScreen(
    profile: UserProfile,
    report: HealthReport?,
    onTabNavigate: (ScreenTab) -> Unit,
    onUploadClick: () -> Unit
) {
    val scores = if (report != null) {
        // High scores since report is loaded
        listOf("Health" to 78, "Energy" to 64, "Sleep" to 71, "Stress" to 58, "Fitness" to 69)
    } else {
        // Baseline low scores
        listOf("Health" to 55, "Energy" to 55, "Sleep" to 55, "Stress" to 55, "Fitness" to 55)
    }

    val healthScore = scores.first().second

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        // Header info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Welcome back,", color = Color(0xFF1D1B20).copy(alpha = 0.5f), fontSize = 14.sp)
                Text(
                    text = if (profile.name.isNotBlank()) profile.name else "Friend",
                    color = Color(0xFF1D1B20),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Interactive Avatar
            val imgBitmap = remember(profile.photoBase64) { decodeBase64ToBitmap(profile.photoBase64) }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEADDFF))
                    .border(2.dp, Color.White, CircleShape)
                    .clickable { onTabNavigate(ScreenTab.PROFILE) },
                contentAlignment = Alignment.Center
            ) {
                if (imgBitmap != null) {
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = "Profile Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = (if (profile.name.isNotBlank()) profile.name else "U").take(1).uppercase(),
                        color = Color(0xFF21005D),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        PrimaryBadge(
            text = if (report != null) "📊 Powered by your latest blood report" else "⚠️ Powered by baseline profile values"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Main Health Score overview styled exactly like the Professional Polish HTML Design
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFE8DEF8))
                .border(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ProgressRing(
                    value = healthScore,
                    label = "Health Score",
                    size = 96.dp,
                    strokeWidth = 8.dp,
                    textColor = Color(0xFF21005D),
                    labelColor = Color(0xFF49454F)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (report != null) "Biomarkers recommendation" else "Baseline analysis",
                            color = Color(0xFF21005D),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (report != null) {
                            "Your Vitamin D and Ferritin are Low — likely causing fatigue. LDL cholesterol is creeping up. Targeted dietary choices now will yield substantial metabolic improvement."
                        } else {
                            "This is a baseline view generated from your profile. Upload/log a bio-medical lab report for precise, customized biomarker plans!"
                        },
                        color = Color(0xFF49454F),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4 sub scores
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            scores.drop(1).forEach { (lbl, valState) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DarkGlassBody)
                        .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ProgressRing(value = valState, label = lbl, size = 56.dp, strokeWidth = 4.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (report == null) {
            // Prominent actions
            Button(
                onClick = onUploadClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LinearBrandBrush)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Upload Your First Blood Report",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Priority Actions
        Text(
            text = "Daily Priority Actions",
            color = Color(0xFF1D1B20),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        listOf(
            Triple("restaurant", "🍳 Add a Vitamin D-rich breakfast today", "Aided by cheese, egg yolk or custom food"),
            Triple("sunny", "🧘 10-Min mobility stretching flow before bed", "To reduce stress scores & improve resting sleep"),
            Triple("fitness_center", "💧 Log today's active water intake", "Aim for 3.2 liters minimum")
        ).forEach { (iconTheme, act, desc) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF7F2FA))
                    .border(0.5.dp, Color(0xFFCAC4D0).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading white circle with M3 purple tinted action icon
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    val vectorIcon = when (iconTheme) {
                        "restaurant" -> Icons.Default.Info
                        "sunny" -> Icons.Default.Favorite
                        else -> Icons.Default.Check
                    }
                    Icon(
                        imageVector = vectorIcon,
                        contentDescription = iconTheme,
                        tint = Color(0xFF6750A4),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = act, color = Color(0xFF1D1B20), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = desc, color = Color(0xFF49454F), fontSize = 11.sp)
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Chevron Right",
                    tint = Color(0xFFCAC4D0),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ReportsScreen(
    viewModel: HealthViewModel,
    report: HealthReport?
) {
    val loadingState by viewModel.uploadingState.collectAsState()

    val biomarkers = listOf(
        Triple("Vitamin D", report?.vitDVal ?: 18.0, report?.vitDStatus ?: "Low"),
        Triple("HbA1c", report?.hbA1cVal ?: 5.4, report?.hbA1cStatus ?: "Normal"),
        Triple("LDL Cholesterol", report?.ldlVal ?: 142.0, report?.ldlStatus ?: "Borderline High"),
        Triple("Ferritin", report?.ferritinVal ?: 22.0, report?.ferritinStatus ?: "Low"),
        Triple("TSH (Thyroid)", report?.tshVal ?: 3.1, report?.tshStatus ?: "Normal"),
        Triple("Hemoglobin", report?.hemoglobinVal ?: 13.2, report?.hemoglobinStatus ?: "Slightly Low")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Blood Biomarkers",
            color = Color(0xFF1D1B20),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Keep tabs on physical biomarkers that map straight to physical fatigue & energy cycles.",
            color = Color(0xFF49454F),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        if (loadingState != null) {
            GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = BrandCoral,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = loadingState ?: "Reading document...",
                        color = Color(0xFF1D1B20),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (report == null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Report Alert",
                        tint = BrandOrange,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "No Biomarkers Lab Report Detected",
                        color = Color(0xFF1D1B20),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "To get targeted diet adjustments, run our mock AI scanner of your diagnostic blood panel report.",
                        color = Color(0xFF49454F),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Button(
                        onClick = { viewModel.startUploadJob() },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Scan Blood Report", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Report loaded info
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "REPORT EXTRACTION DATE", color = Color(0xFF49454F), fontSize = 10.sp)
                        Text(text = report.date, color = Color(0xFF1D1B20), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { viewModel.deleteReport() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Scan New Report", tint = Color(0xFF1D1B20).copy(alpha = 0.6f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Map each biomarker
            biomarkers.forEach { (name, value, status) ->
                val statusColor = when (status) {
                    "Normal" -> Color(0xFF316930) // standard stable green
                    "Low", "Slightly Low" -> BrandOrange
                    else -> BrandCoral
                }

                // Compute progress percentage
                val progressPct = when (name) {
                    "Vitamin D" -> (value / 50.0).coerceIn(0.1, 1.0)
                    "HbA1c" -> (value / 8.0).coerceIn(0.1, 1.0)
                    "LDL Cholesterol" -> (value / 200.0).coerceIn(0.1, 1.0)
                    "Ferritin" -> (value / 150.0).coerceIn(0.1, 1.0)
                    "TSH (Thyroid)" -> (value / 6.0).coerceIn(0.1, 1.0)
                    "Hemoglobin" -> (value / 18.0).coerceIn(0.1, 1.0)
                    else -> 0.5
                }

                GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = name, color = Color(0xFF1D1B20), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = status, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCAC4D0).copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressPct.toFloat())
                                .clip(CircleShape)
                                .background(LinearBrandBrush)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Current Value: $value" + when(name) {
                            "Vitamin D", "Ferritin" -> " ng/mL"
                            "HbA1c" -> "%"
                            "LDL Cholesterol" -> " mg/dL"
                            "TSH (Thyroid)" -> " mIU/L"
                            "Hemoglobin" -> " g/dL"
                            else -> ""
                        },
                        color = Color(0xFF49454F),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { viewModel.startUploadJob() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "Scan New Report", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun NutritionScreen(
    viewModel: HealthViewModel,
    preferences: UserPreferences,
    report: HealthReport?
) {
    val mealPlans = mapOf(
        "veg" to Triple("Vegetarian Diet Plan", 1850, mapOf(
            "Breakfast" to "🍳 Iron-boost poha cooked with crunchy peanuts & fresh lemon squeeze.",
            "Lunch" to "🥗 Creamy Paneer & spinach bowl served alongside fiber-rich brown rice.",
            "Dinner" to "🍲 Home-styled hot Moong dal khichdi finished with warm pure ghee.",
            "Snack" to "🍿 Spicy roasted brown chana and a tall cold glass of refreshing buttermilk."
        )),
        "nonveg" to Triple("Non-Vegetarian Diet Plan", 2050, mapOf(
            "Breakfast" to "🥚 Soft egg bhurji (scramble) paired with multi-grain sourdough toast.",
            "Lunch" to "🍗 Herb grilled chicken salad, boiled quinoa & sautéed mixed vegetables.",
            "Dinner" to "🐟 Rich ocean fish pan curry paired with freshly steamed jasmine rice.",
            "Snack" to "🥚 Two organic soft boiled eggs and a handful of roasted almonds."
        )),
        "vegan" to Triple("100% Vegan Diet Plan", 1750, mapOf(
            "Breakfast" to "🌱 Tofu scramble heavily sautéed with baby spinach, tomatoes and seeds.",
            "Lunch" to "🥗 High-protein chickpea & kale green salad with creamy tahini dressing.",
            "Dinner" to "🥣 Red lentil stew (soup) served with warm whole-wheat soft roti.",
            "Snack" to "🥜 Roasted mixed nuts (cashews, walnuts, almonds) and organic sweet dates."
        )),
        "fatloss" to Triple("Calorie Deficit / Fat Loss", 1400, mapOf(
            "Breakfast" to "🥣 Rolled oats cooked with blueberries, cinnamon and chia seeds.",
            "Lunch" to "🥗 Garden-fresh grilled veggie salad loaded with organic lemon hummus.",
            "Dinner" to "🍜 Warm clear vegetable bone broth and steamed mung dal sprouts.",
            "Snack" to "🍵 Loose leaf organic green tea served with mineral salt cucumber sticks."
        ))
    )

    val activeDiet = preferences.selectedDiet
    val currentPlan = mealPlans[activeDiet] ?: mealPlans["veg"]!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Nutrition Optimizer",
            color = Color(0xFF1D1B20),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        PrimaryBadge(
            text = if (report != null) "✨ Calibrated to low iron & D biomarkers" else "🔮 Guided by profile selections"
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Diet Selector Pill Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "veg" to "Vegetarian",
                "nonveg" to "Non-Veg",
                "vegan" to "Vegan",
                "fatloss" to "Fat Loss"
            ).forEach { (key, name) ->
                val isActive = activeDiet == key
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isActive) BrandCoral else Color.White)
                        .border(
                            0.5.dp,
                            if (isActive) Color.Transparent else DarkGlassBorder,
                            CircleShape
                        )
                        .clickable { viewModel.saveDietPreference(key) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = name,
                        color = if (isActive) Color.White else Color(0xFF1D1B20),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Target display card
        GlassCard(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.3f), RoundedCornerShape(24.dp))) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "CURRENT PLAN TYPE", color = Color(0xFF49454F), fontSize = 10.sp)
                    Text(text = currentPlan.first, color = Color(0xFF1D1B20), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "TARGET INTAKE", color = Color(0xFF49454F), fontSize = 10.sp)
                    Text(text = "${currentPlan.second} Kcal", color = BrandOrange, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Meal breakdown
        currentPlan.third.forEach { (meal, info) ->
            GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(
                    text = meal.uppercase(),
                    color = BrandCoral,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = info, color = Color(0xFF1D1B20), fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun FitnessScreen(
    viewModel: HealthViewModel,
    preferences: UserPreferences
) {
    val workouts = mapOf(
        "home" to listOf(
            "Bodyweight Squats" to "3 Sets x 15 Reps",
            "Core Push-Ups" to "3 Sets x 12 Reps",
            "Duration Forearm Plank" to "3 Sets x 45 Secs",
            "High climbers" to "3 Sets x 20 Reps"
        ),
        "gym" to listOf(
            "Flat Dumbbell Bench press" to "4 Sets x 10 Reps",
            "Wide lat pulldowns" to "4 Sets x 12 Reps",
            "Angled weight leg press" to "3 Sets x 15 Reps",
            "Mid cable seating rows" to "4 Sets x 12 Reps"
        ),
        "walking" to listOf(
            "Outdoor Brisk Jogging/Walking" to "30 Minutes active",
            "HIIT Incline Hill climb" to "15 Minutes active",
            "Whole-body cooldown flexibility stretches" to "10 Minutes passive"
        ),
        "mobility" to listOf(
            "Hip opener yoga postures" to "5 Minutes active",
            "Spinal cat-cow flows" to "5 Minutes active",
            "Trapezius shoulder rolls" to "3 Minutes active",
            "Hamstring stretch & release" to "5 Minutes active"
        )
    )

    val activePlan = preferences.selectedFitnessPlan
    val lists = workouts[activePlan] ?: workouts["home"]!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Fitness Routines",
            color = Color(0xFF1D1B20),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Engage in daily localized muscle stimulation to raise core metabolic fitness index.",
            color = Color(0xFF49454F),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Workout Selector Pill Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "home" to "🏠 Home Workouts",
                "gym" to "🏋️ Gym Routines",
                "walking" to "🚶 Brisk Walking",
                "mobility" to "🤸 Mobility Flow"
            ).forEach { (key, name) ->
                val isActive = activePlan == key
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isActive) BrandGreen else Color.White)
                        .border(
                            0.5.dp,
                            if (isActive) Color.Transparent else DarkGlassBorder,
                            CircleShape
                        )
                        .clickable { viewModel.saveFitnessPlanPreference(key) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = name,
                        color = if (isActive) Color.White else Color(0xFF1D1B20),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Workout actions layout
        lists.forEach { (title, repetition) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(BrandGreen.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play Exercise", tint = BrandGreen, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = title, color = Color(0xFF1D1B20), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(text = repetition, color = Color(0xFF49454F), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun CoachScreen(
    viewModel: HealthViewModel,
    messages: List<ChatMessage>
) {
    val isSending by viewModel.isChatSending.collectAsState()
    var inputVal by remember { mutableStateOf("") }
    var apiKeyVal by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Automatically scroll to the end on new messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Upper API Key override config input
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "⚡ Gemini Flash Live API (Optional Override)",
                color = Color(0xFF6750A4),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = apiKeyVal,
                onValueChange = { apiKeyVal = it },
                placeholder = { Text("Paste custom key to bypass default preset responses", fontSize = 10.sp, color = Color(0xFF49454F).copy(alpha = 0.6f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20), fontSize = 11.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedBorderColor = Color(0xFFCAC4D0).copy(alpha = 0.5f),
                    focusedBorderColor = BrandCoral.copy(alpha = 0.5f)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scrollable Chat Message Stack
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .wrapContentWidth(if (isUser) Alignment.End else Alignment.Start)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp
                                )
                            )
                            .then(
                                if (isUser) Modifier.background(LinearBrandBrush)
                                else Modifier
                                    .background(Color.White)
                                    .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (isUser) Color.White else Color(0xFF1D1B20),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = if (isUser) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text(text = "Thinking…", color = Color(0xFF49454F), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Suggestions pill buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Explain my last report",
                "Adjust my nutrition plan",
                "How can I boost iron naturally?",
                "Suggest a workout for energy"
            ).forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(LightGlassBody)
                        .border(0.5.dp, DarkGlassBorder, CircleShape)
                        .clickable {
                            viewModel.sendChatMessage(suggestion, apiKeyVal)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = suggestion, color = Color(0xFF6750A4), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Input container box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputVal,
                onValueChange = { inputVal = it },
                placeholder = { Text("Ask CrazyDiet AI...", color = Color(0xFF49454F).copy(alpha = 0.6f), fontSize = 13.sp) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3,
                textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20), fontSize = 13.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (inputVal.isNotBlank() && !isSending) {
                        viewModel.sendChatMessage(inputVal, apiKeyVal)
                        inputVal = ""
                        keyboardController?.hide()
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedBorderColor = DarkGlassBorder,
                    focusedBorderColor = BrandCoral
                )
            )

            Button(
                onClick = {
                    if (inputVal.isNotBlank() && !isSending) {
                        viewModel.sendChatMessage(inputVal, apiKeyVal)
                        inputVal = ""
                        keyboardController?.hide()
                    }
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(LinearBrandBrush)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "Send Message", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    viewModel: HealthViewModel,
    profile: UserProfile
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editName by remember(profile.name) { mutableStateOf(profile.name) }
    var editHeight by remember(profile.height) { mutableStateOf(profile.height?.toString() ?: "") }
    var editWeight by remember(profile.weight) { mutableStateOf(profile.weight?.toString() ?: "") }
    var editBloodGroup by remember(profile.bloodGroup) { mutableStateOf(profile.bloodGroup) }
    var editExercise by remember(profile.exercise) { mutableStateOf(profile.exercise) }
    var editAllergies by remember(profile.allergies) { mutableStateOf(profile.allergies) }
    var editConditions by remember(profile.conditions) { mutableStateOf(profile.conditions) }
    var editPhotoBase64 by remember(profile.photoBase64) { mutableStateOf(profile.photoBase64) }

    // Live calculations
    val calculatedBmi = remember(editHeight, editWeight) {
        val h = editHeight.toDoubleOrNull()
        val w = editWeight.toDoubleOrNull()
        if (h != null && w != null && h > 0) {
            String.format("%.1f", w / ((h / 100.0) * (h / 100.0)))
        } else {
            "—"
        }
    }

    // Photo picker launcher
    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    try {
                        val base64 = context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bytes = stream.readBytes()
                            val prefix = "data:image/jpeg;base64,"
                            prefix + Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                        if (base64 != null) {
                            editPhotoBase64 = base64
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error setting profile photo", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Your Profile",
            color = Color(0xFF1D1B20),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Synchronize biological details to dynamically adapt biometric health scoring graphs.",
            color = Color(0xFF49454F),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // Photo Picker Avatar Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val imgBitmap = remember(editPhotoBase64) { decodeBase64ToBitmap(editPhotoBase64) }
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, BrandCoral, CircleShape)
                    .clickable {
                        photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (imgBitmap != null) {
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = "Edit Avatar Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "Add Avatar Icon",
                        tint = BrandCoral,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Text(
                text = "Tap to update photo",
                color = Color(0xFF49454F),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Live calculation indicator boxes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "CALCULATED BMI", color = Color(0xFF49454F), fontSize = 10.sp)
                    Text(text = calculatedBmi, color = Color(0xFF1D1B20), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(0.5.dp, DarkGlassBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "BLOOD TYPE", color = Color(0xFF49454F), fontSize = 10.sp)
                    Text(text = if (editBloodGroup.isNotBlank()) editBloodGroup else "—", color = Color(0xFF1D1B20), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input forms
        Text(text = "FULL NAME", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = editName,
            onValueChange = { editName = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedBorderColor = Color(0xFFCAC4D0),
                focusedBorderColor = BrandCoral
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "HEIGHT (CM)", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = editHeight,
                    onValueChange = { editHeight = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.padding(vertical = 4.dp),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFCAC4D0),
                        focusedBorderColor = BrandCoral
                    )
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "WEIGHT (KG)", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = editWeight,
                    onValueChange = { editWeight = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.padding(vertical = 4.dp),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFCAC4D0),
                        focusedBorderColor = BrandCoral
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Blood Group manual selectors
        Text(text = "SELECT BLOOD GROUP", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-").forEach { bg ->
                val isActive = editBloodGroup == bg
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isActive) BrandCoral else Color.White)
                        .border(
                            0.5.dp,
                            if (isActive) Color.Transparent else DarkGlassBorder,
                            CircleShape
                        )
                        .clickable { editBloodGroup = bg }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(text = bg, color = if (isActive) Color.White else Color(0xFF1D1B20), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Weekly Activity manual selector buttons
        Text(text = "WEEKLY EXERCISE TIME", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            listOf(
                "None" to "No routine exercise",
                "Light (<2 hrs)" to "Light stretching & easy walks",
                "Moderate (2-4 hrs)" to "Structured runs & bodyweight workouts",
                "Active (4-6 hrs)" to "High-volume gym athletic patterns",
                "Athlete (6+ hrs)" to "Elite fitness active competitor standards"
            ).forEach { (lbl, det) ->
                val isActive = editExercise == lbl
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) BrandGreen.copy(alpha = 0.15f) else Color.White)
                        .border(
                            0.5.dp,
                            if (isActive) BrandGreen else DarkGlassBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { editExercise = lbl }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isActive,
                        onClick = { editExercise = lbl },
                        colors = RadioButtonDefaults.colors(selectedColor = BrandGreen, unselectedColor = Color(0xFFCAC4D0))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = lbl, color = Color(0xFF1D1B20), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(text = det, color = Color(0xFF49454F), fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = "KNOWN FOOD ALLERGIES", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = editAllergies,
            onValueChange = { editAllergies = it },
            placeholder = { Text("e.g. peanuts, dairy, shellfish...", color = Color(0xFF49454F).copy(alpha = 0.6f), fontSize = 12.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedBorderColor = Color(0xFFCAC4D0),
                focusedBorderColor = BrandCoral
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = "EXISTING CHRONIC CONDITIONS", color = Color(0xFF6750A4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = editConditions,
            onValueChange = { editConditions = it },
            placeholder = { Text("e.g. thyroid, diabetes, hypertension...", color = Color(0xFF49454F).copy(alpha = 0.6f), fontSize = 12.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = Color(0xFF1D1B20)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedBorderColor = Color(0xFFCAC4D0),
                focusedBorderColor = BrandCoral
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Save Button with linear gradient
        Button(
            onClick = {
                val h = editHeight.toDoubleOrNull()
                val w = editWeight.toDoubleOrNull()
                viewModel.saveProfile(
                    name = editName,
                    height = h,
                    weight = w,
                    bloodGroup = editBloodGroup,
                    exercise = editExercise,
                    allergies = editAllergies,
                    conditions = editConditions,
                    photoBase64 = editPhotoBase64
                )
                Toast.makeText(context, "Fitness Profile Synchronized!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LinearBrandBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save Profile",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
