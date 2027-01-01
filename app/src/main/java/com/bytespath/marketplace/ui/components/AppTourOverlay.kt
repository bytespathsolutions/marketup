package com.bytespath.marketplace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.bytespath.marketplace.ui.navigation.Screen
import com.bytespath.marketplace.ui.theme.AccentColor

private val TourBottomNavigationSpace = 84.dp

data class TourStepData(
    val stepNumber: Int,
    val title: String,
    val screenName: String,
    val sectionName: String? = null,
    val description: String,
    val targetRoute: String,
    val icon: ImageVector
)

val tourSteps = listOf(
    TourStepData(
        stepNumber = 1,
        title = "Welcome to MarketUp",
        screenName = "Home Dashboard",
        sectionName = "Your Workspace",
        description = "Your dashboard gives you a quick overview of your business. You can see your business summary, connected social accounts and recently created posts in one place.",
        targetRoute = Screen.Home.route,
        icon = Icons.Default.Home
    ),
    TourStepData(
        stepNumber = 2,
        title = "Explore Your Content",
        screenName = "Content Workspace",
        sectionName = "Main Navigation",
        description = "Open the Content section to manage your social media posts. This is where you can create, review and organize your content.",
        targetRoute = Screen.Content.route,
        icon = Icons.Default.Dashboard
    ),
    TourStepData(
        stepNumber = 3,
        title = "Create New Content",
        screenName = "Content Workspace",
        sectionName = "Content Creation",
        description = "Start creating a new post from the Create Content option. This opens the AI content builder, where you can describe what you want to publish.",
        targetRoute = Screen.Content.route,
        icon = Icons.Default.AddCircle
    ),
    TourStepData(
        stepNumber = 4,
        title = "Describe Your Post",
        screenName = "Generate Content",
        sectionName = "Your Idea",
        description = "Enter the topic, product or occasion for your post. For example, you could write: 'Diwali special sale on our products'. Adding details helps AI create more relevant content.",
        targetRoute = Screen.GenerateContent.route,
        icon = Icons.Default.Edit
    ),
    TourStepData(
        stepNumber = 5,
        title = "Choose Your Post Style",
        screenName = "Generate Content",
        sectionName = "Type, Tone & Goal",
        description = "Choose the type of post you need, the tone you want to use and your main goal. For example, select Promotional Post, Professional tone and Sales goal.",
        targetRoute = Screen.GenerateContent.route,
        icon = Icons.Default.Tune
    ),
    TourStepData(
        stepNumber = 6,
        title = "Customize Your Content",
        screenName = "Generate Content",
        sectionName = "Content Options",
        description = "Choose what to include in your post:\n\n• Hashtags – Help people discover your post.\n• Call to Action – Encourage customers to take action.\n• Generate Image – Create a visual for your post.\n• Reel Idea – Get an idea for a short video.\n\nTurn options on or off depending on your needs.",
        targetRoute = Screen.GenerateContent.route,
        icon = Icons.Default.Tune
    ),
    TourStepData(
        stepNumber = 7,
        title = "Generate Your Post",
        screenName = "Generate Content",
        sectionName = "AI Generation",
        description = "Once your details are ready, generate your content. MarketUp uses AI to create a suitable caption and, when requested, a creative image for your post.",
        targetRoute = Screen.GenerateContent.route,
        icon = Icons.Default.AutoAwesome
    ),
    TourStepData(
        stepNumber = 8,
        title = "Review and Share",
        screenName = "Content Workspace",
        sectionName = "Your Generated Posts",
        description = "Your generated posts appear in the content feed. Review the result, approve posts you like, download your creative or share it through the available sharing options.",
        targetRoute = Screen.Content.route,
        icon = Icons.Default.CheckCircle
    ),
    TourStepData(
        stepNumber = 9,
        title = "Explore the Marketplace",
        screenName = "Marketplace",
        sectionName = "Marketing Resources",
        description = "Discover useful marketing templates, resources and partner offers. The Marketplace helps you find additional tools and opportunities to support your business growth.",
        targetRoute = Screen.Marketplace.route,
        icon = Icons.Default.Storefront
    ),
    TourStepData(
        stepNumber = 10,
        title = "Understand Your Performance",
        screenName = "Analytics Dashboard",
        sectionName = "Business Insights",
        description = "Track your social media performance and understand how your content is doing. Explore engagement, post performance and growth insights to make better marketing decisions.",
        targetRoute = Screen.Analytics.route,
        icon = Icons.Default.Analytics
    ),
    TourStepData(
        stepNumber = 11,
        title = "Manage Your Account",
        screenName = "Profile & Settings",
        sectionName = "Account Management",
        description = "Manage your business information, brand voice and custom API key from your profile and settings. You can also restart this quick tour whenever you need help.",
        targetRoute = Screen.Profile.route,
        icon = Icons.Default.Person
    )
)

@Composable
fun AppTourOverlay(
    navController: NavHostController,
    isTourActive: Boolean,
    currentStepIndex: Int,
    onStepChange: (newIndex: Int) -> Unit,
    onFinishTour: () -> Unit
) {
    if (!isTourActive) return

    val currentStep = tourSteps.getOrNull(currentStepIndex) ?: return
    val accent = AccentColor
    val colors = MaterialTheme.colorScheme
    var cardTopPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    fun finishTourAndReturnHome() {
        navController.navigate(Screen.Home.route) {
            popUpTo(Screen.Home.route) {
                inclusive = false
            }
            launchSingleTop = true
        }
        onFinishTour()
    }

    LaunchedEffect(currentStepIndex) {
        val target = currentStep.targetRoute
        if (navController.currentDestination?.route != target) {
            navController.navigate(target) {
                launchSingleTop = true
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Translucent glass layer is limited to the area above the tour card.
        // The area below the card remains completely untouched.
        if (cardTopPx > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(with(density) { cardTopPx.toDp() })
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.50f))
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .onGloballyPositioned { coordinates ->
                    cardTopPx = coordinates.positionInRoot().y
                }
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime)
                )
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = TourBottomNavigationSpace + 8.dp
                ),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            contentColor = colors.onSurface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                colors.outlineVariant.copy(alpha = 0.65f)
            ),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = currentStep.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "QUICK TOUR",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Step ${currentStepIndex + 1} of ${tourSteps.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (currentStepIndex > 0) {
                            Text(
                                text = "Previous",
                                modifier = Modifier.clickable {
                                    onStepChange(currentStepIndex - 1)
                                },
                                color = accent,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (currentStepIndex == tourSteps.lastIndex) "Finish" else "Next",
                            modifier = Modifier.clickable {
                                if (currentStepIndex < tourSteps.lastIndex) {
                                    onStepChange(currentStepIndex + 1)
                                } else {
                                    finishTourAndReturnHome()
                                }
                            },
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onFinishTour,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close tour",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Progress bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                (currentStepIndex + 1).toFloat() / tourSteps.size
                            )
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent)
                    )
                }

                // Main information
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currentStep.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )

                    Text(
                        text = currentStep.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.25
                    )
                }

                // Screen location
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.55f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "WHERE TO FIND IT",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )

                        Text(
                            text = currentStep.screenName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                    }

                    currentStep.sectionName?.let { section ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Spacer(Modifier.width(18.dp))

                            Icon(
                                imageVector = Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )

                            Text(
                                text = section,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                // Step indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(tourSteps.size) { index ->
                        val selected = index == currentStepIndex

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(
                                    width = if (selected) 19.dp else 6.dp,
                                    height = 6.dp
                                )
                                .clip(CircleShape)
                                .background(
                                    if (selected) accent
                                    else colors.outlineVariant
                                )
                        )
                    }
                }


            }
        }
    }
}
