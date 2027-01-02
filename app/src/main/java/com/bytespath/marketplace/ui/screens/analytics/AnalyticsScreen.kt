
package com.bytespath.marketplace.ui.screens.analytics

import android.annotation.SuppressLint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bytespath.marketplace.MarketplaceApplication
import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.models.PostResponse
import com.bytespath.marketplace.data.repository.BusinessRepository
import com.bytespath.marketplace.ui.theme.BrandOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val GeneratedColor = Color(0xFF4285F4)
private val ApprovedColor = Color(0xFF22C55E)
private val RejectedColor = Color(0xFFEF4444)
private val PendingColor = Color(0xFFF59E0B)

private data class PostAnalytics(
    val date: LocalDate,
    val generated: Int,
    val approved: Int,
    val rejected: Int,
    val pending: Int
)

private fun parsePostDate(value: String): LocalDate? {
    return try {
        Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate()
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(value).toLocalDate()
        } catch (_: Exception) {
            try {
                LocalDate.parse(value.take(10))
            } catch (_: Exception) {
                null
            }
        }
    }
}

private fun buildAnalytics(
    posts: List<PostResponse>,
    days: Int
): List<PostAnalytics> {
    val today = LocalDate.now()
    val startDate = today.minusDays((days - 1).toLong())

    val grouped = posts.mapNotNull { post ->
        parsePostDate(post.createdAt)?.let { it to post }
    }.filter { (date, _) ->
        !date.isBefore(startDate) && !date.isAfter(today)
    }.groupBy { it.first }

    return (0 until days).map { offset ->
        val date = startDate.plusDays(offset.toLong())
        val dayPosts = grouped[date].orEmpty().map { it.second }

        PostAnalytics(
            date = date,
            generated = dayPosts.size,
            approved = dayPosts.count {
                it.status.trim().equals("approved", true) ||
                        it.status.trim().equals("scheduled", true)
            },
            rejected = dayPosts.count {
                it.status.trim().equals("rejected", true)
            },
            pending = dayPosts.count {
                it.status.trim().equals("pending", true)
            }
        )
    }
}

@Composable
fun AnalyticsScreen(
    businessRepository: BusinessRepository,
    onAddBusinessData: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as MarketplaceApplication

    val businessResult by produceState<Result<BusinessResponse?>?>(
        initialValue = null,
        key1 = businessRepository
    ) {
        value = businessRepository.getMyBusiness()
    }

    val postsResult by produceState<Result<List<PostResponse>>?>(
        initialValue = null,
        key1 = app.postRepository
    ) {
        value = withContext(Dispatchers.IO) {
            app.postRepository.listPosts()
        }
    }

    val business = businessResult?.getOrNull()
    val posts = postsResult?.getOrNull()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        when {
            businessResult == null || postsResult == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandOrange)
                }
            }

            businessResult?.isFailure == true -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        businessResult?.exceptionOrNull()?.message
                            ?: "Business details are unavailable",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            postsResult?.isFailure == true -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        postsResult?.exceptionOrNull()?.message
                            ?: "Could not load saved posts",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                AnalyticsContent(
                    business = business,
                    posts = posts.orEmpty(),
                    padding = padding,
                    onAddBusinessData = onAddBusinessData
                )
            }
        }
    }
}

@Composable
private fun AnalyticsContent(
    business: BusinessResponse?,
    posts: List<PostResponse>,
    padding: PaddingValues,
    onAddBusinessData: () -> Unit
) {
    var selectedRange by remember { mutableIntStateOf(7) }

    val analytics = remember(posts, selectedRange) {
        buildAnalytics(posts, selectedRange)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "Analytics",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                business?.businessName ?: "Your post performance",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BrandOrange.copy(alpha = 0.12f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.padding(11.dp)
                        )
                    }

                    Column {
                        Text(
                            "Post Engine Performance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your generated post activity",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7, 30, 90).forEach { days ->
                        FilterChip(
                            selected = selectedRange == days,
                            onClick = { selectedRange = days },
                            label = { Text("${days}D") }
                        )
                    }
                }

                if (posts.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Your generated posts will appear here.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    PostLineChart(
                        data = analytics,
                        modifier = Modifier.fillMaxWidth().height(220.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendItem("Generated", GeneratedColor)
                        LegendItem("Approved", ApprovedColor)
                        LegendItem("Rejected", RejectedColor)
                        LegendItem("Pending", PendingColor)
                    }
                }

                Text(
                    "Date",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Post Summary",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                SummaryRow("Total generated", posts.size, GeneratedColor)
                SummaryRow(
                    "Approved",
                    posts.count {
                        it.status.equals("approved", true) ||
                                it.status.equals("scheduled", true)
                    },
                    ApprovedColor
                )
                SummaryRow(
                    "Rejected",
                    posts.count { it.status.equals("rejected", true) },
                    RejectedColor
                )
                SummaryRow(
                    "Pending",
                    posts.count { it.status.equals("pending", true) },
                    PendingColor
                )
            }
        }

        if (business == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Add your business",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Add your business profile to complete your workspace.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onAddBusinessData,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandOrange
                        )
                    ) {
                        Text("Add your business data", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun PostLineChart(
    data: List<PostAnalytics>,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(data) {
        mutableIntStateOf(data.lastIndex.coerceAtLeast(0))
    }
    var showTooltip by remember(data) {
        mutableStateOf(false)
    }

    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val chartHeight = 190.dp
    val selected = data.getOrNull(selectedIndex)

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("dd MMM")
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.height(chartHeight),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                (5 downTo 1).forEach { value ->
                    Text(
                        value.toString(),
                        color = labelColor,
                        fontSize = 10.sp
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier.weight(1f).height(chartHeight)
            ) {
                val plotWidth = maxWidth
                val selectedX = if (data.size <= 1) {
                    plotWidth / 2
                } else {
                    plotWidth * selectedIndex / (data.size - 1).toFloat()
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(data) {
                            detectTapGestures(
                                onPress = { offset ->
                                    if (data.isNotEmpty()) {
                                        val ratio = (offset.x / size.width)
                                            .coerceIn(0f, 1f)
                                        selectedIndex = (
                                                ratio * (data.size - 1)
                                                ).roundToInt().coerceIn(0, data.lastIndex)

                                        showTooltip = true
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            showTooltip = false
                                        }
                                    }
                                }
                            )
                        }
                        .pointerInput(data) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (data.isNotEmpty()) {
                                        val ratio = (offset.x / size.width)
                                            .coerceIn(0f, 1f)
                                        selectedIndex = (
                                                ratio * (data.size - 1)
                                                ).roundToInt().coerceIn(0, data.lastIndex)
                                        showTooltip = true
                                    }
                                },
                                onDrag = { change, _ ->
                                    if (data.isNotEmpty()) {
                                        val ratio = (
                                                change.position.x / size.width
                                                ).coerceIn(0f, 1f)

                                        selectedIndex = (
                                                ratio * (data.size - 1)
                                                ).roundToInt().coerceIn(0, data.lastIndex)

                                        showTooltip = true
                                        change.consume()
                                    }
                                },
                                onDragEnd = { showTooltip = false },
                                onDragCancel = { showTooltip = false }
                            )
                        }
                ) {
                    val left = 2.dp.toPx()
                    val right = size.width - 2.dp.toPx()
                    val top = 2.dp.toPx()
                    val bottom = size.height - 2.dp.toPx()
                    val chartWidth = right - left
                    val chartHeightPx = bottom - top

                    fun getPoint(index: Int, value: Int): Offset {
                        val x = if (data.size <= 1) {
                            left + chartWidth / 2f
                        } else {
                            left + chartWidth * index / (data.size - 1).toFloat()
                        }
                        val y = bottom - (value.coerceIn(0, 5) / 5f) * chartHeightPx
                        return Offset(x, y)
                    }

                    for (value in 1..5) {
                        val y = bottom - (value / 5f) * chartHeightPx
                        drawLine(
                            color = Color.White.copy(alpha = 0.28f),
                            start = Offset(left, y),
                            end = Offset(right, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(left, bottom),
                        end = Offset(right, bottom),
                        strokeWidth = 1.3.dp.toPx()
                    )

                    fun drawSeries(values: List<Int>, color: Color) {
                        if (values.size < 2) return

                        val points = values.mapIndexed { index, value ->
                            getPoint(index, value)
                        }

                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach {
                                lineTo(it.x, it.y)
                            }
                        }

                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = 1.7.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )

                        if (showTooltip) {
                            points.getOrNull(selectedIndex)?.let { point ->
                                drawCircle(
                                    color = color,
                                    radius = 4.dp.toPx(),
                                    center = point
                                )
                                drawCircle(
                                    color = surfaceColor,
                                    radius = 1.5.dp.toPx(),
                                    center = point
                                )
                            }
                        }
                    }

                    drawSeries(data.map { it.generated }, GeneratedColor)
                    drawSeries(data.map { it.approved }, ApprovedColor)
                    drawSeries(data.map { it.rejected }, RejectedColor)
                    drawSeries(data.map { it.pending }, PendingColor)

                    if (showTooltip && data.isNotEmpty()) {
                        val x = getPoint(selectedIndex, 0).x
                        drawLine(
                            color = Color.White.copy(alpha = 0.9f),
                            start = Offset(x, top),
                            end = Offset(x, bottom),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                if (showTooltip && selected != null) {
                    val tooltipWidth = 154.dp
                    val maxTooltipX = (plotWidth - tooltipWidth).coerceAtLeast(0.dp)
                    val tooltipX = (selectedX - tooltipWidth / 2)
                        .coerceIn(0.dp, maxTooltipX)

                    Surface(
                        modifier = Modifier.offset {
                            IntOffset(
                                x = tooltipX.roundToPx(),
                                y = 5.dp.roundToPx()
                            )
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = Color.White,
                        shadowElevation = 3.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = 7.dp,
                                vertical = 5.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                selected.date.format(
                                    DateTimeFormatter.ofPattern("dd MMM yyyy")
                                ),
                                color = Color(0xFF202124),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TooltipValue("Generated", selected.generated, GeneratedColor)
                                TooltipValue("Approved", selected.approved, ApprovedColor)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TooltipValue("Rejected", selected.rejected, RejectedColor)
                                TooltipValue("Pending", selected.pending, PendingColor)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 31.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (data.isNotEmpty()) {
                val indexes = if (data.size <= 5) {
                    data.indices.toList()
                } else {
                    listOf(
                        0,
                        data.size / 4,
                        data.size / 2,
                        data.size * 3 / 4,
                        data.lastIndex
                    ).distinct()
                }

                indexes.forEach { index ->
                    Text(
                        data[index].date.format(dateFormatter),
                        color = labelColor,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TooltipValue(
    label: String,
    value: Int,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.size(5.dp).background(color, CircleShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text(
                label,
                color = Color(0xFF666666),
                fontSize = 7.sp
            )
            Text(
                value.toString(),
                color = Color(0xFF202124),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(8.dp).background(color, CircleShape)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SummaryRow(
    label: String,
    count: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(9.dp).background(color, CircleShape)
            )
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Text(
            count.toString(),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}
