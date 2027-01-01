package com.bytespath.marketplace.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.bytespath.marketplace.ui.screens.content.PostDetailScreen
import com.bytespath.marketplace.ui.screens.profile.ConnectedAccountsScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.bytespath.marketplace.MarketplaceApplication
import com.bytespath.marketplace.ui.components.AppTourOverlay
import com.bytespath.marketplace.ui.components.GenerateContentSheet
import com.bytespath.marketplace.ui.screens.analytics.AnalyticsScreen
import com.bytespath.marketplace.ui.screens.content.ContentScreen
import com.bytespath.marketplace.ui.screens.home.HomeScreen
import com.bytespath.marketplace.ui.screens.marketplace.MarketplaceScreen
import com.bytespath.marketplace.ui.notification.NotificationScreen
import com.bytespath.marketplace.ui.screens.onboarding.*
import com.bytespath.marketplace.ui.screens.profile.ProfileScreen
import com.bytespath.marketplace.ui.screens.profile.BusinessProfileSetupScreen
import com.bytespath.marketplace.ui.screens.settings.DataSecurityScreen
import com.bytespath.marketplace.ui.screens.settings.PrivacyPolicyScreen
import com.bytespath.marketplace.ui.screens.settings.SettingsScreen
import com.bytespath.marketplace.ui.screens.settings.TermsOfServiceScreen
import com.bytespath.marketplace.ui.viewmodel.OnboardingViewModel
import com.bytespath.marketplace.ui.viewmodel.ContentViewModel
import com.bytespath.marketplace.ui.viewmodel.BusinessProfileViewModel
import com.bytespath.marketplace.ui.viewmodel.PublishingViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    navController: NavHostController,
    onStartupScreenReady: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as MarketplaceApplication

    val onboardingViewModel: OnboardingViewModel = viewModel(
        factory = OnboardingViewModel.Factory(app.businessRepository)
    )
    val contentViewModel: ContentViewModel = viewModel(
        factory = ContentViewModel.Factory(app.postRepository, app.businessRepository)
    )
    val profileViewModelFactory = remember {
        BusinessProfileViewModel.Factory(app.businessRepository, app.authRepository)
    }

    val navigationScope = rememberCoroutineScope()

    var isTourActive by remember { mutableStateOf(false) }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    var showHomeSplash by remember { mutableStateOf(false) }
    var isHomeReady by remember { mutableStateOf(false) }

    val startTour = {
        tourStepIndex = 0
        isTourActive = true
    }

    Box(modifier = Modifier.fillMaxSize()) {

        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route
        ) {

            composable(Screen.Splash.route) {
                // Initial authentication and destination resolution
                SplashScreen(
                    isHomeReady = true,
                    onTimeout = {
                        navigationScope.launch {
                            val isLoggedIn = app.authRepository.isLoggedIn()
                            var isNewRegistration =
                                app.tokenManager.isNewRegistration.first()

                            if (isLoggedIn && isNewRegistration) {
                                val existingBusiness =
                                    app.businessRepository.getLocalBusinessProfile().getOrNull()
                                        ?: app.businessRepository.getMyBusiness().getOrNull()
                                if (existingBusiness != null) {
                                    app.tokenManager.setIsNewRegistration(false)
                                    isNewRegistration = false
                                }
                            }

                            val destination = when {
                                !isLoggedIn -> Screen.Welcome.route
                                isNewRegistration -> Screen.BusinessProfileSetup.route
                                else -> Screen.Home.route
                            }

                            if (destination == Screen.Home.route) {
                                isHomeReady = false
                                showHomeSplash = true
                            }

                            android.util.Log.d("AppNavigation", "Splash timeout: isLoggedIn=$isLoggedIn, isNewRegistration=$isNewRegistration -> Navigating to destination: $destination")

                            navController.navigate(destination) {
                                popUpTo(Screen.Splash.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(Screen.Welcome.route) {
                WelcomeScreen(
                    onStartupScreenReady = onStartupScreenReady,
                    onAuthSuccess = { isRegistration ->
                        navigationScope.launch {
                            if (isRegistration) {
                                app.tokenManager.setIsNewRegistration(true)
                                app.tokenManager.setHasCompletedTour(false)
                            } else {
                                app.tokenManager.setIsNewRegistration(false)
                            }

                            val destination = if (isRegistration) {
                                Screen.BusinessProfileSetup.route
                            } else {
                                Screen.Home.route
                            }

                            navController.navigate(destination) {
                                popUpTo(Screen.Welcome.route) {
                                    inclusive = true
                                }
                            }
                        }
                    }
                )
            }

            composable(Screen.BusinessType.route) {
                BusinessTypeScreen(
                    onContinue = {
                        navController.navigate(Screen.BusinessDetails.route)
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = onboardingViewModel
                )
            }

            composable(Screen.BusinessDetails.route) {
                BusinessDetailsScreen(
                    onContinue = {
                        navController.navigate(Screen.ContactLocation.route)
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = onboardingViewModel
                )
            }

            composable(Screen.ContactLocation.route) {
                ContactLocationScreen(
                    onContinue = {
                        navController.navigate(Screen.BrandVoice.route)
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = onboardingViewModel
                )
            }

            composable(Screen.BrandVoice.route) {
                BrandVoiceScreen(
                    onFinish = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) {
                                inclusive = true
                            }
                        }
                    },
                    onBack = {
                        navController.popBackStack()
                    },
                    viewModel = onboardingViewModel
                )
            }

            composable(Screen.BusinessProfileSetup.route) {
                LaunchedEffect(Unit) {
                    onStartupScreenReady()
                }

                val viewModel: BusinessProfileViewModel = viewModel(
                    factory = profileViewModelFactory
                )

                BusinessProfileSetupScreen(
                    viewModel = viewModel,
                    isEditing = false,
                    onBack = {
                        navController.popBackStack()
                    },
                    onSaved = {
                        navigationScope.launch {
                            val isNewRegistration =
                                app.tokenManager.isNewRegistration.first()

                            app.tokenManager.setIsNewRegistration(false)

                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) {
                                    inclusive = true
                                }
                            }

                            if (
                                isNewRegistration &&
                                !app.tokenManager.hasCompletedTour.first()
                            ) {
                                startTour()
                            }
                        }
                    }
                )
            }

            composable(Screen.BusinessProfileEdit.route) {
                val viewModel: BusinessProfileViewModel = viewModel(
                    factory = profileViewModelFactory
                )

                BusinessProfileSetupScreen(
                    viewModel = viewModel,
                    isEditing = true,
                    onBack = {
                        navController.popBackStack()
                    },
                    onSaved = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    onAddBusinessData = {
                        navController.navigate(Screen.BusinessType.route)
                    },
                    onStartTour = {
                        startTour()
                    },
                    onPostClick = { postId ->
                        navController.navigate("post_detail/$postId")
                    },
                    onNavigateToConnectedAccounts = {
                        navController.navigate("connected_accounts")
                    },
                    onNavigateToNotifications = {
                        navController.navigate(Screen.Notifications.route)
                    },
                    onStartupScreenReady = {
                        isHomeReady = true
                        onStartupScreenReady()
                        android.util.Log.d(
                            "AppNavigation",
                            "HomeScreen ready; startup overlay can be dismissed"
                        )
                    }
                )
            }

            composable("connected_accounts") {
                val publishingViewModel: PublishingViewModel = viewModel(
                    factory = PublishingViewModel.Factory(app.publishingRepository)
                )
                ConnectedAccountsScreen(
                    businessRepository = app.businessRepository,
                    publishingViewModel = publishingViewModel,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("post_detail/{postId}") { backStackEntry ->
                val postId = backStackEntry.arguments?.getString("postId")
                val publishingViewModel: PublishingViewModel = viewModel(
                    factory = PublishingViewModel.Factory(app.publishingRepository)
                )
                if (postId != null) {
                    PostDetailScreen(
                        postId = postId,
                        viewModel = contentViewModel,
                        publishingViewModel = publishingViewModel,
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }

            composable(Screen.Notifications.route) {
                NotificationScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Content.route) {
                ContentScreen(
                    onAddClick = {
                        navController.navigate(Screen.GenerateContent.route)
                    },
                    viewModel = contentViewModel,
                    businessRepository = app.businessRepository
                )
            }

            composable(Screen.GenerateContent.route) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        Row(
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(44.dp),
                                onClick = {
                                    navController.popBackStack()
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        GenerateContentSheet(
                            onClose = {
                                navController.popBackStack()
                            },
                            viewModel = contentViewModel
                        )
                    }
                }
            }

            composable(Screen.Marketplace.route) {
                MarketplaceScreen(
                    businessRepository = app.businessRepository,
                    onAddBusinessData = {
                        navController.navigate(Screen.BusinessType.route)
                    }
                )
            }

            composable(Screen.Analytics.route) {
                AnalyticsScreen(
                    businessRepository = app.businessRepository,
                    onAddBusinessData = {
                        navController.navigate(Screen.BusinessType.route)
                    }
                )
            }

            composable(Screen.Profile.route) {
                val authViewModel: com.bytespath.marketplace.ui.viewmodel.AuthViewModel =
                    viewModel(
                        factory = com.bytespath.marketplace.ui.viewmodel.AuthViewModel.Factory(
                            app.authRepository
                        )
                    )

                ProfileScreen(
                    businessRepository = app.businessRepository,
                    onSetupProfile = {
                        navController.navigate(Screen.BusinessProfileSetup.route)
                    },
                    onEditProfile = {
                        navController.navigate(Screen.BusinessProfileEdit.route)
                    },
                    onOpenSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onAddBusinessData = {
                        navController.navigate(Screen.BusinessProfileSetup.route)
                    },
                    onStartTour = startTour,
                    onStartupScreenReady = onStartupScreenReady,
                    onSignOut = {
                        authViewModel.startCognitoSignOut { intent ->
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }

                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(0) {
                                inclusive = true
                            }
                        }
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    tokenManager = app.tokenManager,
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigateToDataSecurity = {
                        navController.navigate(Screen.DataSecurity.route)
                    },
                    onNavigateToPrivacyPolicy = {
                        navController.navigate(Screen.PrivacyPolicy.route)
                    },
                    onNavigateToTermsOfService = {
                        navController.navigate(Screen.TermsOfService.route)
                    },
                    onStartTour = startTour
                )
            }

            composable(Screen.DataSecurity.route) {
                DataSecurityScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.PrivacyPolicy.route) {
                PrivacyPolicyScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.TermsOfService.route) {
                TermsOfServiceScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // Homepage skeleton overlay stays visible while HomeScreen loads
        if (showHomeSplash) {
            SplashScreen(
                isHomeReady = isHomeReady,
                onTimeout = {
                    showHomeSplash = false
                }
            )
        }

        AppTourOverlay(
            navController = navController,
            isTourActive = isTourActive,
            currentStepIndex = tourStepIndex,
            onStepChange = {
                tourStepIndex = it
            },
            onFinishTour = {
                isTourActive = false
                navigationScope.launch {
                    app.tokenManager.setHasCompletedTour(true)
                }
            }
        )
    }
}
