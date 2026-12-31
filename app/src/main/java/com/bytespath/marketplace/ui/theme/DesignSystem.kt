package com.bytespath.marketplace.ui.theme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================
// SPACING & CORNER SCALE
// ============================================================

val Spacing4 = 4.dp
val Spacing8 = 8.dp
val Spacing12 = 12.dp
val Spacing16 = 16.dp
val Spacing20 = 20.dp
val Spacing24 = 24.dp
val Spacing32 = 32.dp

val CornerRadiusSmall = 8.dp
val CornerRadiusMedium = 12.dp
val CornerRadiusButton = 16.dp
val CornerRadiusCard = 20.dp
val CornerRadiusPill = 50.dp

// ============================================================
// BUTTONS
// ============================================================

@Composable
fun MkPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(CornerRadiusButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = AccentColor,
            disabledContainerColor = AccentColor.copy(alpha = 0.30f),
            disabledContentColor = BrandWhite.copy(alpha = 0.50f)
        )
    ) {
        content()
    }
}

@Composable
fun MkSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(CornerRadiusButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
        )
    ) {
        content()
    }
}

@Composable
fun MkOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(CornerRadiusButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContentColor = contentColor.copy(alpha = 0.30f)
        ),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (enabled) borderColor else borderColor.copy(alpha = 0.25f)
        )
    ) {
        content()
    }
}

@Composable
fun MkTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = AccentColor,
            disabledContentColor = AccentColor.copy(alpha = 0.30f)
        )
    ) {
        content()
    }
}

// ============================================================
// INPUT FIELDS
// ============================================================

@Composable
fun MkOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    shape: Shape = RoundedCornerShape(14.dp),
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { it() } },
        placeholder = placeholder?.let { { it() } },
        modifier = modifier,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        enabled = enabled,
        readOnly = readOnly,
        keyboardOptions = keyboardOptions,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedBorderColor = BrandOrange,
            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
        )
    )
}

// ============================================================
// CARDS
// ============================================================

@Composable
fun MkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(CornerRadiusCard),
    elevation: Dp = 0.dp,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            modifier = modifier,
            onClick = onClick,
            shape = shape,
            color = backgroundColor,
            border = border,
            shadowElevation = elevation,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Box(
                modifier = Modifier.padding(contentPadding),
                contentAlignment = Alignment.TopStart
            ) {
                content()
            }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = backgroundColor,
            border = border,
            shadowElevation = elevation,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Box(
                modifier = Modifier.padding(contentPadding),
                contentAlignment = Alignment.TopStart
            ) {
                content()
            }
        }
    }
}

// ============================================================
// STATUS CHIPS — semantic colors
// ============================================================

private data class MkStatusChipStyle(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun MkStatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    val style = when (val normalized = status.trim().lowercase()) {
        "pending" -> MkStatusChipStyle("Pending", Warning.copy(alpha = 0.14f), Warning, Icons.Default.HourglassTop)
        "approved" -> MkStatusChipStyle("Approved", Success.copy(alpha = 0.14f), Success, Icons.Default.CheckCircle)
        "rejected" -> MkStatusChipStyle("Rejected", Error.copy(alpha = 0.14f), Error, Icons.Default.Cancel)
        "scheduled" -> MkStatusChipStyle("Scheduled", Info.copy(alpha = 0.14f), Info, Icons.Default.Schedule)
        else -> MkStatusChipStyle(
            normalized.replaceFirstChar { it.uppercase() }.ifBlank { "Unknown" },
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Default.HourglassTop
        )
    }
    val label = style.label
    val containerColor = style.containerColor
    val contentColor = style.contentColor
    val icon = style.icon

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CornerRadiusSmall),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(12.dp),
                tint = contentColor
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

// ============================================================
// FILTER / SELECTION CHIPS
// ============================================================

@Composable
fun MkFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = if (selected) {
        FilterChipDefaults.filterChipColors(
            containerColor = AccentColor,
            labelColor = BrandWhite
        )
    } else {
        FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        colors = colors,
        shape = RoundedCornerShape(CornerRadiusPill),
        border = BorderStroke(
            1.dp,
            if (selected) AccentColor else MaterialTheme.colorScheme.outline
        ),
        interactionSource = interactionSource
    )
}

// ============================================================
// SECTION HEADER
// ============================================================

@Composable
fun MkSectionHeader(
    title: String,
    action: @Composable () -> Unit = {},
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        action()
    }
}

// ============================================================
// SECTION DIVIDER
// ============================================================

@Composable
fun MkSectionDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.height(1.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

// ============================================================
// EMPTY STATE
// ============================================================

@Composable
fun MkEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.EditNote,
    title: String,
    description: String? = null,
    primaryAction: @Composable () -> Unit = {},
    secondaryAction: @Composable () -> Unit = {},
    modifier: Modifier = Modifier.fillMaxSize(),
    iconSize: Dp = 64.dp,
    iconColor: Color = AccentColor
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = AccentColorLight,
                modifier = Modifier.size(iconSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(iconSize * 0.75f)
                    )
                }
            }

            Spacer(Modifier.height(Spacing16))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            description?.let {
                Spacer(Modifier.height(Spacing8))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = Spacing32)
                )
            }

            Spacer(Modifier.height(Spacing20))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryAction()
                Spacer(Modifier.width(Spacing12))
                secondaryAction()
            }
        }
    }
}

// ============================================================
// PROFILE INFORMATION ROW
// ============================================================

@Composable
fun MkProfileRow(
    label: String,
    value: String?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    valueWeight: Float = 1f,
    labelWeight: Float = 0.8f
) {
    value?.takeIf(String::isNotBlank)?.let {
        Row(
            modifier = modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(labelWeight),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = it,
                modifier = Modifier.weight(valueWeight),
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ============================================================
// LOADING STATE
// ============================================================

@Composable
fun MkLoadingState(
    modifier: Modifier = Modifier.fillMaxSize(),
    message: String? = null
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = AccentColor,
                modifier = Modifier.size(32.dp)
            )
            message?.let {
                Spacer(Modifier.height(Spacing12))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

// ============================================================
// ERROR STATE
// ============================================================

@Composable
fun MkErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier.fillMaxSize(),
    retryLabel: String = "Try again"
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = ErrorLight,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(Spacing16))
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing32)
            )
            onRetry?.let {
                Spacer(Modifier.height(Spacing20))
                MkPrimaryButton(
                    onClick = it,
                    modifier = Modifier.width(200.dp)
                ) {
                    Text(text = retryLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// ICON BUTTON (compact action)
// ============================================================

@Composable
fun MkIconButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier.size(44.dp),
    contentDescription: String? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = backgroundColor,
            contentColor = tint
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

// ============================================================
// APP BAR BACK BUTTON
// ============================================================

@Composable
fun MkAppBarRow(
    onBack: () -> Unit,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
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
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
