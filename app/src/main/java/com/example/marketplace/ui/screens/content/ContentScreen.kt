package com.example.marketplace.ui.screens.content

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VpnKey

import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.runtime.*
import androidx.compose.runtime.produceState

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent

import com.example.marketplace.data.local.TokenManager
import com.example.marketplace.data.models.PostResponse
import com.example.marketplace.ui.theme.*
import com.example.marketplace.ui.viewmodel.ContentViewModel
import com.example.marketplace.data.models.BusinessResponse
import com.example.marketplace.data.repository.BusinessRepository
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException


// ============================================================
// CONTENT SCREEN
// ============================================================

@Composable
fun ContentScreen(
    onAddClick: () -> Unit,
    viewModel: ContentViewModel,
    businessRepository: BusinessRepository,
    tokenManager: TokenManager? = null
) {
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedPostId by remember { mutableStateOf<String?>(null) }
    var showGenerationErrorDialog by remember { mutableStateOf(false) }
    var errorRefreshAttempted by remember { mutableStateOf(false) }
    var generationErrorMessage by remember { mutableStateOf("") }

    // Keep local status changes visible while the ViewModel refreshes server state.
    val localPostStatuses = remember { mutableStateMapOf<String, String>() }

    // If generation fails, show the error in a dialog and reload saved posts once.
    // A failed refresh will not create an error-screen message or an endless retry loop.
    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is ContentViewModel.ContentUiState.Error -> {
                if (!errorRefreshAttempted) {
                    errorRefreshAttempted = true
                    generationErrorMessage = state.message
                    showGenerationErrorDialog = true
                    viewModel.loadPosts(
                        selectedFilter.takeUnless { it == "All" }?.lowercase()
                    )
                }
            }
            is ContentViewModel.ContentUiState.Success,
            is ContentViewModel.ContentUiState.Generating -> {
                errorRefreshAttempted = false
            }
            else -> Unit
        }
    }
    val businessResult by produceState<Result<BusinessResponse?>?>(null, businessRepository) {
        value = businessRepository.getMyBusiness()
    }

    var showApiKeyDialog by remember { mutableStateOf(false) }
    val savedApiKey by tokenManager?.customApiKey?.collectAsState(initial = "") ?: remember { mutableStateOf("") }

    // Show the selected post as a full-screen detail page.
    // Returning from PostDetailScreen restores the Content screen and its current state.
    selectedPostId?.let { postId ->
        PostDetailScreen(
            postId = postId,
            viewModel = viewModel,
            onBack = { selectedPostId = null }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,

        topBar = {
            ContentHeader(
                businessName = businessResult?.getOrNull()?.businessName,
                onManageApiKeyClick = { showApiKeyDialog = true }
            )
        },

        ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            ContentFilterChips(selectedFilter) { filter ->
                selectedFilter = filter
                viewModel.loadPosts(filter.takeUnless { it == "All" }?.lowercase())
            }

            Surface(
                onClick = onAddClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.padding(10.dp).size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Create Content",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Generate a new post for your business",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Create content",
                        tint = BrandOrange
                    )
                }
            }

            when (val state = uiState) {

                // ------------------------------------------------
                // LOADING
                // ------------------------------------------------

                is ContentViewModel.ContentUiState.Loading -> {

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            SkeletonPostCard()
                        }
                    }
                }

                // ------------------------------------------------
                // GENERATING AI CONTENT
                // ------------------------------------------------

                is ContentViewModel.ContentUiState.Generating -> {

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            SkeletonPostCard(
                                showGeneratingMessage = true
                            )
                        }
                    }
                }

                // ------------------------------------------------
                // SUCCESS
                // ------------------------------------------------

                is ContentViewModel.ContentUiState.Success -> {
                    val visiblePosts = state.posts.filter { post ->
                        selectedFilter == "All" ||
                                post.status.equals(selectedFilter, ignoreCase = true)
                    }

                    if (visiblePosts.isEmpty()) {

                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            EmptyContentState(
                                selectedFilter = selectedFilter,
                                hasAnyPosts = state.hasAnyPosts
                            )
                        }

                    } else {

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {

                            itemsIndexed(
                                items = visiblePosts,
                                key = { _, post -> post.id }
                            ) { index, post ->

                                PostItem(
                                    post = post,
                                    postNumber = index + 1,
                                    viewModel = viewModel,
                                    statusOverride = localPostStatuses[post.id],
                                    onStatusChanged = { newStatus ->
                                        localPostStatuses[post.id] = newStatus
                                    },
                                    onPostClick = { postId ->
                                        selectedPostId = postId
                                    }
                                )
                            }
                        }
                    }
                }

                // ------------------------------------------------
                // ERROR
                // The error is shown in a popup. Keep the screen clean;
                // the automatic reload above restores locally saved posts.
                // ------------------------------------------------

                is ContentViewModel.ContentUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        EmptyContentState(
                            selectedFilter = selectedFilter,
                            hasAnyPosts = false
                        )
                    }
                }
            }
        }
    }

    if (showGenerationErrorDialog) {
        AlertDialog(
            onDismissRequest = { showGenerationErrorDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Content generation failed",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = generationErrorMessage.ifBlank {
                        "Your post could not be generated. Your previously saved posts have been reloaded."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showGenerationErrorDialog = false }
                ) {
                    Text("OK", color = BrandOrange, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showApiKeyDialog) {
        ManageApiKeyDialog(
            initialKey = savedApiKey ?: "",
            onDismiss = { showApiKeyDialog = false },
            onSave = { newKey ->
                scope.launch {
                    tokenManager?.saveCustomApiKey(newKey)
                }
            }
        )
    }
}


// ============================================================
// MANAGE API KEY DIALOG
// ============================================================

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ManageApiKeyDialog(
    initialKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var apiKey by remember { mutableStateOf(initialKey) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VpnKey, contentDescription = null, tint = BrandOrange)
                Spacer(Modifier.width(10.dp))
                Text("Manage API Key", fontWeight = FontWeight.Bold)
            }
            Text(
                "If you ran out of your daily post generation limit, you can enter your own custom API key to keep running the post generation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API key") },
                placeholder = { Text("Enter your custom API key") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandOrange,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            MkPrimaryButton(
                onClick = {
                    onSave(apiKey)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Key", fontWeight = FontWeight.Bold)
            }
            MkTextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }
        }
    }
}


// ============================================================
// SKELETON POST CARD
// ============================================================

@Composable
fun SkeletonPostCard(
    showGeneratingMessage: Boolean = false
) {

    val infiniteTransition = rememberInfiniteTransition(
        label = "post_skeleton"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 900,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )

    val skeletonColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            // Occasion and status placeholders

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .width(105.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(skeletonColor)
                )

                Spacer(
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(skeletonColor)
                )
            }

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            // Generated image placeholder

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(skeletonColor),
                contentAlignment = Alignment.Center
            ) {

                if (showGeneratingMessage) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Surface(
                            shape = CircleShape,
                            color = BrandOrange.copy(alpha = 0.12f),
                            modifier = Modifier.size(64.dp)
                        ) {

                            Box(
                                contentAlignment = Alignment.Center
                            ) {

                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = BrandOrange,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Text(
                            text = "Creating your content",
                            style = MaterialTheme.typography.titleMedium,
                            color = Grey600,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(
                            modifier = Modifier.height(6.dp)
                        )

                        Text(
                            text = "AI is generating your creative...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Grey600,
                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        CircularProgressIndicator(
                            color = BrandOrange,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(14.dp)
            )

            // Download and share placeholders

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Box(
                    modifier = Modifier
                        .width(112.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(skeletonColor)
                )

                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(skeletonColor)
                )
            }

            Spacer(
                modifier = Modifier.height(20.dp)
            )

            // Caption placeholders

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(skeletonColor)
            )

            Spacer(
                modifier = Modifier.height(9.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.80f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(skeletonColor)
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            // Hashtag placeholder

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(skeletonColor)
            )

            Spacer(
                modifier = Modifier.height(20.dp)
            )

            // Approval action placeholders

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(skeletonColor)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(skeletonColor)
                )
            }
        }
    }
}


// ============================================================
// POST STATUS BADGE
// ============================================================

@Composable
fun PostStatusBadge(status: String) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val normalizedStatus = status.trim().lowercase()
    val label: String
    val contentColor: Color
    when (normalizedStatus) {
        "pending" -> {
            label = "Pending"
            contentColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFB76E00)
        }
        "approved" -> {
            label = "Approved"
            contentColor = if (isDark) Color(0xFF81C784) else Color(0xFF16834A)
        }
        "rejected" -> {
            label = "Rejected"
            contentColor = if (isDark) Color(0xFFE57373) else Color(0xFFC62828)
        }
        "scheduled" -> {
            label = "Scheduled"
            contentColor = if (isDark) Color(0xFFBA68C8) else Color(0xFF6D43C6)
        }
        else -> {
            label = normalizedStatus.replaceFirstChar { it.uppercase() }.ifBlank { "Unknown" }
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    Text(
        text = label,
        color = contentColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}


// ============================================================
// POST ITEM CARD
// ============================================================

@Composable
fun PostItem(
    post: PostResponse,
    postNumber: Int = 1,
    viewModel: ContentViewModel,
    statusOverride: String? = null,
    onStatusChanged: (String) -> Unit = {},
    onPostClick: (String) -> Unit = {}
) {
    val displayStatus = statusOverride ?: post.status
    val normalizedStatus = displayStatus.trim().lowercase()

    val statusBorderColor = when (normalizedStatus) {
        "pending"   -> Color(0xFFE0A21A)
        "approved"  -> Color(0xFF16834A)
        "rejected"  -> Color(0xFFC62828)
        "scheduled" -> Color(0xFF6D43C6)
        else        -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = { onPostClick(post.id) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, statusBorderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // ---- Row 1: Post # · Occasion title · Status badge ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AccentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "#$postNumber",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = post.occasion?.takeIf { it.isNotBlank() } ?: "Post $postNumber",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.width(8.dp))
                PostStatusBadge(status = displayStatus)
            }

            // ---- Row 2: Thumbnail (left) + Caption preview (right) ----
            val imageUrl = post.generatedImage?.takeIf { it.isNotBlank() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Thumbnail
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (imageUrl != null) {
                        SubcomposeAsyncImage(
                            model = imageUrl,
                            contentDescription = "Post thumbnail",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        ) {
                            when (painter.state) {
                                is AsyncImagePainter.State.Loading -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = AccentColor,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                is AsyncImagePainter.State.Error -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "?",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                else -> SubcomposeAsyncImageContent()
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No image",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Caption preview + hashtag snippet
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    if (post.hashtags.isNotEmpty()) {
                        Text(
                            text = post.hashtags.take(3).joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = Info,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ---- Row 3: Approve / Reject for pending (compact) ----
            if (normalizedStatus == "pending") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onStatusChanged("rejected")
                            viewModel.rejectPost(post.id)
                        },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFC62828)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "Reject",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onStatusChanged("approved")
                            viewModel.approvePost(post.id)
                        },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF16834A)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Approve",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Approve", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }

            // ---- Bottom hint row ----
            HorizontalDivider(
                color = statusBorderColor.copy(alpha = 0.20f),
                thickness = 1.dp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View full details",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}


// ============================================================
// DOWNLOAD GENERATED IMAGE
// ============================================================

fun downloadImageToDevice(
    context: Context,
    imageUrl: String?,
    title: String
) {

    if (imageUrl.isNullOrBlank()) {
        Toast.makeText(
            context,
            "Image URL is unavailable",
            Toast.LENGTH_SHORT
        ).show()

        return
    }

    try {

        val uri = Uri.parse(imageUrl)
        if (uri.scheme == "file") {
            saveGeneratedImageFile(context, uri)
            Toast.makeText(
                context,
                "Image saved to Pictures",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        require(uri.scheme == "http" || uri.scheme == "https") {
            "Unsupported image URI"
        }

        val request = DownloadManager.Request(uri).apply {

            setTitle("Downloading MarketUp Post Image")

            setDescription(
                "Saving AI creative image ($title) to Pictures..."
            )

            setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )

            setDestinationInExternalPublicDir(
                Environment.DIRECTORY_PICTURES,
                "MarketUp_${System.currentTimeMillis()}.jpg"
            )

            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }

        val manager = context.getSystemService(
            Context.DOWNLOAD_SERVICE
        ) as DownloadManager

        manager.enqueue(request)

        Toast.makeText(
            context,
            "Downloading image to Pictures folder...",
            Toast.LENGTH_SHORT
        ).show()

    } catch (_: Exception) {

        Toast.makeText(
            context,
            "Unable to start image download",
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun saveGeneratedImageFile(context: Context, sourceUri: Uri) {
    val source = File(sourceUri.path ?: throw IOException("Image file path is missing."))
    if (!source.isFile) throw IOException("Generated image file is unavailable.")

    val extension = source.extension.lowercase().takeIf {
        it in setOf("png", "jpg", "jpeg", "webp")
    } ?: "png"
    val mimeType = when (extension) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "image/png"
    }
    val fileName = "MarketUp_${System.currentTimeMillis()}.$extension"

    val destination = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/MarketUp"
            )
        }
        context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: throw IOException("Could not create a Pictures image entry.")
    } else {
        val pictures = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: throw IOException("Pictures storage is unavailable.")
        val directory = File(pictures, "MarketUp")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Could not create a Pictures folder.")
        }
        Uri.fromFile(File(directory, fileName))
    }

    try {
        val output = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.openOutputStream(destination)
        } else {
            File(destination.path!!).outputStream()
        } ?: throw IOException("Could not open the Pictures image.")
        output.use { stream ->
            source.inputStream().use { input -> input.copyTo(stream) }
        }
    } catch (exception: Exception) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.delete(destination, null, null)
        } else {
            destination.path?.let { File(it).delete() }
        }
        throw exception
    }
}


// ============================================================
// SHARE POST
// ============================================================

fun sharePostToSystem(
    context: Context,
    caption: String,
    hashtags: List<String>
) {

    val fullShareText = buildString {

        append(caption)

        if (hashtags.isNotEmpty()) {
            append("\n\n")
            append(hashtags.joinToString(" "))
        }
    }

    val intent = Intent(Intent.ACTION_SEND).apply {

        type = "text/plain"

        putExtra(
            Intent.EXTRA_TEXT,
            fullShareText
        )
    }

    val chooser = Intent.createChooser(
        intent,
        "Share AI Post via"
    )

    context.startActivity(chooser)
}


// ============================================================
// CONTENT HEADER
// ============================================================

@Composable
fun ContentHeader(
    businessName: String?,
    onManageApiKeyClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .statusBarsPadding()
            .padding(
                horizontal = 24.dp,
                vertical = 16.dp
            )
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Content",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = businessName ?: "Your saved posts",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            onClick = onManageApiKeyClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VpnKey,
                    contentDescription = "Manage API Key",
                    tint = BrandOrange,
                    modifier = Modifier.size(18.dp)
                )

                Text(
                    text = "API Key",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandOrange,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


// ============================================================
// CONTENT FILTER CHIPS
// ============================================================

@Composable
fun ContentFilterChips(selectedFilter: String, onFilterSelected: (String) -> Unit) {
    val filters = listOf("All", "Pending", "Approved", "Rejected", "Scheduled")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filters.forEach { filter ->
            FilterChip(
                selected = filter == selectedFilter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(filter)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandOrange,
                    selectedLabelColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (filter == selectedFilter) BrandOrange else MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}


// ============================================================
// EMPTY CONTENT STATE
// ============================================================

@Composable
fun EmptyContentState(
    selectedFilter: String,
    hasAnyPosts: Boolean
) {

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(
                horizontal = 48.dp
            )
        ) {

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(100.dp)
            ) {

                Box(
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = BrandOrange,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(32.dp)
            )

            if (hasAnyPosts) {
                Text(
                    text = "No $selectedFilter content here",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "No content yet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Tap the + button to generate your first post",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}