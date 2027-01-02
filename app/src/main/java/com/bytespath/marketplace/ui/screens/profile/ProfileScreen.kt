package com.bytespath.marketplace.ui.screens.profile
import com.bytespath.marketplace.ui.theme.MkPrimaryButton
import com.bytespath.marketplace.ui.theme.MkSecondaryButton
import com.bytespath.marketplace.ui.theme.MkOutlinedButton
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.repository.BusinessRepository
import com.bytespath.marketplace.ui.components.AbstractShapesArt
import com.bytespath.marketplace.ui.theme.BrandOrange

@Composable
fun ProfileScreen(
    businessRepository: BusinessRepository,
    onSignOut: () -> Unit,
    onSetupProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onAddBusinessData: () -> Unit = onSetupProfile,
    onStartTour: () -> Unit = {},
    onStartupScreenReady: () -> Unit = {}
) {
    val businessResult by produceState<Result<BusinessResponse?>?>(null, businessRepository) {
        value = businessRepository.getLocalBusinessProfile()
    }

    val result = businessResult
    var showSignOutConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(result) {
        if (result != null) {
            withFrameNanos { }
            onStartupScreenReady()
        }
    }

    if (showSignOutConfirmation) {
        SignOutConfirmationBottomSheet(
            onDismiss = { showSignOutConfirmation = false },
            onConfirmSignOut = {
                showSignOutConfirmation = false
                onSignOut()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            result == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandOrange)
                }
            }

            result.isFailure -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .statusBarsPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        result.exceptionOrNull()?.message
                            ?: "Business profile is unavailable",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                val business = result.getOrNull()

                if (
                    business == null ||
                    business.businessName.isBlank() ||
                    business.sector.isBlank()
                ) {
                    EmptyBusinessProfile(
                        onSignOut = { showSignOutConfirmation = true },
                        onAddBusinessData = onAddBusinessData,
                        onOpenSettings = onOpenSettings,
                        onStartTour = onStartTour
                    )
                } else {
                    ProfileContent(
                        business = business,
                        onSignOut = { showSignOutConfirmation = true },
                        onEditProfile = onEditProfile,
                        onOpenSettings = onOpenSettings,
                        onStartTour = onStartTour
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignOutConfirmationBottomSheet(
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val sheetHeight = (screenHeight * 0.25f).coerceAtLeast(180.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp
        ),
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            ) {}
        },
        scrimColor = Color.Black.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight - 32.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Sign out?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Are you sure you want to sign out of your account?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MkSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        "Cancel",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                MkPrimaryButton(
                    onClick = onConfirmSignOut,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        "Sign out",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyBusinessProfile(
    onSignOut: () -> Unit,
    onAddBusinessData: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartTour: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp,
                top = 20.dp,
                end = 20.dp,
                bottom = 96.dp + WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Profile",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onStartTour,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.HelpOutline,
                            contentDescription = "Help and app tour",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = BrandOrange.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.5.dp,
                        BrandOrange.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = BrandOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = onSignOut,
                    shape = CircleShape,
                    color = Color(0xFFFF3B30).copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Logout,
                            contentDescription = "Sign out",
                            tint = Color(0xFFFF3B30),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Set up your business profile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    "Add your business details to personalize your workspace. You can review and edit everything before saving.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = onAddBusinessData,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandOrange
            )
        ) {
            Text(
                "Add your business data",
                fontWeight = FontWeight.Bold
            )
        }

        SignOutAction(onSignOut)
    }
}

@Composable
private fun ProfileContent(
    business: BusinessResponse,
    onSignOut: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartTour: () -> Unit
) {
    val listState = rememberLazyListState()
    var isExpanded by remember { mutableStateOf(true) }

    val shouldExpand by remember {
        derivedStateOf {
            if (
                listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > 100
            ) {
                false
            } else if (
                listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset < 20
            ) {
                true
            } else {
                null
            }
        }
    }

    LaunchedEffect(shouldExpand) {
        shouldExpand?.let { isExpanded = it }
    }

    val cardBgColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val iconBgColor = MaterialTheme.colorScheme.surfaceVariant
    val iconTint = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                bottomStart = 32.dp,
                bottomEnd = 32.dp
            ),
            color = cardBgColor,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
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
                        .padding(
                            start = 22.dp,
                            end = 22.dp,
                            top = 14.dp,
                            bottom = 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BrandOrange,
                                modifier = Modifier.size(
                                    if (isExpanded) 54.dp else 40.dp
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Business,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(
                                            if (isExpanded) 24.dp else 18.dp
                                        )
                                    )
                                }
                            }

                            if (!isExpanded) {
                                Text(
                                    business.businessName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = textColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // HELP / QUESTION BUTTON
                            Surface(
                                onClick = onStartTour,
                                shape = CircleShape,
                                color = BrandOrange.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = "Help and app tour",
                                        tint = BrandOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

// SETTINGS BUTTON
                            Surface(
                                onClick = onOpenSettings,
                                shape = CircleShape,
                                color = BrandOrange.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = BrandOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onSignOut,
                                shape = CircleShape,
                                color = Color(0xFFFF3B30).copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Logout,
                                        contentDescription = "Sign out",
                                        tint = Color(0xFFFF3B30),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioNoBouncy
                            )
                        ) + fadeIn(
                            animationSpec = tween(
                                220,
                                easing = FastOutSlowInEasing
                            )
                        ),
                        exit = shrinkVertically(
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioNoBouncy
                            )
                        ) + fadeOut(
                            animationSpec = tween(
                                180,
                                easing = FastOutSlowInEasing
                            )
                        )
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    business.businessName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = textColor,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    listOfNotNull(
                                        business.sector,
                                        business.subSector?.takeIf(String::isNotBlank)
                                    ).joinToString("  ·  "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subTextColor
                                )

                                business.city?.takeIf(String::isNotBlank)?.let { city ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = BrandOrange,
                                            modifier = Modifier.size(17.dp)
                                        )

                                        Spacer(Modifier.width(5.dp))

                                        Text(
                                            city,
                                            color = subTextColor,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = onEditProfile,
                                shape = RoundedCornerShape(50),
                                color = BrandOrange.copy(alpha = 0.15f),
                                border = BorderStroke(
                                    1.dp,
                                    BrandOrange.copy(alpha = 0.40f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = 20.dp,
                                        vertical = 9.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Edit business profile",
                                        color = BrandOrange,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                onClick = { isExpanded = !isExpanded },
                                indication = null,
                                interactionSource = remember {
                                    MutableInteractionSource()
                                }
                            )
                            .padding(
                                top = 4.dp,
                                bottom = 2.dp
                            ),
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

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 20.dp,
                bottom = 96.dp + WindowInsets.navigationBars
                    .asPaddingValues()
                    .calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                ProfileSection(title = "Business profile") {
                    ProfileValue("About", business.description)
                    ProfileValue("Address", business.address)
                    ProfileValue("Phone", business.phone)
                    ProfileValue("WhatsApp", business.whatsapp)
                    ProfileValue("Website", business.website)
                    ProfileValue("Target audience", business.targetAudience)
                }
            }

            item {
                ProfileSection(title = "Brand voice") {
                    ProfileValue("Personality", business.brandPersonality)
                    ProfileValue("Tone", business.toneOfVoice)
                    ProfileValue(
                        "Preferred call to action",
                        business.preferredCta
                    )

                    if (business.brandColors.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Brand colors",
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                business.brandColors.forEach { colorHex ->
                                    val color = runCatching {
                                        Color(
                                            android.graphics.Color.parseColor(colorHex)
                                        )
                                    }.getOrDefault(BrandOrange)

                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val handles = business.socialHandles.filterValues(String::isNotBlank)

                ProfileSection(title = "Social handles") {
                    if (handles.isEmpty()) {
                        Text(
                            "No social handles saved yet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        handles.forEach { (platform, handle) ->
                            ProfileValue(
                                platform.replaceFirstChar(Char::uppercase),
                                handle
                            )
                        }
                    }
                }
            }

            item {
                SignOutAction(onSignOut)
            }
        }
    }
}

@Composable
private fun SignOutAction(onSignOut: () -> Unit) {
    val redColor = Color(0xFFFF3B30)

    Surface(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = redColor.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            redColor.copy(alpha = 0.30f)
        )
    ) {
        Row(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Logout,
                contentDescription = null,
                tint = redColor,
                modifier = Modifier.size(20.dp)
            )

            Spacer(Modifier.width(9.dp))

            Text(
                "Sign out",
                color = redColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProfileSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                Modifier.padding(
                    horizontal = 18.dp,
                    vertical = 10.dp
                ),
                content = content
            )
        }
    }
}

@Composable
private fun ProfileValue(
    label: String,
    value: String?
) {
    value?.takeIf(String::isNotBlank)?.let {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                label,
                modifier = Modifier.weight(0.9f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.width(12.dp))

            Text(
                it,
                modifier = Modifier.weight(1.1f),
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
