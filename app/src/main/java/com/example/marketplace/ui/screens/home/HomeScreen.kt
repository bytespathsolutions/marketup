package com.example.marketplace.ui.screens.home

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.marketplace.MarketplaceApplication
import com.example.marketplace.data.models.BusinessResponse
import com.example.marketplace.data.models.PostResponse
import com.example.marketplace.data.models.SocialAccountDto
import com.example.marketplace.ui.components.AbstractShapesArt
import com.example.marketplace.ui.components.BrandSocialLogo
import com.example.marketplace.ui.theme.AccentColor
import com.example.marketplace.ui.theme.AccentColorLight
import com.example.marketplace.ui.theme.BrandOrange
import com.example.marketplace.ui.theme.MkPrimaryButton
import com.example.marketplace.ui.theme.MkStatusChip
import com.example.marketplace.ui.viewmodel.HomeViewModel
import com.example.marketplace.ui.viewmodel.PublishingViewModel
import kotlinx.coroutines.launch


// ============================================================
// HOME SCREEN
// ============================================================

@Composable
fun HomeScreen(
    onAddBusinessData: () -> Unit,
    onStartTour: () -> Unit,
    onPostClick: (postId: String) -> Unit,
    onNavigateToConnectedAccounts: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onStartupScreenReady: () -> Unit
) {

    val context = LocalContext.current

    val app = context.applicationContext as MarketplaceApplication

    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            app.businessRepository,
            app.postRepository
        )
    )

    val publishingViewModel: PublishingViewModel = viewModel(
        factory = PublishingViewModel.Factory(app.publishingRepository)
    )

    val uiState by viewModel.uiState.collectAsState()
    val oauthAccounts by publishingViewModel.accounts.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                publishingViewModel.loadConnectedAccounts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showAddAccountSheet by remember {
        mutableStateOf(false)
    }

    // Notify when startup loading is completed.

    LaunchedEffect(uiState) {
        if (uiState != HomeViewModel.HomeUiState.Loading) {
            withFrameNanos { }

            onStartupScreenReady()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->

        when (val state = uiState) {

            // ------------------------------------------------
            // LOADING
            // ------------------------------------------------

            HomeViewModel.HomeUiState.Loading -> {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),

                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator(
                        color = BrandOrange
                    )
                }
            }

            // ------------------------------------------------
            // SUCCESS
            // ------------------------------------------------

            is HomeViewModel.HomeUiState.Success -> {

                val listState = rememberLazyListState()
                var isExpanded by remember { mutableStateOf(true) }

                val shouldExpand by remember {
                    derivedStateOf {
                        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 100) {
                            false
                        } else if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 20) {
                            true
                        } else {
                            null
                        }
                    }
                }

                LaunchedEffect(shouldExpand) {
                    shouldExpand?.let { isExpanded = it }
                }

                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Integrated Top Position Header Banner
                    HomeHeaderBanner(
                        business = state.business,
                        isExpanded = isExpanded,
                        onToggleExpand = { isExpanded = !isExpanded },
                        onNotificationsClick = onNavigateToNotifications
                    )

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),

                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp,
                            bottom = 88.dp +
                                    WindowInsets.navigationBars
                                        .asPaddingValues()
                                        .calculateBottomPadding()
                        ),

                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        // BENTO GRID OVERVIEW & LIMITS
                        item {
                            HomeBentoOverviewSection(
                                posts = state.recentPosts,
                                business = state.business,
                                oauthAccountsCount = oauthAccounts.size
                            )
                        }

                        // CONNECTED ACCOUNTS & BUSINESS STATE

                        item {

                            val business = state.business

                            if (business == null) {

                                NoBusinessDataCard(
                                    onAddBusinessData = onAddBusinessData
                                )

                            } else {

                                ConnectedAccountsSection(
                                    business = business,
                                    oauthAccounts = oauthAccounts,
                                    onAddAccountClick = {
                                        showAddAccountSheet = true
                                    },
                                    onViewAllClick = onNavigateToConnectedAccounts
                                )
                            }
                        }

                        // COMPACT WORKFLOW TOUR BAR

                        item {

                            WorkflowTourBanner(
                                onStartTour = onStartTour
                            )
                        }

                        // RECENT POSTS

                        item {

                            RecentPostsSection(
                                posts = state.recentPosts,

                                onPostClick = { postId ->

                                    // Open the same detailed post
                                    // screen using the selected ID.

                                    onPostClick(postId)
                                }
                            )
                        }
                    }
                }
            }

            // ------------------------------------------------
            // ERROR
            // ------------------------------------------------

            is HomeViewModel.HomeUiState.Error -> {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),

                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        state.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    // --------------------------------------------------------
    // ADD CONNECTED ACCOUNT SHEET
    // --------------------------------------------------------

    if (showAddAccountSheet) {

        AddConnectedAccountBottomSheet(
            publishingViewModel = publishingViewModel,
            onDismiss = {
                showAddAccountSheet = false
            }
        )
    }
}


// ============================================================
// COMPACT WORKFLOW TOUR BANNER
// ============================================================

@Composable
private fun WorkflowTourBanner(
    onStartTour: () -> Unit
) {

    Surface(
        onClick = onStartTour,

        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),

        shape = RoundedCornerShape(50),

        color = MaterialTheme.colorScheme.surface,

        border = BorderStroke(
            0.5.dp,
            BrandOrange
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // ICON

            Surface(
                shape = CircleShape,
                color = BrandOrange,
                modifier = Modifier.size(28.dp)
            ) {

                Box(
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = "Workflow tour",

                        tint = Color.White,

                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // ONE-LINE TITLE

            Text(
                text = "Post Generation Tour",

                modifier = Modifier.weight(1f),

                style = MaterialTheme.typography.titleSmall,

                fontWeight = FontWeight.Bold,

                fontSize = 13.sp,

                maxLines = 1
            )

            // START TOUR TEXT (NO FILLED PILL BUTTON)

            Row(
                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {

                Text(
                    text = "Start Tour",

                    color = BrandOrange,

                    fontWeight = FontWeight.Bold,

                    fontSize = 12.sp,

                    maxLines = 1
                )

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,

                    tint = BrandOrange,

                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}


// ============================================================
// NO BUSINESS DATA CARD
// ============================================================

@Composable
private fun NoBusinessDataCard(
    onAddBusinessData: () -> Unit
) {

    Surface(
        onClick = onAddBusinessData,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.padding(20.dp),

            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Text(
                "No business data available",

                style = MaterialTheme.typography.titleMedium,

                fontWeight = FontWeight.SemiBold
            )

            Text(
                "There is no saved business profile to show. Add your business details to set up your workspace.",

                style = MaterialTheme.typography.bodyMedium,

                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            MkPrimaryButton(
                onClick = onAddBusinessData,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {

                Text(
                    "Add business data to get started",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


// ============================================================
// INTEGRATED TOP HEADER BANNER
// ============================================================

@Composable
private fun HomeHeaderBanner(
    business: BusinessResponse?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    val cardBgColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        color = cardBgColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AbstractShapesArt(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.35f)
            )

            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Workspace Label & Title & Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "YOUR WORKSPACE",
                            style = MaterialTheme.typography.labelMedium,
                            color = labelColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            business?.businessName ?: "Overview",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1
                        )
                    }

                    // Bell Icon
                    Surface(
                        onClick = onNotificationsClick,
                        shape = CircleShape,
                        color = AccentColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Collapsible Section (Sector, Description, City)
                AnimatedVisibility(
                    visible = isExpanded && business != null,
                    enter = expandVertically(
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        )
                    ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                    exit = shrinkVertically(
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        )
                    ) + fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (business != null) {
                            // Sector Tag
                            Text(
                                listOfNotNull(
                                    business.sector,
                                    business.subSector?.takeIf(String::isNotBlank)
                                ).joinToString("  ·  "),
                                style = MaterialTheme.typography.labelLarge,
                                color = subTextColor
                            )

                            // Description text
                            Text(
                                business.description?.takeIf(String::isNotBlank)
                                    ?: "Your business profile is active and ready.",
                                style = MaterialTheme.typography.titleMedium,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 24.sp,
                                maxLines = 2
                            )

                            // City location tag
                            business.city?.takeIf(String::isNotBlank)?.let { city ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = AccentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        city,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = subTextColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Edge Center Minimal Handle Dash
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClick = onToggleExpand,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        )
                        .padding(top = 4.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(textColor.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}


// ============================================================
// BENTO GRID OVERVIEW & LIMITS SECTION
// ============================================================

@Composable
private fun BentoStatusTile(
    label: String,
    count: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun BentoQuotaTile(
    title: String,
    total: Int,
    used: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val safeTotal = total.coerceAtLeast(1)
    val usage = (used.toFloat() / safeTotal).coerceIn(0f, 1f)
    val usagePercentage = (usage * 100).toInt()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "$usagePercentage% used",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$used of $total quota",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(usage.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun HomeBentoOverviewSection(
    posts: List<PostResponse>,
    business: BusinessResponse?,
    oauthAccountsCount: Int = 0
) {
    val totalPosts = posts.size
    val pendingCount = posts.count { it.status.equals("pending", ignoreCase = true) }
    val approvedCount = posts.count { it.status.equals("approved", ignoreCase = true) || it.status.equals("scheduled", ignoreCase = true) }
    val rejectedCount = posts.count { it.status.equals("rejected", ignoreCase = true) }
    val connectedChannelsCount = oauthAccountsCount + (business?.socialHandles?.count { it.value.isNotBlank() } ?: 0)

    // Monthly Quota & Usage
    val totalImageQuota = 15
    val imagedPostsCount = posts.count { !it.generatedImage.isNullOrBlank() }
    val totalWrittenQuota = 50
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Overview & Limits",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Text(
                    text = "$totalPosts total posts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Row 1: Status tiles in a single outlined surface, separated by thin dividers
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                BentoStatusTile(
                    label = "Approved",
                    count = approvedCount.toString(),
                    icon = Icons.Default.CheckCircle,
                    tint = Color(0xFF16834A),
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(56.dp)
                        .align(Alignment.CenterVertically),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                BentoStatusTile(
                    label = "Pending",
                    count = pendingCount.toString(),
                    icon = Icons.Default.HourglassTop,
                    tint = if (pendingCount > 0) Color(0xFFE0A21A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(56.dp)
                        .align(Alignment.CenterVertically),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                BentoStatusTile(
                    label = "Rejected",
                    count = rejectedCount.toString(),
                    icon = Icons.Default.Cancel,
                    tint = if (rejectedCount > 0) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(56.dp)
                        .align(Alignment.CenterVertically),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                BentoStatusTile(
                    label = "Channels",
                    count = connectedChannelsCount.toString(),
                    icon = Icons.Default.Share,
                    tint = AccentColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2: Bento Limit / Quota Tiles (Imaged Posts Remaining & Written Content Remaining) - Borderless
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoQuotaTile(
                title = "Imaged Posts",
                total = totalImageQuota,
                used = imagedPostsCount,
                icon = Icons.Default.Palette,
                accentColor = AccentColor,
                modifier = Modifier.weight(1f)
            )

            BentoQuotaTile(
                title = "Written Content",
                total = totalWrittenQuota,
                used = totalPosts,
                icon = Icons.Default.EditNote,
                accentColor = AccentColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}


// ============================================================
// CONNECTED ACCOUNTS SECTION
// ============================================================

@Composable
private fun ConnectedAccountsSection(
    business: BusinessResponse,
    oauthAccounts: List<SocialAccountDto>,
    onAddAccountClick: () -> Unit,
    onViewAllClick: () -> Unit = {}
) {
    val accounts = business.socialHandles.filterValues {
        it.isNotBlank()
    }
    val hasAnyAccount = oauthAccounts.isNotEmpty() || accounts.isNotEmpty()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Connected accounts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                onClick = onViewAllClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "View all",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "View all connected accounts",
                        tint = AccentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (!hasAnyAccount) {
            Surface(
                onClick = onAddAccountClick,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AccentColor.copy(alpha = 0.12f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Connect accounts",
                                tint = AccentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Connect Social Accounts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Link Instagram, Facebook or LinkedIn to publish directly",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.horizontalScroll(
                    rememberScrollState()
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                oauthAccounts.forEach { acc ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            AccentColor.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 10.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!acc.profilePictureUrl.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(acc.profilePictureUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = acc.accountName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    loading = {
                                        BrandSocialLogo(platform = acc.platform)
                                    },
                                    error = {
                                        BrandSocialLogo(platform = acc.platform)
                                    }
                                )
                            } else {
                                BrandSocialLogo(
                                    platform = acc.platform
                                )
                            }

                            Column {
                                Text(
                                    acc.platform.replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentColor
                                )

                                Text(
                                    acc.accountName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                accounts.forEach { (platform, handle) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 10.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BrandSocialLogo(
                                platform = platform
                            )

                            Column {
                                Text(
                                    platform.replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text(
                                    handle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // ADD CUSTOM APP TILE
                Surface(
                    onClick = onAddAccountClick,
                    shape = RoundedCornerShape(18.dp),
                    color = AccentColor.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.5.dp,
                        AccentColor.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 10.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AccentColor,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add app",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            "Add Channel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = AccentColor
                        )
                    }
                }
            }
        }
    }
}


// ============================================================
// ADD CONNECTED ACCOUNT BOTTOM SHEET
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddConnectedAccountBottomSheet(
    publishingViewModel: PublishingViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var connectingPlatform by remember { mutableStateOf<String?>(null) }
    var connectError by remember { mutableStateOf<String?>(null) }

    val connectedAccounts by publishingViewModel.accounts.collectAsState()
    val connectedPlatforms = remember(connectedAccounts) {
        connectedAccounts.map { it.platform.lowercase().trim() }.toSet()
    }

    val socialApps = listOf(
        Triple("Instagram", "Connect directly via Instagram Login", true),
        Triple("Facebook", "Connect directly via Facebook Pages", true),
        Triple("Twitter / X", "Coming soon", false),
        Triple("LinkedIn", "Coming soon", false),
        Triple("WhatsApp", "Coming soon", false),
        Triple("YouTube", "Coming soon", false),
        Triple("Pinterest", "Coming soon", false),
        Triple("TikTok", "Coming soon", false)
    ).filter { (appName, _, _) ->
        appName.lowercase().trim() !in connectedPlatforms
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Connect Social Accounts",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(36.dp),
                    onClick = onDismiss
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                "Select an app below to redirect and connect your channel directly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (connectError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = connectError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            socialApps.forEach { (appName, subtitle, isDirectOAuth) ->
                val isThisConnecting = connectingPlatform == appName
                Surface(
                    onClick = {
                        if (!isDirectOAuth) {
                            Toast.makeText(
                                context,
                                "$appName direct connection is coming soon",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Surface
                        }
                        if (connectingPlatform != null) return@Surface

                        scope.launch {
                            connectingPlatform = appName
                            connectError = null
                            val result = if (appName == "Instagram") {
                                publishingViewModel.getInstagramAuthorizationUrl()
                            } else {
                                publishingViewModel.getFacebookAuthorizationUrl()
                            }
                            result
                                .onSuccess { url ->
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                        onDismiss()
                                    } catch (e: Exception) {
                                        connectError = "Could not open browser: ${e.localizedMessage ?: "Unknown error"}"
                                    }
                                }
                                .onFailure { err ->
                                    connectError = err.localizedMessage ?: "Failed to start $appName connection"
                                }
                            connectingPlatform = null
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isDirectOAuth) AccentColor.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isDirectOAuth) 1f else 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BrandSocialLogo(platform = appName)

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isThisConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AccentColor
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Connect $appName",
                                tint = if (isDirectOAuth) AccentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}



// ============================================================
// RECENT POSTS SECTION
// ============================================================

@Composable
private fun RecentPostsSection(
    posts: List<PostResponse>,
    onPostClick: (postId: String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var showFilterMenu by remember { mutableStateOf(false) }

    val filterOptions = listOf("All", "Pending", "Approved", "Rejected")

    val filteredPosts = remember(posts, selectedFilter) {
        posts.filter { post ->
            when (selectedFilter) {
                "All" -> true
                "Approved" -> post.status.equals("approved", ignoreCase = true) || post.status.equals("scheduled", ignoreCase = true)
                else -> post.status.equals(selectedFilter, ignoreCase = true)
            }
        }.take(5)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // SECTION HEADER

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                "Recent content",

                style = MaterialTheme.typography.titleLarge,

                fontWeight = FontWeight.Bold,

                modifier = Modifier.weight(1f)
            )

            // FILTER ICON BUTTON & DROPDOWN MENU

            Box {
                Surface(
                    onClick = { showFilterMenu = !showFilterMenu },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter content",
                            tint = AccentColor,
                            modifier = Modifier.size(18.dp)
                        )

                        Text(
                            text = selectedFilter,
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                DropdownMenu(
                    expanded = showFilterMenu,
                    onDismissRequest = { showFilterMenu = false }
                ) {
                    filterOptions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    fontWeight = if (option == selectedFilter) FontWeight.Bold else FontWeight.Normal,
                                    color = if (option == selectedFilter) AccentColor else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                selectedFilter = option
                                showFilterMenu = false
                            }
                        )
                    }
                }
            }
        }

        // EMPTY STATE
        if (posts.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "No posts yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Generated posts will be saved on this device and appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filteredPosts.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "No $selectedFilter content",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "No posts match the selected \"$selectedFilter\" filter status.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // RECENT POST CARDS (MAX 5)
            filteredPosts.forEach { post ->
                Surface(
                    onClick = { onPostClick(post.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Title -> Status Hierarchy
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = post.occasion?.takeIf { it.isNotBlank() } ?: "Social Post",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            MkStatusChip(status = post.status)
                        }

                        // Preview / Caption snippet
                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp
                        )

                        // Action affordance row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "View details",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = AccentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
