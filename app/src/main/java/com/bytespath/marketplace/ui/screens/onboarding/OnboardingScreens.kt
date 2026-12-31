package com.bytespath.marketplace.ui.screens.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bytespath.marketplace.ui.theme.*

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytespath.marketplace.MarketplaceApplication
import com.bytespath.marketplace.ui.viewmodel.AuthViewModel
import com.bytespath.marketplace.ui.viewmodel.OnboardingViewModel

import androidx.compose.ui.graphics.graphicsLayer

private data class DoodleItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val xFraction: Float,
    val yFraction: Float,
    val rotation: Float,
    val sizeDp: Int,
    val alpha: Float
)

@Composable
fun WhatsAppDoodleBackground(modifier: Modifier = Modifier) {
    val doodleList = remember {
        listOf(
            DoodleItem(Icons.Default.Storefront, 0.08f, 0.06f, -15f, 28, 0.18f),
            DoodleItem(Icons.Default.ShoppingBag, 0.82f, 0.05f, 20f, 32, 0.16f),
            DoodleItem(Icons.Default.ShoppingCart, 0.46f, 0.12f, 10f, 24, 0.15f),
            DoodleItem(Icons.Default.LocalOffer, 0.25f, 0.20f, -25f, 26, 0.16f),
            DoodleItem(Icons.Default.TrendingUp, 0.74f, 0.24f, 15f, 30, 0.22f),
            DoodleItem(Icons.Default.Sell, 0.88f, 0.36f, -30f, 24, 0.15f),
            DoodleItem(Icons.Default.Category, 0.12f, 0.34f, 18f, 26, 0.14f),
            DoodleItem(Icons.Default.Campaign, 0.40f, 0.42f, -12f, 22, 0.18f),
            DoodleItem(Icons.Default.Favorite, 0.65f, 0.46f, 22f, 26, 0.16f),
            DoodleItem(Icons.Default.CardGiftcard, 0.16f, 0.52f, 14f, 28, 0.15f),
            DoodleItem(Icons.Default.Lightbulb, 0.82f, 0.56f, -20f, 30, 0.17f),
            DoodleItem(Icons.Default.RocketLaunch, 0.44f, 0.62f, -15f, 32, 0.19f),
            DoodleItem(Icons.Default.Search, 0.08f, 0.68f, 25f, 24, 0.14f),
            DoodleItem(Icons.Default.Place, 0.78f, 0.72f, 10f, 26, 0.16f),
            DoodleItem(Icons.Default.Badge, 0.28f, 0.76f, -18f, 28, 0.15f),
            DoodleItem(Icons.Default.Discount, 0.84f, 0.84f, -10f, 30, 0.18f),
            DoodleItem(Icons.Default.Inventory, 0.12f, 0.86f, 20f, 26, 0.16f),
            DoodleItem(Icons.Default.TrendingUp, 0.52f, 0.82f, 15f, 28, 0.20f)
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF07B3D),
                            Color(0xFFD85C25),
                            Color(0xFFB5441A),
                            Color(0xFF762709)
                        )
                    )
                )
        )

        doodleList.forEach { item ->
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = item.alpha),
                modifier = Modifier
                    .offset(x = width * item.xFraction, y = height * item.yFraction)
                    .size(item.sizeDp.dp)
                    .graphicsLayer(rotationZ = item.rotation)
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onAuthSuccess: (isRegistration: Boolean) -> Unit,
    onStartupScreenReady: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as MarketplaceApplication
    val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(app.authRepository))
    val uiState by viewModel.uiState.collectAsState()
    var isRegistration by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        onStartupScreenReady()
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val intentData = result.data
        if (intentData != null) {
            viewModel.handleAuthResponse(intentData) {
                onAuthSuccess(isRegistration)
            }
        } else {
            viewModel.cancelSignIn()
        }
    }

    val launchAuth: (Boolean) -> Unit = { registration ->
        isRegistration = registration
        viewModel.startCognitoSignIn(isSignUp = registration) { intent -> launcher.launch(intent) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WhatsAppDoodleBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(13.dp), color = Color.White.copy(alpha = 0.2f)) {
                    Icon(
                        Icons.Default.RocketLaunch,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp).size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text("marketup", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Text(
                        "A smarter way to grow",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    "Make your\nbusiness stand out.",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 52.sp
                )
                Text(
                    "Create on-brand content and keep your business details in one simple workspace.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 25.sp
                )
                if (uiState is AuthViewModel.AuthUiState.Error) {
                    Text(
                        (uiState as AuthViewModel.AuthUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { launchAuth(true) },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                    enabled = uiState !is AuthViewModel.AuthUiState.Loading
                ) {
                    if (uiState is AuthViewModel.AuthUiState.Loading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                    } else {
                        Text("Get Started", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
                OutlinedButton(
                    onClick = { launchAuth(false) },
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    enabled = uiState !is AuthViewModel.AuthUiState.Loading
                ) {
                    Text("Sign in", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SignupScreen(onSignupSuccess: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as MarketplaceApplication
    val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(app.authRepository))
    
    val uiState by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val intentData = result.data
        if (intentData != null) {
            viewModel.handleAuthResponse(intentData, onSignupSuccess)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            OnboardingSimpleTopBar(onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.2f))
            Text("Create your\naccount", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Continue securely to create your account.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(48.dp))
            
            if (uiState is AuthViewModel.AuthUiState.Error) {
                Text((uiState as AuthViewModel.AuthUiState.Error).message, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = { 
                    viewModel.startCognitoSignIn { intent ->
                        launcher.launch(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                enabled = uiState !is AuthViewModel.AuthUiState.Loading
            ) {
                if (uiState is AuthViewModel.AuthUiState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Continue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.weight(0.8f))
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onBack: () -> Unit, onGoToSignup: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as MarketplaceApplication
    val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(app.authRepository))

    val uiState by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val intentData = result.data
        if (intentData != null) {
            viewModel.handleAuthResponse(intentData, onLoginSuccess)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            OnboardingSimpleTopBar(onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.2f))
            Text("Welcome back", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Sign in securely to continue to your workspace.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(48.dp))
            
            if (uiState is AuthViewModel.AuthUiState.Error) {
                Text((uiState as AuthViewModel.AuthUiState.Error).message, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = { 
                    viewModel.startCognitoSignIn { intent ->
                        launcher.launch(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                enabled = uiState !is AuthViewModel.AuthUiState.Loading
            ) {
                if (uiState is AuthViewModel.AuthUiState.Loading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Sign in", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Don't have an account?", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onGoToSignup) {
                    Text("Sign up", color = BrandOrange, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.weight(0.8f))
        }
    }
}

@Composable
fun OnboardingSimpleTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .padding(24.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp),
            onClick = onBack
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun BusinessTypeScreen(onContinue: () -> Unit, onBack: () -> Unit, viewModel: OnboardingViewModel) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { OnboardingTopBar(step = 1, onBack = onBack) },
        bottomBar = { OnboardingBottomBar(buttonText = "Continue", onClick = onContinue) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(24.dp)) {
            Text("What kind of business do you run?", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text("We'll tailor AI content to your niche.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(32.dp))
            
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(listOf("Retail", "Food", "Tech", "Beauty", "Service")) { type ->
                    val selected = viewModel.sector == type
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(2.dp, BrandOrange) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        onClick = { viewModel.sector = type }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                when(type) {
                                    "Retail" -> Icons.Default.Storefront
                                    "Food" -> Icons.Default.Restaurant
                                    "Tech" -> Icons.Default.Computer
                                    "Beauty" -> Icons.Default.Face
                                    else -> Icons.Default.Category
                                },
                                contentDescription = null,
                                tint = if (selected) BrandOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(type, color = if (selected) BrandOrange else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessDetailsScreen(onContinue: () -> Unit, onBack: () -> Unit, viewModel: OnboardingViewModel) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { OnboardingTopBar(step = 2, onBack = onBack) },
        bottomBar = { OnboardingBottomBar(buttonText = "Continue", onClick = onContinue) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text("Tell us about your business", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text("The more we know, the better content we create.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(48.dp))
            
            OnboardingTextField(label = "Business name", placeholder = "e.g. Spice Garden Cafe", value = viewModel.businessName, onValueChange = { viewModel.businessName = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Sub-sector / Niche", placeholder = "e.g. Authentic South Indian food", value = viewModel.subSector, onValueChange = { viewModel.subSector = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Target Audience", placeholder = "e.g. Young professionals, foodies", value = viewModel.targetAudience, onValueChange = { viewModel.targetAudience = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Short description", placeholder = "What do you sell, who's it for?", isLarge = true, value = viewModel.description, onValueChange = { viewModel.description = it })
        }
    }
}

@Composable
fun ContactLocationScreen(onContinue: () -> Unit, onBack: () -> Unit, viewModel: OnboardingViewModel) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { OnboardingTopBar(step = 3, onBack = onBack) },
        bottomBar = { OnboardingBottomBar(buttonText = "Continue", onClick = onContinue) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text("Contact & location", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text("Used for local targeting & customer trust.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(48.dp))
            
            OnboardingTextField(label = "City", placeholder = "e.g. Mumbai", value = viewModel.city, onValueChange = { viewModel.city = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Address", placeholder = "Full address (optional)", value = viewModel.address, onValueChange = { viewModel.address = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Phone", placeholder = "+91 90000 00000", value = viewModel.phone, onValueChange = { viewModel.phone = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "WhatsApp", placeholder = "+91 90000 00000", value = viewModel.whatsapp, onValueChange = { viewModel.whatsapp = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Instagram Handle", placeholder = "@username", value = viewModel.instagramHandle, onValueChange = { viewModel.instagramHandle = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Website (optional)", placeholder = "https://", value = viewModel.website, onValueChange = { viewModel.website = it })
        }
    }
}

@Composable
fun BrandVoiceScreen(onFinish: () -> Unit, onBack: () -> Unit, viewModel: OnboardingViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { OnboardingTopBar(step = 4, onBack = onBack) },
        bottomBar = { 
            OnboardingBottomBar(
                buttonText = "Finish setup", 
                onClick = { viewModel.submitOnboarding(onFinish) },
                isLoading = uiState is OnboardingViewModel.OnboardingUiState.Loading
            ) 
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text("Brand personality & voice", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            Text("How should your content sound and act?", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(32.dp))

            OnboardingTextField(label = "Brand Personality", placeholder = "e.g. Modern, Minimalist, Traditional", value = viewModel.brandPersonality, onValueChange = { viewModel.brandPersonality = it })
            Spacer(modifier = Modifier.height(24.dp))
            OnboardingTextField(label = "Preferred CTA", placeholder = "e.g. Call us now, Visit our website", value = viewModel.preferredCta, onValueChange = { viewModel.preferredCta = it })
            
            Spacer(modifier = Modifier.height(32.dp))
            
            if (uiState is OnboardingViewModel.OnboardingUiState.Error) {
                Text((uiState as OnboardingViewModel.OnboardingUiState.Error).message, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text("TONE OF VOICE", fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))
            val voices = listOf("Professional & Friendly", "Playful & Bold", "Luxury & Elegant", "Youthful & Trendy")
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                voices.forEach { voice ->
                    val selected = viewModel.toneOfVoice == voice
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(2.dp, BrandOrange) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        onClick = { viewModel.toneOfVoice = voice }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(voice, modifier = Modifier.weight(1f), color = if (selected) BrandOrange else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            RadioButton(
                                selected = selected,
                                onClick = { viewModel.toneOfVoice = voice },
                                colors = RadioButtonDefaults.colors(selectedColor = BrandOrange)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingTopBar(step: Int, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .padding(24.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp),
            onClick = onBack
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(modifier = Modifier.width(24.dp))
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (i < step) BrandOrange else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@Composable
fun OnboardingBottomBar(buttonText: String, onClick: () -> Unit, isLoading: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(buttonText, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
fun OnboardingTextField(
    label: String, 
    placeholder: String, 
    value: String, 
    onValueChange: (String) -> Unit, 
    isLarge: Boolean = false
) {
    Column {
        Text(label, fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            modifier = Modifier.fillMaxWidth().then(if (isLarge) Modifier.height(140.dp) else Modifier),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = BrandOrange,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )
    }
}
