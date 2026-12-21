package com.example.marketplace.ui.screens.content

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.marketplace.MarketplaceApplication
import com.example.marketplace.data.models.PublishingJobDto
import com.example.marketplace.ui.components.BrandSocialLogo
import com.example.marketplace.ui.theme.AccentColor
import com.example.marketplace.ui.theme.BrandOrange
import com.example.marketplace.ui.theme.Info
import com.example.marketplace.ui.viewmodel.ContentViewModel
import com.example.marketplace.ui.viewmodel.PublishingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostDetailScreen(
    postId: String,
    viewModel: ContentViewModel,
    publishingViewModel: PublishingViewModel? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MarketplaceApplication
    val actualPublishingViewModel: PublishingViewModel = publishingViewModel ?: viewModel(
        factory = PublishingViewModel.Factory(app.publishingRepository)
    )

    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    val post = (uiState as? ContentViewModel.ContentUiState.Success)
        ?.posts
        ?.find { it.id == postId }

    var localStatusOverride by remember(post?.status) { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isSharing by remember(postId) { mutableStateOf(false) }

    val metaAccounts by actualPublishingViewModel.accounts.collectAsState()
    val publishingJobs by actualPublishingViewModel.publishingJobs.collectAsState()
    val isPublishing by actualPublishingViewModel.isPublishing.collectAsState()
    val publishingError by actualPublishingViewModel.publishingError.collectAsState()
    val postHistory by actualPublishingViewModel.postHistory.collectAsState()

    val selectedAccountIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(postId) {
        actualPublishingViewModel.loadConnectedAccounts()
        actualPublishingViewModel.loadPostHistory(postId)
    }

    val currentStatus = localStatusOverride ?: post?.status ?: "pending"

    val promptText = post?.imagePrompt?.takeIf { it.isNotBlank() }
        ?: post?.occasion?.takeIf { it.isNotBlank() }
        ?: post?.caption ?: ""

    val firstTwoWords = promptText.trim()
        .split("\\s+".toRegex())
        .take(2)
        .joinToString(" ")

    val headingTitle = if (firstTwoWords.isNotBlank()) {
        "Post prompt : $firstTwoWords"
    } else {
        "Post Review"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = headingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                )

                if (post != null) {
                    PostStatusBadge(status = currentStatus)
                } else {
                    Spacer(Modifier.width(42.dp))
                }
            }
        }
    ) { padding ->
        if (post == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Post details are unavailable or loading...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Generated Image Section
                val imageUrl = post.generatedImage?.takeIf { it.isNotBlank() }

                if (imageUrl != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            SubcomposeAsyncImage(
                                model = imageUrl,
                                contentDescription = "Generated Creative",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            ) {
                                when (painter.state) {
                                    is AsyncImagePainter.State.Loading -> Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = BrandOrange)
                                    }

                                    is AsyncImagePainter.State.Error -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "Creative image failed to render",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    else -> SubcomposeAsyncImageContent()
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AssistChip(
                                    onClick = {
                                        downloadImageToDevice(
                                            context = context,
                                            imageUrl = imageUrl,
                                            title = post.occasion ?: "Post"
                                        )
                                    },
                                    label = {
                                        Text(
                                            "Download Image",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )

                                AssistChip(
                                    onClick = {
                                        if (!isSharing) {
                                            scope.launch {
                                                isSharing = true
                                                try {
                                                    sharePostWithImage(
                                                        context = context,
                                                        imageSource = imageUrl,
                                                        caption = post.caption,
                                                        hashtags = post.hashtags
                                                    )
                                                } catch (e: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        "Unable to share image: ${e.message ?: "Unknown error"}",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } finally {
                                                    isSharing = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSharing,
                                    label = {
                                        Text(
                                            if (isSharing) "Preparing..." else "Share Post",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        if (isSharing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }

                // Post Caption Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "CAPTION",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 24.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (post.hashtags.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))

                            Text(
                                "HASHTAGS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                post.hashtags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Info.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = tag,
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = 6.dp
                                            ),
                                            color = Info,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Post Parameters / Details Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "POST METADATA",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        DetailBlock(
                            "Occasion / Topic",
                            post.occasion?.takeIf { it.isNotBlank() } ?: "General Post"
                        )

                        if (post.imagePrompt.isNotBlank()) {
                            DetailBlock("Image Prompt", post.imagePrompt)
                        }

                        DetailBlock(
                            "Created",
                            formatPostCreatedAt(post.createdAt)
                        )

                        DetailBlock(
                            "Generated By",
                            post.aiModelUsed.takeIf { it.isNotBlank() } ?: "Not available"
                        )

                        DetailBlock(
                            "Status",
                            currentStatus.replaceFirstChar(Char::uppercase)
                        )
                    }
                }

                // --- Phase 2B: Publish to Social Media Card (for Approved Posts) ---
                if (currentStatus == "approved") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                "PUBLISH TO SOCIAL MEDIA",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AccentColor
                            )

                            if (metaAccounts.isEmpty()) {
                                Text(
                                    "No Meta social accounts connected. Connect an Instagram Professional account or Facebook Page in Profile -> Connected Accounts to publish directly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Select target connected accounts to publish this post immediately:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    metaAccounts.forEach { acc ->
                                        val isChecked = selectedAccountIds.contains(acc.id)
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            onClick = {
                                                if (isChecked) {
                                                    selectedAccountIds.remove(acc.id)
                                                } else {
                                                    selectedAccountIds.add(acc.id)
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = isChecked,
                                                        onCheckedChange = { checked ->
                                                            if (checked) selectedAccountIds.add(acc.id) else selectedAccountIds.remove(acc.id)
                                                        }
                                                    )
                                                    BrandSocialLogo(platform = acc.platform)
                                                    Column {
                                                        Text(acc.accountName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                        Text(acc.platform.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!publishingError.isNullOrBlank()) {
                                    Text(
                                        text = publishingError ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                val hasActiveJobs = publishingJobs.any { it.postId == post.id && (it.status == "QUEUED" || it.status == "PUBLISHING") }

                                Button(
                                    onClick = {
                                        actualPublishingViewModel.publishNow(
                                            postId = post.id,
                                            targetAccountIds = selectedAccountIds.toList(),
                                            imageSource = post.generatedImage
                                        )
                                    },
                                    enabled = selectedAccountIds.isNotEmpty() && !isPublishing && !hasActiveJobs,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
                                ) {
                                    if (isPublishing) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Publishing...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Publish Now (${selectedAccountIds.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- Live Publishing Progress Jobs Section ---
                if (publishingJobs.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "PUBLISHING STATUS",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                TextButton(
                                    onClick = { actualPublishingViewModel.refreshJobStatuses(post.id) }
                                ) {
                                    Text("Refresh Status", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            publishingJobs.forEach { job ->
                                JobStatusCard(job = job)
                            }
                        }
                    }
                }

                // --- Publishing History Section ---
                if (postHistory != null && postHistory!!.jobs.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "PUBLISHING HISTORY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            postHistory!!.jobs.forEach { job ->
                                JobStatusCard(job = job)
                            }
                        }
                    }
                }

                // Immediate Visual Feedback Banner
                feedbackMessage?.let { message ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (currentStatus == "approved") {
                            Color(0xFFE8F7EE)
                        } else {
                            Color(0xFFFFEBEE)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (currentStatus == "approved") {
                                Color(0xFF16834A).copy(alpha = 0.35f)
                            } else {
                                Color(0xFFC62828).copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 12.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (currentStatus == "approved") {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.Cancel
                                },
                                contentDescription = null,
                                tint = if (currentStatus == "approved") {
                                    Color(0xFF16834A)
                                } else {
                                    Color(0xFFC62828)
                                },
                                modifier = Modifier.size(18.dp)
                            )

                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (currentStatus == "approved") {
                                    Color(0xFF16834A)
                                } else {
                                    Color(0xFFC62828)
                                }
                            )
                        }
                    }
                }

                // Approve & Reject Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            localStatusOverride = "rejected"
                            feedbackMessage = "Post marked as rejected"
                            viewModel.rejectPost(post.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (currentStatus == "rejected") {
                                Color(0xFFC62828)
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (currentStatus == "rejected") {
                                Color(0xFFC62828)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    ) {
                        Icon(
                            Icons.Default.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (currentStatus == "rejected") "Rejected" else "Reject",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = {
                            localStatusOverride = "approved"
                            feedbackMessage = "Post approved successfully!"
                            viewModel.approvePost(post.id)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16834A),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (currentStatus == "approved") "Approved ✓" else "Approve",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(
                    Modifier.height(
                        100.dp + WindowInsets.navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding()
                    )
                )
            }
        }
    }
}

@Composable
private fun JobStatusCard(job: PublishingJobDto) {
    val (bgColor, borderColor, textColor) = when (job.status) {
        "PUBLISHED" -> Triple(Color(0xFFE8F7EE), Color(0xFF16834A), Color(0xFF16834A))
        "FAILED" -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), Color(0xFFC62828))
        "REQUIRES_RECONCILIATION" -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), Color(0xFFE65100))
        else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.onSurface)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrandSocialLogo(platform = job.platform)
                    Text(
                        job.accountName ?: job.platform.replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = borderColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        job.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }

            if (job.status == "REQUIRES_RECONCILIATION") {
                Text(
                    "Publishing status uncertain on Meta Graph API. Please check your social media page before retrying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (!job.errorMessage.isNullOrBlank()) {
                Text(
                    job.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor
                )
            } else if (!job.platformPostId.isNullOrBlank()) {
                Text(
                    "Post ID: ${job.platformPostId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor
                )
            }
        }
    }
}

private fun formatPostCreatedAt(createdAt: String): String {
    val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
    return runCatching {
        Instant.parse(createdAt)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }.getOrElse {
        createdAt
    }
}

@Composable
private fun DetailBlock(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun downloadImageToDevice(context: Context, imageUrl: String, title: String) {
    Toast.makeText(context, "Downloading image...", Toast.LENGTH_SHORT).show()
    val scope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO)
    scope.launch {
        try {
            val bytes = if (imageUrl.startsWith("data:image")) {
                val base64Data = imageUrl.substringAfter(",")
                Base64.decode(base64Data, Base64.DEFAULT)
            } else {
                URL(imageUrl).readBytes()
            }
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val fileName = "MarketUp_${title.replace("[^a-zA-Z0-9]".toRegex(), "_")}_${System.currentTimeMillis()}.png"
            val file = File(downloadsDir, fileName)
            file.writeBytes(bytes)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Saved to Downloads: ${file.name}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to download image: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}

private fun sharePostWithImage(context: Context, imageSource: String, caption: String, hashtags: List<String>) {
    val scope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO)
    scope.launch {
        try {
            val bytes = if (imageSource.startsWith("data:image")) {
                val base64Data = imageSource.substringAfter(",")
                Base64.decode(base64Data, Base64.DEFAULT)
            } else {
                URL(imageSource).readBytes()
            }

            val cacheDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val imageFile = File(cacheDir, "shared_post_${System.currentTimeMillis()}.png")
            imageFile.writeBytes(bytes)

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val fullText = buildString {
                append(caption)
                if (hashtags.isNotEmpty()) {
                    append("\n\n")
                    append(hashtags.joinToString(" "))
                }
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, fullText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooserIntent = Intent.createChooser(shareIntent, "Share Post via")
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                context.startActivity(chooserIntent)
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to share post: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
