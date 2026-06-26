package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Complaint
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.ComplaintViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                PankajEnterprisesApp()
            }
        }
    }
}

// Global Intent Helpers
fun makePhoneCall(context: Context, phoneNumber: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phoneNumber")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open phone dialer", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsAppChat(context: Context, phoneNumber: String, message: String = "") {
    try {
        val cleanNumber = phoneNumber.replace("+", "").replace(" ", "")
        val url = "https://api.whatsapp.com/send?phone=91$cleanNumber&text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(url)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not launch WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

// Native image loader helper (safe local photo rendering)
fun loadUriToBitmap(context: Context, uriString: String?): Bitmap? {
    if (uriString == null) return null
    return try {
        val uri = Uri.parse(uriString)
        if (Build.VERSION.SDK_INT < 28) {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        } else {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        }
    } catch (e: Exception) {
        null
    }
}

@Composable
fun PankajEnterprisesApp(
    viewModel: ComplaintViewModel = viewModel()
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Handle system back navigation nicely
    BackHandler(enabled = currentScreen != AppScreen.SPLASH) {
        val handled = viewModel.navigateBack()
        if (!handled) {
            // Minimize or exit app if we are back on Home
            val startMain = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(startMain)
        }
    }

    val isMainTab = currentScreen == AppScreen.HOME ||
            currentScreen == AppScreen.MY_COMPLAINTS ||
            currentScreen == AppScreen.AMC_SERVICES ||
            currentScreen == AppScreen.ABOUT_COMPANY

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BrandDarkNavy,
        bottomBar = {
            if (isMainTab) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                ) {
                    StickyEmergencyButton { makePhoneCall(context, "9763630171") }
                    Spacer(modifier = Modifier.height(4.dp))
                    BentoBottomNavigation(currentScreen = currentScreen) { target ->
                        viewModel.navigateTo(target)
                    }
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessLow)) togetherWith
                        fadeOut(animationSpec = spring(stiffness = Spring.StiffnessLow))
            },
            label = "screen_transitions"
        ) { screen ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (screen != AppScreen.SPLASH) Modifier.padding(innerPadding) else Modifier
                    )
            ) {
                when (screen) {
                    AppScreen.SPLASH -> SplashScreen {
                        viewModel.navigateTo(AppScreen.HOME)
                    }
                    AppScreen.HOME -> HomeScreen(viewModel)
                    AppScreen.REGISTER_COMPLAINT -> RegisterComplaintScreen(viewModel)
                    AppScreen.MY_COMPLAINTS -> MyComplaintsScreen(viewModel)
                    AppScreen.AMC_SERVICES -> AMCServicesScreen(viewModel)
                    AppScreen.WHY_CHOOSE_US -> WhyChooseUsScreen(viewModel)
                    AppScreen.ABOUT_COMPANY -> AboutUsScreen(viewModel)
                    AppScreen.CONTACT_US -> ContactUsScreen(viewModel)
                    AppScreen.FAQS -> FAQsScreen(viewModel)
                    AppScreen.PRIVACY_POLICY -> PrivacyPolicyScreen(viewModel)
                    AppScreen.TERMS_CONDITIONS -> TermsConditionsScreen(viewModel)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STICKY BOTTOM ACTIONS & TAB BAR
// -------------------------------------------------------------
@Composable
fun StickyEmergencyButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BrandElectricYellow)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Phone,
            contentDescription = "Emergency Call",
            tint = BrandDarkNavy,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "EMERGENCY: 9763630171",
            color = BrandDarkNavy,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun BentoBottomNavigation(
    currentScreen: AppScreen,
    onTabSelected: (AppScreen) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BentoTabBarBg)
            .drawBehind {
                drawLine(
                    color = GlassBorder,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tabs = listOf(
            TabItem("Home", Icons.Default.Home, AppScreen.HOME),
            TabItem("Activity", Icons.Default.List, AppScreen.MY_COMPLAINTS),
            TabItem("Services", Icons.Default.Settings, AppScreen.AMC_SERVICES),
            TabItem("Profile", Icons.Default.Person, AppScreen.ABOUT_COMPANY)
        )

        tabs.forEach { tab ->
            val isActive = currentScreen == tab.screen
            val tintColor = if (isActive) BrandElectricYellow else Color(0x66FFFFFF)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onTabSelected(tab.screen) }
                    .padding(horizontal = 12.dp)
                    .testTag("tab_${tab.label.lowercase()}")
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = tintColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tab.label,
                    color = tintColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

data class TabItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val screen: AppScreen)

// -------------------------------------------------------------
// 1. SPLASH SCREEN WITH PREMIUM DYNAMIC GLOW & LIGHTNING FLICKER
// -------------------------------------------------------------
@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2500)
        onAnimationFinished()
    }

    val scale by animateFloatAsState(
        targetValue = 1.05f,
        animationSpec = tween(durationMillis = 2500, easing = EaseOutQuad),
        label = "logo_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "lightning_flicker")
    val lightningAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1200
                0.3f at 0
                1.0f at 200
                0.4f at 250
                1.0f at 300
                0.3f at 400
                0.9f at 600
                0.4f at 650
                1.0f at 700
                0.5f at 1000
            },
            repeatMode = RepeatMode.Reverse
        ),
        label = "lightning_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(BrandNavyBlue, BrandDarkNavy),
                    center = Offset.Unspecified,
                    radius = 1200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        PankajEnterprisesLogo(
            isDarkBg = true,
            showText = true,
            showTagline = true,
            scale = scale,
            lightningAlpha = lightningAlpha,
            logoSizeDp = 130
        )
    }
}

// -------------------------------------------------------------
// 2. HOME SCREEN - BENTO GRID MASTERPIECE
// -------------------------------------------------------------
@Composable
fun HomeScreen(viewModel: ComplaintViewModel) {
    val context = LocalContext.current

    // Pulsating circle calculations
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // HEADER SECTION WITH GRADIENT BACKGROUND
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(BrandRoyalBlue.copy(alpha = 0.2f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Logo monogram side
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PankajEnterprisesLogo(
                                showText = false,
                                showTagline = false,
                                logoSizeDp = 40
                            )
                            Column {
                                Text(
                                    text = "Pankaj Enterprises",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandElectricYellow,
                                    letterSpacing = 1.5.sp
                                )
                                Text(
                                    text = "Electrical AMC Support",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        // Right Status Indicator
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandElectricYellow)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Welcome to Premium\nMaintenance.",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 30.sp,
                        color = BrandWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Har Bijli Ka Kaam, Hamari Zimmedari.",
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // EMERGENCY DIALER & CHAT BUTTONS ROW (Top Emergency Section)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Call Now (Deep Royal Blue Card)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandRoyalBlue)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .clickable { makePhoneCall(context, "9763630171") }
                        .padding(12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Dial Support",
                            tint = BrandElectricYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "24/7 SUPPORT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "Call Now",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandWhite
                            )
                        }
                    }
                }

                // WhatsApp Chat (Glassmorphic backdrop card)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            openWhatsAppChat(
                                context,
                                "9721467285",
                                "Hello Pankaj Enterprises, I need electrical AMC assistance."
                            )
                        }
                        .padding(12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "WhatsApp icon",
                            tint = BentoWhatsAppGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "WHATSAPP",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.4f)
                            )
                            Text(
                                text = "Live Chat",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandWhite
                            )
                        }
                    }
                }
            }
        }

        // BENTO GRID ACTION CARD BLOCK
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                // ROW 1: (Register Complaint spanning 2 rows on left, and Status + Plans on right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Double-Height Card: Register Complaint
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BrandElectricYellow, BrandAmberYellow)
                                )
                            )
                            .clickable { viewModel.navigateTo(AppScreen.REGISTER_COMPLAINT) }
                            .padding(20.dp)
                            .testTag("btn_register_complaint")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = "Build icon",
                                    tint = BrandDarkNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "REGISTER\nCOMPLAINT",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 22.sp,
                                    color = BrandDarkNavy
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                // Pulsating Fast Track Badge
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.1f), RoundedCornerShape(100.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .drawBehind {
                                                drawCircle(
                                                    color = BrandRoyalBlue.copy(alpha = pulseAlpha),
                                                    radius = size.minDimension / 1.5f * pulseScale
                                                )
                                                drawCircle(
                                                    color = BrandRoyalBlue,
                                                    radius = size.minDimension / 2.5f
                                                )
                                            }
                                    )
                                    Text(
                                        text = "FAST TRACK",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandDarkNavy
                                    )
                                }
                            }
                        }
                    }

                    // Right column stack
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card 1: My Status
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassBg)
                                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                .clickable { viewModel.navigateTo(AppScreen.MY_COMPLAINTS) }
                                .padding(12.dp)
                                .testTag("btn_my_complaints")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandRoyalBlue.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = "My Tickets",
                                        tint = BrandElectricYellow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "MY STATUS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = BrandWhite
                                )
                            }
                        }

                        // Card 2: AMC Plans
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassBg)
                                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                .clickable { viewModel.navigateTo(AppScreen.AMC_SERVICES) }
                                .padding(12.dp)
                                .testTag("btn_amc_services")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandRoyalBlue.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "AMC",
                                        tint = BrandElectricYellow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "AMC PLANS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = BrandWhite
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ROW 2: (Square Info card + Wide FAQ card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Small Info / Star Badge Card (col-span-1)
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(90.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(BrandRoyalBlue.copy(alpha = 0.4f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .clickable { viewModel.navigateTo(AppScreen.WHY_CHOOSE_US) }
                            .padding(12.dp)
                            .testTag("btn_why_choose_us")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Why Us",
                                tint = BrandWhite.copy(alpha = 0.6f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Help & Support Center Card (col-span-3)
                    Box(
                        modifier = Modifier
                            .weight(2.9f)
                            .height(90.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.05f), BrandRoyalBlue.copy(alpha = 0.1f))
                                )
                            )
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .clickable { viewModel.navigateTo(AppScreen.CONTACT_US) }
                            .padding(14.dp)
                            .testTag("btn_contact_us")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(BrandElectricYellow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "?",
                                        fontWeight = FontWeight.Black,
                                        color = BrandDarkNavy,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = "Help & Support Center",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandWhite,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Arrow right",
                                tint = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // TRUST EXCLUSIVE OFFER SECTION
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassBg)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EXCLUSIVE OFFER",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandElectricYellow,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "AMC starting at ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandWhite
                            )
                            Text(
                                text = "₹100",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = BrandWhite
                            )
                            Text(
                                text = " /flat",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    // Simple Join Now chip button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(BrandElectricYellow)
                            .clickable { viewModel.navigateTo(AppScreen.WHY_CHOOSE_US) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "JOIN NOW",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = BrandDarkNavy
                        )
                    }
                }
            }
        }

        // FOOTER SPACER
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// -------------------------------------------------------------
// 3. REGISTER COMPLAINT FORM (SUBMITS TO ROOM & WHATSAPP)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterComplaintScreen(viewModel: ComplaintViewModel) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    val name by viewModel.formName.collectAsStateWithLifecycle()
    val mobile by viewModel.formMobile.collectAsStateWithLifecycle()
    val society by viewModel.formSociety.collectAsStateWithLifecycle()
    val building by viewModel.formBuilding.collectAsStateWithLifecycle()
    val wing by viewModel.formWing.collectAsStateWithLifecycle()
    val flat by viewModel.formFlat.collectAsStateWithLifecycle()
    val category by viewModel.formCategory.collectAsStateWithLifecycle()
    val description by viewModel.formDescription.collectAsStateWithLifecycle()
    val photoUri by viewModel.formPhotoUri.collectAsStateWithLifecycle()
    val priority by viewModel.formPriority.collectAsStateWithLifecycle()

    var showCategoryDialog by remember { mutableStateOf(false) }

    val categories = listOf(
        "Switch Problem", "Socket Problem", "Fan Repair", "Fan Installation",
        "Tube Light", "LED Light", "MCB Trip", "Wiring Fault", "Short Circuit",
        "Pump Problem", "Meter Room", "Parking Light", "Passage Light",
        "Lift Lobby", "Door Bell", "Common Area", "Other"
    )

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.formPhotoUri.value = uri.toString()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // SCREEN HEADER WITH BACK
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Register Complaint",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Takes less than 1 minute",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // FORM CARD
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandNavyBlue)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { viewModel.formName.value = it },
                    label = { Text("Customer Name *", color = BrandOffWhite.copy(alpha = 0.7f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = BrandWhite,
                        unfocusedTextColor = BrandWhite,
                        focusedBorderColor = BrandElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = BrandElectricYellow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_customer_name"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Mobile Input
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { viewModel.formMobile.value = it },
                    label = { Text("Mobile Number *", color = BrandOffWhite.copy(alpha = 0.7f)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = BrandWhite,
                        unfocusedTextColor = BrandWhite,
                        focusedBorderColor = BrandElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = BrandElectricYellow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_mobile"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Building Name
                OutlinedTextField(
                    value = building,
                    onValueChange = { viewModel.formBuilding.value = it },
                    label = { Text("Building Name *", color = BrandOffWhite.copy(alpha = 0.7f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = BrandWhite,
                        unfocusedTextColor = BrandWhite,
                        focusedBorderColor = BrandElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = BrandElectricYellow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_building"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Row for Wing & Flat Number
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = wing,
                        onValueChange = { viewModel.formWing.value = it },
                        label = { Text("Wing", color = BrandOffWhite.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = BrandWhite,
                            unfocusedTextColor = BrandWhite,
                            focusedBorderColor = BrandElectricBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = BrandElectricYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_wing"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = flat,
                        onValueChange = { viewModel.formFlat.value = it },
                        label = { Text("Flat Number *", color = BrandOffWhite.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = BrandWhite,
                            unfocusedTextColor = BrandWhite,
                            focusedBorderColor = BrandElectricBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = BrandElectricYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_flat"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Custom Category Selector Dropdown Button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCategoryDialog = true }
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Complaint Category *",
                        color = BrandElectricYellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (category.isEmpty()) "Select electrical issue category" else category,
                            color = if (category.isEmpty()) BrandOffWhite.copy(alpha = 0.5f) else BrandWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown icon",
                            tint = BrandWhite
                        )
                    }
                }

                // Complaint Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { viewModel.formDescription.value = it },
                    label = { Text("Complaint Details & Description *", color = BrandOffWhite.copy(alpha = 0.7f)) },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = BrandWhite,
                        unfocusedTextColor = BrandWhite,
                        focusedBorderColor = BrandElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = BrandElectricYellow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_description"),
                    shape = RoundedCornerShape(12.dp)
                )

                // PHOTO UPLOAD BLOCK
                Text(
                    text = "Upload Support Photo (Optional)",
                    color = BrandWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                if (photoUri == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassBg)
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add image",
                                tint = BrandElectricYellow
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Image from Gallery",
                                color = BrandOffWhite,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    val bitmap = loadUriToBitmap(context, photoUri)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassBg)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Thumbnail",
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .background(Color.Gray, RoundedCornerShape(8.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo uploaded successfully",
                                color = StatusSuccess,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Will be sent as helper attachment",
                                color = BrandOffWhite.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                        IconButton(
                            onClick = { viewModel.formPhotoUri.value = null }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Remove photo",
                                tint = StatusError
                            )
                        }
                    }
                }

                // PRIORITY SELECTOR
                Text(
                    text = "Set Repair Priority *",
                    color = BrandWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val priorities = listOf("Normal", "Urgent", "Emergency")
                    priorities.forEach { p ->
                        val isSelected = priority == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) {
                                        when (p) {
                                            "Normal" -> StatusSuccess.copy(alpha = 0.25f)
                                            "Urgent" -> BrandAmberYellow.copy(alpha = 0.25f)
                                            else -> StatusError.copy(alpha = 0.25f)
                                        }
                                    } else GlassBg
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSelected) {
                                        when (p) {
                                            "Normal" -> StatusSuccess
                                            "Urgent" -> BrandAmberYellow
                                            else -> StatusError
                                        }
                                    } else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.formPriority.value = p }
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p,
                                color = if (isSelected) {
                                    when (p) {
                                        "Normal" -> StatusSuccess
                                        "Urgent" -> BrandAmberYellow
                                        else -> StatusError
                                    }
                                } else BrandOffWhite.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // SUBMIT BUTTON
                Button(
                    onClick = {
                        keyboard?.hide()
                        if (name.isBlank() || mobile.isBlank() || building.isBlank() || flat.isBlank() || category.isBlank() || description.isBlank()) {
                            Toast.makeText(context, "Please fill in all marked (*) fields", Toast.LENGTH_LONG).show()
                        } else {
                            viewModel.submitComplaint { formattedMessage ->
                                openWhatsAppChat(context, "9721467285", formattedMessage)
                                viewModel.resetForm()
                                viewModel.navigateTo(AppScreen.MY_COMPLAINTS)
                                Toast.makeText(context, "Complaint Saved locally! Dispatch message prepared.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandElectricYellow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_complaint_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "SUBMIT & SEND ON WHATSAPP",
                        color = BrandDarkNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Select Electrical Issue", color = BrandWhite, fontWeight = FontWeight.Bold) },
            containerColor = BrandNavyBlue,
            text = {
                Box(modifier = Modifier.fillMaxWidth().height(350.dp)) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (category == cat) BrandRoyalBlue else GlassBg)
                                    .clickable {
                                        viewModel.formCategory.value = cat
                                        showCategoryDialog = false
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Bullet",
                                    tint = if (category == cat) BrandElectricYellow else BrandElectricBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(cat, color = BrandWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryDialog = false }) {
                    Text("Close", color = BrandElectricYellow)
                }
            }
        )
    }
}

// -------------------------------------------------------------
// 4. MY COMPLAINTS - LIVE PIZZA-TRACKER COMPLAINT TRACKING
// -------------------------------------------------------------
@Composable
fun MyComplaintsScreen(viewModel: ComplaintViewModel) {
    val complaints by viewModel.allComplaints.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "My Support Tickets",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live technician tracking status",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // COMPLAINTS LIST
        if (complaints.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandNavyBlue)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "No complaints",
                            tint = BrandElectricYellow,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Complaints Logged Yet",
                            color = BrandWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Register your first electrical support ticket easily.",
                            color = BrandOffWhite.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(complaints) { comp ->
                ComplaintProgressCard(comp)
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ComplaintProgressCard(comp: Complaint) {
    var expanded by remember { mutableStateOf(false) }

    val statusIndex = when (comp.status) {
        "Pending" -> 0
        "Assigned" -> 1
        "Technician On The Way" -> 2
        "Work In Progress" -> 3
        "Completed" -> 4
        else -> 0
    }

    val statusLabels = listOf("Pending", "Assigned", "On The Way", "Active", "Completed")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BrandNavyBlue)
            .border(
                width = 1.dp,
                color = if (comp.status == "Completed") StatusSuccess.copy(alpha = 0.4f) else GlassBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = comp.complaintNumber,
                    color = BrandWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Category: ${comp.category}",
                    color = BrandElectricYellow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when (comp.priority) {
                            "Emergency" -> StatusError.copy(alpha = 0.25f)
                            "Urgent" -> BrandAmberYellow.copy(alpha = 0.25f)
                            else -> StatusSuccess.copy(alpha = 0.25f)
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = comp.priority,
                    color = when (comp.priority) {
                        "Emergency" -> StatusError
                        "Urgent" -> BrandAmberYellow
                        else -> StatusSuccess
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = GlassBorder)
        Spacer(modifier = Modifier.height(12.dp))

        // LIVE STEP PROGRESS LINE (PIZZA TRACKER)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 0..4) {
                val isActive = i <= statusIndex
                val isCurrent = i == statusIndex
                val color = if (isActive) {
                    if (comp.status == "Completed") StatusSuccess else BrandElectricYellow
                } else GlassBorder

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 22.dp else 14.dp)
                            .clip(CircleShape)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActive && i == 4) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done",
                                tint = BrandDarkNavy,
                                modifier = Modifier.size(10.dp)
                            )
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandDarkNavy)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = statusLabels[i],
                        color = if (isCurrent) BrandWhite else BrandOffWhite.copy(alpha = 0.5f),
                        fontSize = 8.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }

                if (i < 4) {
                    val lineColor = if (i < statusIndex) {
                        if (comp.status == "Completed") StatusSuccess else BrandElectricYellow
                    } else GlassBorder
                    Box(
                        modifier = Modifier
                            .weight(0.5f)
                            .height(2.dp)
                            .background(lineColor)
                            .align(Alignment.CenterVertically)
                            .offset(y = (-10).dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (comp.status != "Completed" && comp.assignedTechnician != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassBg)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Technician Avatar",
                    tint = BrandElectricYellow,
                    modifier = Modifier
                        .size(36.dp)
                        .background(GlassBorder, CircleShape)
                        .padding(6.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Assigned Technician",
                        color = BrandOffWhite.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = comp.assignedTechnician,
                        color = BrandWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BrandElectricYellow.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Arrival: ${comp.estimatedArrival ?: "Updating"}",
                        color = BrandElectricYellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else if (comp.status == "Completed") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StatusSuccess.copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success tick",
                    tint = StatusSuccess,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Job Completed Successfully",
                        color = StatusSuccess,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Resolved on ${comp.completionDate ?: "recent date"}",
                        color = BrandOffWhite.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandAmberYellow.copy(alpha = 0.1f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Awaiting review",
                    tint = BrandAmberYellow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Awaiting engineer allocation. Dispatching shortly...",
                    color = BrandAmberYellow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (expanded) "Hide Details" else "View Full Details",
                    color = BrandElectricBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.Warning else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle",
                    tint = BrandElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = GlassBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailRow("Resident Address", "${comp.buildingName}, Flat ${comp.flatNumber}, ${comp.wing} Wing")
                DetailRow("Issue Details", comp.description)
                DetailRow("Urgency Level", comp.priority)
            }
        }
    }
}

// -------------------------------------------------------------
// 5. AMC SERVICES SCREEN - PREMIUM CATALOG
// -------------------------------------------------------------
@Composable
fun AMCServicesScreen(viewModel: ComplaintViewModel) {
    val inFlatServices = listOf(
        "Switch Installation", "Socket Installation", "Fan Repair", "Fan Installation",
        "LED Installation", "Tube Light Repair", "Door Bell Repair", "MCB Reset & Repair",
        "DB Panel Fitting", "Internal Wiring Check", "Fault Finding Diagnostics", "Short Circuit Detection"
    )

    val commonAreaServices = listOf(
        "Common Area Lighting", "Parking Zone Illumination", "Passage Lighting", "Terrace Security Lighting",
        "Water Pump Room Panels", "Society Meter Room Audits", "Garden & Outdoor Lighting",
        "Security Cabin Wiring", "Lift Lobby Power Check"
    )

    val customServices = listOf(
        "Full Electrical Inspection", "Quarterly Preventive Maintenance"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Our AMC Services",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Comprehensive Electrical Coverage",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // SERVICES LISTS
        item {
            ServiceGroupCard("🏡 In-Flat Resident Services", inFlatServices)
        }

        item {
            ServiceGroupCard("🏢 Common Area Maintenances", commonAreaServices)
        }

        item {
            ServiceGroupCard("🛡️ System Inspection & Audits", customServices)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// -------------------------------------------------------------
// 6. WHY CHOOSE US & COMPARISON CARD
// -------------------------------------------------------------
@Composable
fun WhyChooseUsScreen(viewModel: ComplaintViewModel) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Why Pankaj Enterprises?",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "High Value, Low Transparent Cost",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // PRICING SUPER VALUE CARD
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                BrandRoyalBlue,
                                BrandDarkNavy
                            )
                        )
                    )
                    .border(2.dp, BrandElectricYellow, RoundedCornerShape(20.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Unbeatable AMC Pricing Plan",
                        color = BrandElectricYellow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "₹100",
                        color = BrandWhite,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Per Flat Per Month",
                        color = BrandWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Only ₹3.33 Per Day",
                        color = BrandElectricYellow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = GlassBorder)
                    Spacer(modifier = Modifier.height(16.dp))

                    val highlights = listOf(
                        "Professional Certified Electricians",
                        "24x7 Emergency Callout Support",
                        "No Hidden Visiting Charges",
                        "Priority Troubleshooting Allocation",
                        "Comprehensive Area Coverage"
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        highlights.forEach { hl ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(hl, color = BrandWhite, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // COMPARISON CARD (OUTSIDE VS PANKAJ)
        item {
            Text(
                text = "The Smart Comparison",
                color = BrandWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Outside Electrician
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandNavyBlue.copy(alpha = 0.5f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Outside Electrician",
                        color = BrandOffWhite.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CompBullet("❌ Visiting charge ₹500+")
                    CompBullet("❌ Extra repair cost")
                    CompBullet("❌ Extra material fees")
                    CompBullet("❌ Long waiting time")
                    CompBullet("❌ No safety checks")
                }

                // Pankaj Enterprises
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandNavyBlue)
                        .border(1.5.dp, BrandElectricBlue, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Pankaj Enterprises",
                        color = BrandElectricYellow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CompBullet("⚡ ₹100 Flat / month")
                    CompBullet("⚡ Instant WhatsApp booking")
                    CompBullet("⚡ Certified professionals")
                    CompBullet("⚡ 24x7 Callout priority")
                    CompBullet("⚡ Safe building inspections")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// -------------------------------------------------------------
// 7. PROFILE TAB - ABOUT COMPANY & COMPACT SUPPORT HUBS
// -------------------------------------------------------------
@Composable
fun AboutUsScreen(viewModel: ComplaintViewModel) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Company Profile",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pankaj Enterprises AMC Support",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // MISSION STATEMENT
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandNavyBlue)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Our Corporate Mission",
                    color = BrandElectricYellow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "PANKAJ ENTERPRISES provides professional Electrical Annual Maintenance Contract (AMC) services for Residential societies, apartment complexes, villas, commercial buildings and workspace offices.",
                    color = BrandWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Text(
                    text = "We believe every customer deserves secure electrical installations, prompt emergency support, and highly transparent flat monthly billing.",
                    color = BrandWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Text(
                    text = "Our ultimate goal is to deliver safe, highly reliable preventive maintenance checks at an affordable, structured cost of only ₹100 per flat per month, protecting lives and building infrastructures from electrical failures.",
                    color = BrandWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // SUPPORT HUB AND SECONDARY POLICIES DRAWER
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandNavyBlue)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Support & Policies",
                    color = BrandElectricYellow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                HorizontalDivider(color = GlassBorder)

                // FAQ Button
                ProfileLinkRow("Frequently Asked Questions", Icons.Default.Info) {
                    viewModel.navigateTo(AppScreen.FAQS)
                }

                // Contact Details Screen
                ProfileLinkRow("Get Support & Contacts", Icons.Default.Phone) {
                    viewModel.navigateTo(AppScreen.CONTACT_US)
                }

                // Privacy Policy
                ProfileLinkRow("Privacy Policy Document", Icons.Default.Lock) {
                    viewModel.navigateTo(AppScreen.PRIVACY_POLICY)
                }

                // Terms and conditions
                ProfileLinkRow("Terms & Support Agreement", Icons.Default.Lock) {
                    viewModel.navigateTo(AppScreen.TERMS_CONDITIONS)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ProfileLinkRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GlassBg)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = BrandElectricBlue,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = BrandWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Arrow",
            tint = Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(16.dp)
        )
    }
}

// -------------------------------------------------------------
// 8. CONTACT US SCREEN
// -------------------------------------------------------------
@Composable
fun ContactUsScreen(viewModel: ComplaintViewModel) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Contact Us",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "We are available 24/7",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // CONTACT INFORMATION CARD
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandNavyBlue)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "PANKAJ ENTERPRISES",
                    color = BrandWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Electrical AMC Support Center",
                    color = BrandElectricYellow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                HorizontalDivider(color = GlassBorder)

                // CALL BOX
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassBg)
                        .clickable { makePhoneCall(context, "9763630171") }
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Phone icon",
                        tint = BrandElectricYellow,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text("24/7 Telephone line", color = BrandOffWhite.copy(alpha = 0.5f), fontSize = 11.sp)
                        Text("9763630171 (Tap to Call)", color = BrandWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // WHATSAPP BOX
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassBg)
                        .clickable { openWhatsAppChat(context, "9721467285", "Hello Pankaj Enterprises, I need AMC information.") }
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "WhatsApp icon",
                        tint = BentoWhatsAppGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text("WhatsApp Chat support", color = BrandOffWhite.copy(alpha = 0.5f), fontSize = 11.sp)
                        Text("9721467285 (Tap to Message)", color = BrandWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // BUSINESS HOURS
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Clock",
                        tint = BrandElectricYellow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Business Hours: 24x7 Emergency Support",
                        color = BrandWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// -------------------------------------------------------------
// 9. FAQs SCREEN (INTERACTIVE ACCORDIONS)
// -------------------------------------------------------------
@Composable
fun FAQsScreen(viewModel: ComplaintViewModel) {
    val faqData = listOf(
        Pair("How to register a complaint?", "Simply navigate to the 'Register Complaint' screen. Fill in your basic details (building name, flat number, wing, issue category, and optionally upload a support photo) and submit. The app will log it in our system and automatically direct you to WhatsApp to alert our on-duty technicians!"),
        Pair("How fast will the technician arrive?", "Emergency complaints like short circuits, active sparks, or water pump power failure are prioritized immediately. Standard complaints are allocated to the nearest on-call electricians and attended within 2 hours of submission."),
        Pair("What is included in the electrical AMC?", "Our AMC covers complete periodic maintenance of common area lights, parking lights, passage lights, terrace lighting, security cabins, lift lobby checks, and water pump electrical control systems. Additionally, all in-flat repair complaints of individual flats are serviced with no visiting charges."),
        Pair("What is excluded from the AMC?", "The cost of raw electrical materials (such as high-voltage MCBs, wiring cables, LED bulbs, fans, and doorbells) are charged separately based on actual invoices, unless specifically negotiated inside your custom society AMC package."),
        Pair("Is there 24/7 emergency support?", "Absolutely. We provide 24/7 support for hazardous or critical emergencies like total building blackouts, water pump switch damage, and short circuits. Simply call 9763630171 anytime."),
        Pair("How are payments processed?", "The AMC contract is settled quarterly or annually by your cooperative housing society's executive committee. Flat residents do not pay anything to our technician for standard repairs.")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Frequently Asked Questions",
                        color = BrandWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Quick solutions & information",
                        color = BrandElectricYellow,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // ACCORDION LIST
        items(faqData) { faq ->
            FAQAccordionItem(question = faq.first, answer = faq.second)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun FAQAccordionItem(question: String, answer: String) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BrandNavyBlue)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = question,
                color = BrandWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.Warning else Icons.Default.KeyboardArrowDown,
                contentDescription = "Expand",
                tint = BrandElectricYellow,
                modifier = Modifier.size(18.dp)
            )
        }

        if (isExpanded) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = GlassBorder)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = answer,
                color = BrandOffWhite.copy(alpha = 0.8f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

// -------------------------------------------------------------
// 10. POLICIES & TERMS SCREENS (TRUST CONCENT)
// -------------------------------------------------------------
@Composable
fun PrivacyPolicyScreen(viewModel: ComplaintViewModel) {
    PolicyScreenTemplate(
        title = "Privacy Policy",
        viewModel = viewModel,
        points = listOf(
            "We deeply respect your personal privacy. All shared data is used internally only to dispatch electricians to your flats.",
            "We collect basic contact information (Name, Phone Number, and Building Address) to resolve electrical maintenance tickets successfully.",
            "We never access your private photos, phone contacts, or files without active user permission (image selection is voluntary).",
            "We never share, trade, or sell your customer personal information to third-party marketing companies.",
            "All residential logs are stored locally and securely, available only to on-duty staff to optimize support delivery.",
            "No credit cards, bank accounts, or financial transactions are collected or handled within this application."
        )
    )
}

@Composable
fun TermsConditionsScreen(viewModel: ComplaintViewModel) {
    PolicyScreenTemplate(
        title = "Terms & Conditions",
        viewModel = viewModel,
        points = listOf(
            "The customer should provide correct building address and flat details when registering an electrical complaint.",
            "The company reserves the right to prioritize emergency complaints (e.g., active sparking) over standard non-urgent issues.",
            "The cost of raw electrical materials (MCBs, wires, bulbs, etc.) is billed separately, unless specifically included in your society's custom AMC plan.",
            "Any fraudulent misuse of the registration system or fake emergency complaints may result in service suspensions.",
            "Our technicians require safe access to flats and society meter rooms to conduct necessary diagnostics."
        ),
        additionalPolicy = "Service Policy: Every complaint is important to us. As soon as our technician becomes available, your complaint will be attended as quickly as possible. We always try to minimize waiting times. Emergency complaints receive higher priority."
    )
}

@Composable
fun PolicyScreenTemplate(
    title: String,
    viewModel: ComplaintViewModel,
    points: List<String>,
    additionalPolicy: String? = null
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // HEADER
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.background(GlassBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    color = BrandWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // POLICY CARD
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrandNavyBlue)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Official Customer Contract",
                    color = BrandElectricYellow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                points.forEach { pt ->
                    Row {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Check",
                            tint = BrandElectricBlue,
                            modifier = Modifier
                                .size(18.dp)
                                .offset(y = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = pt,
                            color = BrandWhite,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                if (additionalPolicy != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = GlassBorder)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = additionalPolicy,
                        color = BrandElectricYellow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = BrandOffWhite.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = BrandWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.5f)
        )
    }
}

@Composable
fun ServiceGroupCard(title: String, services: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BrandNavyBlue)
            .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = BrandElectricYellow,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        HorizontalDivider(color = GlassBorder)
        services.forEach { service ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Service Included",
                    tint = BrandElectricYellow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = service,
                    color = BrandWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun CompBullet(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = text,
            color = BrandWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp
        )
    }
}

@Composable
fun PankajEnterprisesLogo(
    modifier: Modifier = Modifier,
    isDarkBg: Boolean = true,
    showText: Boolean = true,
    showTagline: Boolean = true,
    scale: Float = 1f,
    lightningAlpha: Float = 1f,
    logoSizeDp: Int = 110
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.graphicsLayer(scaleX = scale, scaleY = scale)
    ) {
        // Logo Container (White Rounded Square)
        Box(
            modifier = Modifier
                .size(logoSizeDp.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(2.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // 1. Drawing the sweeping circular arc (Left side)
                // In the logo: arc starts on the top right, sweeps down-left, ends on left-bottom.
                // It is blue, transitioning to gold/yellow at the bottom.
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0033A0), Color(0xFFFBFF00))
                    ),
                    startAngle = 115f,
                    sweepAngle = 230f,
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )

                // 2. Drawing high-rise buildings on the right
                // Building 1 (Background navy/dark blue)
                val b1Path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.58f, h * 0.76f)
                    lineTo(w * 0.58f, h * 0.28f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.76f)
                    close()
                }
                drawPath(b1Path, color = Color(0xFF050B18))

                // Building 2 (Mid-ground blue)
                val b2Path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.68f, h * 0.76f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.74f, h * 0.12f)
                    lineTo(w * 0.74f, h * 0.76f)
                    close()
                }
                drawPath(b2Path, color = Color(0xFF0033A0))

                // Building 3 (Foreground dark building with grid windows)
                val b3Path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.72f, h * 0.78f)
                    lineTo(w * 0.72f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.78f)
                    close()
                }
                drawPath(b3Path, color = Color(0xFF050B18))

                // Windows on Building 3
                val winWidth = w * 0.02f
                val winHeight = h * 0.04f
                for (row in 0..4) {
                    val y = h * 0.38f + row * (h * 0.07f)
                    // Left window column
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.75f, y),
                        size = androidx.compose.ui.geometry.Size(winWidth, winHeight)
                    )
                    // Right window column
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.81f, y),
                        size = androidx.compose.ui.geometry.Size(winWidth, winHeight)
                    )
                }

                // Building 1 highlights / lines
                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(w * 0.62f, h * 0.35f),
                    end = Offset(w * 0.62f, h * 0.75f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Monogram overlay: PE in very bold italic
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .offset(x = 8.dp, y = (-2).dp)
                        .graphicsLayer(rotationZ = -5f)
                ) {
                    Text(
                        text = "P",
                        fontSize = (logoSizeDp * 0.45).sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        color = Color(0xFF050B18),
                        letterSpacing = (-4).sp
                    )
                    Text(
                        text = "E",
                        fontSize = (logoSizeDp * 0.45).sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        color = Color(0xFF050B18)
                    )
                }

                // Lightning bolt drawn strictly on top, in bright golden yellow
                Canvas(
                    modifier = Modifier
                        .size((logoSizeDp * 0.5).dp)
                        .align(Alignment.CenterStart)
                        .offset(x = (logoSizeDp * 0.22).dp, y = (-5).dp)
                        .graphicsLayer(alpha = lightningAlpha)
                ) {
                    val w = size.width
                    val h = size.height
                    val boltPath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.65f, h * 0.05f) // top point
                        lineTo(w * 0.30f, h * 0.55f) // left mid
                        lineTo(w * 0.55f, h * 0.55f) // center indent
                        lineTo(w * 0.40f, h * 0.95f) // bottom point
                        lineTo(w * 0.75f, h * 0.42f) // right mid
                        lineTo(w * 0.50f, h * 0.42f) // center indent
                        close()
                    }
                    drawPath(
                        path = boltPath,
                        color = Color(0xFFFBFF00)
                    )
                    // Add subtle gold outline for separation
                    drawPath(
                        path = boltPath,
                        color = Color(0xFFFFD700),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        if (showText) {
            Spacer(modifier = Modifier.height(10.dp))

            // "PANKAJ"
            Text(
                text = "PANKAJ",
                color = if (isDarkBg) BrandWhite else Color(0xFF050B18),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )

            // "ENTERPRISES"
            Text(
                text = "ENTERPRISES",
                color = Color(0xFFFFD700), // Beautiful gold/orange matching the brand logo
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Pill Shape Capsule for ELECTRICAL AMC SERVICES
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color(0xFF0033A0))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ELECTRICAL AMC SERVICES",
                    color = BrandWhite,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        if (showTagline) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "“Har Bijli Ka Kaam, Hamari Zimmedari.”",
                color = if (isDarkBg) Color(0xFF94A3B8) else Color(0xFF475569),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )
        }
    }
}
