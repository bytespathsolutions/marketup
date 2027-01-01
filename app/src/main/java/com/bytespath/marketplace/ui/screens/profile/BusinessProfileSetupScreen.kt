package com.bytespath.marketplace.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bytespath.marketplace.ui.theme.BrandOrange
import com.bytespath.marketplace.ui.viewmodel.BusinessProfileForm
import com.bytespath.marketplace.ui.viewmodel.BusinessProfileViewModel

@Composable
fun BusinessProfileSetupScreen(
    viewModel: BusinessProfileViewModel,
    isEditing: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    val stepTitles = listOf("Business details", "Contact details", "Brand voice")
    val updateForm: (BusinessProfileForm) -> Unit = { form ->
        validationMessage = null
        viewModel.updateForm(form)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { if (step > 0) step-- else onBack() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Text(
                        if (isEditing) "Edit business profile" else "Set up your business profile",
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(stepTitles.size) { index ->
                        Surface(
                            modifier = Modifier.weight(1f).height(4.dp),
                            shape = CircleShape,
                            color = if (index <= step) BrandOrange else MaterialTheme.colorScheme.outlineVariant
                        ) {}
                    }
                }
                Text(
                    "Step ${step + 1} of ${stepTitles.size} · ${stepTitles[step]}",
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        TextButton(onClick = { step--; validationMessage = null }) {
                            Text("Back")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(
                        onClick = {
                            validationMessage = null
                            if (step < stepTitles.lastIndex) {
                                validationMessage = viewModel.validateStep(step)
                                if (validationMessage == null) step++
                            } else {
                                viewModel.save(onSaved)
                            }
                        },
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                        enabled = !uiState.isLoading && !uiState.isSaving
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                if (step == stepTitles.lastIndex) {
                                    if (isEditing) "Save changes" else "Save profile"
                                } else {
                                    "Continue"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        when {
            uiState.isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BrandOrange)
            }
            uiState.error != null && uiState.form.businessName.isBlank() && isEditing -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(uiState.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::retryLoad) { Text("Try again") }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (step) {
                        0 -> BusinessDetailsFields(uiState.form, updateForm)
                        1 -> ContactFields(uiState.form, updateForm)
                        else -> BrandVoiceFields(uiState.form, updateForm)
                    }
                    (validationMessage ?: uiState.error)?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessDetailsFields(
    form: BusinessProfileForm,
    update: (BusinessProfileForm) -> Unit
) {
    Text("Tell us about your business", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("These details help tailor your workspace and content.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    ProfileInput("Business name *", form.businessName) { update(form.copy(businessName = it)) }
    ProfileInput("Business type *", form.sector) { update(form.copy(sector = it)) }
    ProfileInput("Sub-sector or niche", form.subSector) { update(form.copy(subSector = it)) }
    ProfileInput("Short description", form.description, singleLine = false) { update(form.copy(description = it)) }
}

@Composable
private fun ContactFields(
    form: BusinessProfileForm,
    update: (BusinessProfileForm) -> Unit
) {
    Text("How can customers reach you?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("Your name, email and phone may be prefilled from your Cognito account. Review and edit them as needed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    ProfileInput("Owner name", form.ownerName) { update(form.copy(ownerName = it)) }
    ProfileInput("Business email", form.email) { update(form.copy(email = it)) }
    ProfileInput("Phone", form.phone) { update(form.copy(phone = it)) }
    ProfileInput("WhatsApp", form.whatsapp) { update(form.copy(whatsapp = it)) }
    ProfileInput("Instagram handle", form.instagramHandle) { update(form.copy(instagramHandle = it)) }
    ProfileInput("Facebook handle", form.facebookHandle) { update(form.copy(facebookHandle = it)) }
    ProfileInput("City", form.city) { update(form.copy(city = it)) }
    ProfileInput("Address", form.address, singleLine = false) { update(form.copy(address = it)) }
    ProfileInput("Website", form.website) { update(form.copy(website = it)) }
}

@Composable
private fun BrandVoiceFields(
    form: BusinessProfileForm,
    update: (BusinessProfileForm) -> Unit
) {
    Text("Give your brand a voice", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text("You can change these preferences at any time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    ProfileInput("Brand personality", form.brandPersonality) { update(form.copy(brandPersonality = it)) }
    ProfileInput("Tone of voice", form.toneOfVoice) { update(form.copy(toneOfVoice = it)) }
    ProfileInput("Target audience", form.targetAudience, singleLine = false) { update(form.copy(targetAudience = it)) }
    ProfileInput("Preferred call to action", form.preferredCta, singleLine = false) { update(form.copy(preferredCta = it)) }
    Text(
        "Your profile is saved on this device. Authentication details are stored separately.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ProfileInput(
    label: String,
    value: String,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(16.dp)
    )
}
