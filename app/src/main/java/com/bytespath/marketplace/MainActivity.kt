package com.bytespath.marketplace

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bytespath.marketplace.ui.navigation.AppNavigation
import com.bytespath.marketplace.ui.navigation.bottomNavItems
import com.bytespath.marketplace.ui.navigation.Screen
import com.bytespath.marketplace.ui.screens.onboarding.SplashArtwork
import com.bytespath.marketplace.ui.theme.MarketplaceTheme
import com.bytespath.marketplace.ui.theme.BrandOrange
import com.bytespath.marketplace.ui.theme.parseHexColor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val app = applicationContext as MarketplaceApplication
        setContent {
            val themeMode by app.tokenManager.themeMode.collectAsState(initial = "system")
            val brandColorHex by app.tokenManager.brandColorHex.collectAsState(initial = "0xFFF0793D")
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }
            val brandColor = parseHexColor(brandColorHex)
            MarketplaceTheme(
                darkTheme = useDarkTheme,
                brandColor = brandColor
            ) {
                MainScreen(useDarkTheme = useDarkTheme)
            }
        }
    }
}

@Composable
fun MainScreen(useDarkTheme: Boolean = isSystemInDarkTheme()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var startupScreenReady by remember { mutableStateOf(false) }

    val showBottomBar = startupScreenReady && currentDestination?.route !in listOf(
        com.bytespath.marketplace.ui.navigation.Screen.Splash.route,
        com.bytespath.marketplace.ui.navigation.Screen.Welcome.route,
        com.bytespath.marketplace.ui.navigation.Screen.BusinessType.route,
        com.bytespath.marketplace.ui.navigation.Screen.BusinessDetails.route,
        com.bytespath.marketplace.ui.navigation.Screen.ContactLocation.route,
        com.bytespath.marketplace.ui.navigation.Screen.BrandVoice.route,
        com.bytespath.marketplace.ui.navigation.Screen.BusinessProfileSetup.route,
        com.bytespath.marketplace.ui.navigation.Screen.BusinessProfileEdit.route,
        com.bytespath.marketplace.ui.navigation.Screen.GenerateContent.route,
        com.bytespath.marketplace.ui.navigation.Screen.Settings.route,
        com.bytespath.marketplace.ui.navigation.Screen.DataSecurity.route,
        com.bytespath.marketplace.ui.navigation.Screen.PrivacyPolicy.route,
        com.bytespath.marketplace.ui.navigation.Screen.TermsOfService.route,
        com.bytespath.marketplace.ui.navigation.Screen.ConnectedAccounts.route
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNavigation(
                    navController = navController,
                    onStartupScreenReady = { startupScreenReady = true }
                )
                if (!startupScreenReady && currentDestination?.route != Screen.Splash.route) {
                    SplashArtwork()
                }
            }
            if (showBottomBar) {
                StandardBottomNav(
                    navController = navController,
                    isDark = useDarkTheme,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
fun StandardBottomNav(
    navController: androidx.navigation.NavHostController,
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val surfaceBg = if (isDark) {
        Color(0xFF1C1C1E)
    } else {
        Color(0xFFFFFFFF)
    }

    val inactiveColor = if (isDark) {
        Color.White
    } else {
        Color(0xFF1C1C1E)
    }

    val greyBorderColor = if (isDark) {
        Color(0xFF38383A)
    } else {
        Color(0xFFD1D1D6)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = surfaceBg,
            border = BorderStroke(1.dp, greyBorderColor),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavItems.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true

                    Surface(
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) BrandOrange.copy(alpha = 0.14f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, BrandOrange.copy(alpha = 0.30f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                tint = if (selected) BrandOrange else inactiveColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = screen.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) BrandOrange else inactiveColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
