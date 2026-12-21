package com.example.marketplace.ui.screens.profile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.marketplace.data.models.BusinessCreate
import com.example.marketplace.data.models.BusinessResponse
import com.example.marketplace.data.repository.BusinessRepository
import com.example.marketplace.ui.components.BrandSocialLogo
import com.example.marketplace.ui.viewmodel.PublishingViewModel
import com.example.marketplace.ui.theme.AccentColor
import com.example.marketplace.ui.theme.AccentColorLight
import com.example.marketplace.ui.theme.BrandOrange
import kotlinx.coroutines.launch

@Composable
fun ConnectedAccountsScreen(
    businessRepository: BusinessRepository,
    publishingViewModel: PublishingViewModel,
    onBack: () -> Unit
) {
    var business by remember { mutableStateOf<BusinessResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddAccountSheet by remember { mutableStateOf(false) }
    var showLinkAccountSheet by remember { mutableStateOf(false) }
    var isConnectingMeta by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val metaAccounts by publishingViewModel.accounts.collectAsState()
    val errorMessage by publishingViewModel.errorMessage.collectAsState()
    val isLinking by publishingViewModel.isLinking.collectAsState()
    val linkSuccess by publishingViewModel.linkSuccess.collectAsState()
    val linkError by publishingViewModel.linkError.collectAsState()

    val loadProfile = {
        scope.launch {
            isLoading = true
            business = businessRepository.getMyBusiness().getOrNull()
            publishingViewModel.loadConnectedAccounts()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadProfile()
    }

    LaunchedEffect(linkSuccess) {
        if (linkSuccess) {
            showLinkAccountSheet = false
            Toast.makeText(context, "Account successfully linked!", Toast.LENGTH_SHORT).show()
            loadProfile()
        }
    }

    // Automatically refresh connected accounts when returning from external browser (ON_RESUME)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                publishingViewModel.loadConnectedAccounts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun removeHandle(platformKey: String) {
        val currentBusiness = business ?: return
        val updatedHandles = currentBusiness.socialHandles.filterKeys { it != platformKey }
        val updateRequest = BusinessCreate(
            businessName = currentBusiness.businessName,
            ownerName = currentBusiness.ownerName,
            sector = currentBusiness.sector,
            subSector = currentBusiness.subSector,
            description = currentBusiness.description,
            address = currentBusiness.address,
            city = currentBusiness.city,
            phone = currentBusiness.phone,
            whatsapp = currentBusiness.whatsapp,
            email = currentBusiness.email,
            brandColors = currentBusiness.brandColors,
            brandPersonality = currentBusiness.brandPersonality,
            toneOfVoice = currentBusiness.toneOfVoice,
            targetAudience = currentBusiness.targetAudience,
            preferredCta = currentBusiness.preferredCta,
            socialHandles = updatedHandles,
            website = currentBusiness.website
        )
        scope.launch {
            businessRepository.saveLocalBusinessProfile(updateRequest)
            loadProfile()
        }
    }

    fun addHandle(platform: String, handle: String) {
        val currentBusiness = business ?: return
        val cleanedPlatform = platform.trim().lowercase()
        val cleanedHandle = handle.trim().let { if (!it.startsWith("@") && !it.startsWith("http")) "@$it" else it }
        val updatedHandles = currentBusiness.socialHandles + (cleanedPlatform to cleanedHandle)
        val updateRequest = BusinessCreate(
            businessName = currentBusiness.businessName,
            ownerName = currentBusiness.ownerName,
            sector = currentBusiness.sector,
            subSector = currentBusiness.subSector,
            description = currentBusiness.description,
            address = currentBusiness.address,
            city = currentBusiness.city,
            phone = currentBusiness.phone,
            whatsapp = currentBusiness.whatsapp,
            email = currentBusiness.email,
            brandColors = currentBusiness.brandColors,
            brandPersonality = currentBusiness.brandPersonality,
            toneOfVoice = currentBusiness.toneOfVoice,
            targetAudience = currentBusiness.targetAudience,
            preferredCta = currentBusiness.preferredCta,
            socialHandles = updatedHandles,
            website = currentBusiness.website
        )
        scope.launch {
            businessRepository.saveLocalBusinessProfile(updateRequest)
            loadProfile()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        "CONNECTED ACCOUNTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Manage Handles",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentColor)
            }
        } else {
            val handles = business?.socialHandles?.filterValues { it.isNotBlank() } ?: emptyMap()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 10.dp,
                    bottom = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        "Connect your social media platforms to seamlessly publish AI-generated posts and sync your audience branding.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Show error message if any connection failure occurs
                if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // --- Meta Connected Accounts Section ---
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AccentColorLight,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = AccentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Meta Integration",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Instagram Professional & Facebook Pages",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        scope.launch {
                                            isConnectingMeta = true
                                            try {
                                                publishingViewModel.getAuthorizationUrl()
                                                    .onSuccess { url ->
                                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                        context.startActivity(intent)
                                                    }
                                                    .onFailure {
                                                        // Error state managed by ViewModel
                                                    }
                                            } catch (_: Exception) {
                                                // Catch browser launch failures gracefully
                                            } finally {
                                                isConnectingMeta = false
                                            }
                                        }
                                    },
                                    enabled = !isConnectingMeta,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentColor),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    if (isConnectingMeta) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text("Connect Meta", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showLinkAccountSheet = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AccentColor)
                            ) {
                                Text("Link Existing MarketUp Account", color = AccentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            if (metaAccounts.isEmpty()) {
                                Text(
                                    "No Meta accounts connected yet. Tap 'Connect Meta' to authorize via Facebook login.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    metaAccounts.forEach { acc ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    BrandSocialLogo(platform = acc.platform)
                                                    Column {
                                                        Text(
                                                            acc.accountName,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            acc.platform.replaceFirstChar(Char::uppercase),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { publishingViewModel.disconnectAccount(acc.id) }
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "Disconnect",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- Manual Handles Section ---
                item {
                    Text(
                        "Manual Social Handles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (handles.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AccentColorLight,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Link,
                                            contentDescription = null,
                                            tint = AccentColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                Text(
                                    "No manual accounts added yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Add your social media handles (TikTok, Pinterest, etc.) to showcase on your workspace profile.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                Button(
                                    onClick = { showAddAccountSheet = true },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Manual Handle", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(handles.entries.toList()) { (platformKey, handleValue) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    BrandSocialLogo(platform = platformKey)
                                    Column {
                                        Text(
                                            platformKey.replaceFirstChar(Char::uppercase),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            handleValue,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                    onClick = { removeHandle(platformKey) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove account",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { showAddAccountSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Add Connected Account",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAccountSheet) {
        ConnectedAccountSheet(
            onDismiss = { showAddAccountSheet = false },
            onSave = { platform, handle ->
                addHandle(platform, handle)
            }
        )
    }

    if (showLinkAccountSheet) {
        AccountLinkBottomSheet(
            isLinking = isLinking,
            linkError = linkError,
            onDismiss = { showLinkAccountSheet = false },
            onLink = { email, password ->
                publishingViewModel.linkAccount(email, password)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountLinkBottomSheet(
    isLinking: Boolean,
    linkError: String?,
    onDismiss: () -> Unit,
    onLink: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Link Existing MarketUp Account",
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
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(
                "Enter your existing MarketUp account email and password to securely bind your Cognito session to your workspace.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!linkError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = linkError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Account Email") },
                placeholder = { Text("you@example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentColor)
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Account Password") },
                placeholder = { Text("••••••••") },
                singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentColor)
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (email.isNotBlank() && password.isNotBlank()) {
                        onLink(email.trim(), password)
                    }
                },
                enabled = email.isNotBlank() && password.isNotBlank() && !isLinking,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentColor),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLinking) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Linking Account...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Verify & Link Account", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectedAccountSheet(
    onDismiss: () -> Unit,
    onSave: (platform: String, handle: String) -> Unit
) {
    var expandedDropdown by remember { mutableStateOf(false) }
    var selectedPlatform by remember { mutableStateOf("Instagram") }
    var customPlatform by remember { mutableStateOf("") }
    var handleText by remember { mutableStateOf("") }

    val presetPlatforms = listOf(
        "Instagram",
        "Facebook",
        "Twitter / X",
        "LinkedIn",
        "WhatsApp",
        "YouTube",
        "Pinterest",
        "TikTok",
        "Custom App"
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Add Connected Account",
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
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(
                "Select a platform from the dropdown or enter a custom app name to connect to your workspace.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ExposedDropdownMenuBox(
                expanded = expandedDropdown,
                onExpandedChange = { expandedDropdown = !expandedDropdown }
            ) {
                OutlinedTextField(
                    value = selectedPlatform,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("App Platform") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                        focusedBorderColor = AccentColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                ExposedDropdownMenu(
                    expanded = expandedDropdown,
                    onDismissRequest = { expandedDropdown = false }
                ) {
                    presetPlatforms.forEach { platform ->
                        DropdownMenuItem(
                            text = { Text(platform, fontWeight = FontWeight.SemiBold) },
                            onClick = {
                                selectedPlatform = platform
                                expandedDropdown = false
                            }
                        )
                    }
                }
            }

            if (selectedPlatform == "Custom App") {
                OutlinedTextField(
                    value = customPlatform,
                    onValueChange = { customPlatform = it },
                    label = { Text("Custom App Name") },
                    placeholder = { Text("e.g. TikTok, Threads, Website") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentColor)
                )
            }

            OutlinedTextField(
                value = handleText,
                onValueChange = { handleText = it },
                label = { Text("Handle or Link") },
                placeholder = { Text("e.g. @mybusiness or https://...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AccentColor)
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val firstPlatform = if (selectedPlatform == "Custom App") customPlatform else selectedPlatform
                    if (firstPlatform.isNotBlank() && handleText.isNotBlank()) {
                        onSave(firstPlatform, handleText)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentColor),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Connection", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
