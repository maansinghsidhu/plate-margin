package com.northfield.platemargin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.MenuMatrixAnalysis
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.ui.theme.BrandTerracottaStroke
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

private data class ScatterBubble(
    val summary: DishCostSummary,
    val center: Offset,
    val radius: Float,
)

@Composable
fun MenuQuadrantCanvas(
    analysis: MenuMatrixAnalysis,
    selectedDishId: String?,
    onSelectDish: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = BrandTerracottaStroke
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurface = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)

    val bubbles = remember(analysis, canvasSize) {
        computeBubbles(analysis, canvasSize)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceLow, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Popularity vs Contribution Margin",
                style = MaterialTheme.typography.titleSmall,
                color = onSurface,
            )
            Text(
                text = "Tap bubble",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(256.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .testTag("canvas_menu_matrix")
                    .semantics {
                        contentDescription =
                            "Menu engineering four quadrant scatter chart with ${analysis.summaries.size} dishes"
                    }
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(bubbles) {
                        detectTapGestures { tapOffset ->
                            val hit = bubbles.minByOrNull { bubble ->
                                hypot(tapOffset.x - bubble.center.x, tapOffset.y - bubble.center.y)
                            }
                            if (hit != null &&
                                hypot(tapOffset.x - hit.center.x, tapOffset.y - hit.center.y) <= hit.radius + 28f
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDish(hit.summary.dish.id)
                            }
                        }
                    },
            ) {
                drawMatrixPlot(
                    analysis = analysis,
                    bubbles = bubbles,
                    selectedDishId = selectedDishId,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    tertiaryColor = tertiaryColor,
                    outlineColor = outlineColor,
                    onSurface = onSurface,
                    textMeasurer = textMeasurer,
                    labelStyle = labelStyle,
                )
            }
        }
    }
}

private fun DrawScope.drawMatrixPlot(
    analysis: MenuMatrixAnalysis,
    bubbles: List<ScatterBubble>,
    selectedDishId: String?,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    outlineColor: Color,
    onSurface: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val padding = 24f
    val plotLeft = padding
    val plotTop = padding
    val plotRight = size.width - padding
    val plotBottom = size.height - padding
    val plotWidth = max(1f, plotRight - plotLeft)
    val plotHeight = max(1f, plotBottom - plotTop)

    val (cutX, cutY) = computeCutoffCoordinates(
        analysis = analysis,
        plotLeft = plotLeft,
        plotTop = plotTop,
        plotWidth = plotWidth,
        plotHeight = plotHeight,
    )

    drawQuadrantZones(
        plotLeft = plotLeft,
        plotTop = plotTop,
        plotRight = plotRight,
        plotBottom = plotBottom,
        cutX = cutX,
        cutY = cutY,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        tertiaryColor = tertiaryColor,
        outlineColor = outlineColor,
    )

    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    drawLine(outlineColor, Offset(cutX, plotTop), Offset(cutX, plotBottom), 2.5f, pathEffect = dashEffect)
    drawLine(outlineColor, Offset(plotLeft, cutY), Offset(plotRight, cutY), 2.5f, pathEffect = dashEffect)
    drawRect(outlineColor.copy(alpha = 0.4f), Offset(plotLeft, plotTop), Size(plotWidth, plotHeight), style = Stroke(1.5f))

    drawQuadrantHeaders(plotLeft, plotTop, plotRight, plotBottom, onSurface, textMeasurer, labelStyle)

    for (bubble in bubbles) {
        val isSelected = bubble.summary.dish.id == selectedDishId
        val fillColor = quadrantColor(bubble.summary.quadrant, primaryColor, secondaryColor, tertiaryColor, outlineColor)
        if (isSelected) {
            drawCircle(
                color = fillColor.copy(alpha = 0.25f),
                radius = bubble.radius + 9f,
                center = bubble.center,
            )
            drawCircle(
                color = onSurface,
                radius = bubble.radius + 3f,
                center = bubble.center,
                style = Stroke(width = 3f),
            )
        }
        drawCircle(
            color = fillColor.copy(alpha = if (isSelected) 0.96f else 0.80f),
            radius = bubble.radius,
            center = bubble.center,
        )
    }
}

private fun DrawScope.drawQuadrantZones(
    plotLeft: Float,
    plotTop: Float,
    plotRight: Float,
    plotBottom: Float,
    cutX: Float,
    cutY: Float,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    outlineColor: Color,
) {
    drawRect(
        color = primaryColor.copy(alpha = 0.08f),
        topLeft = Offset(cutX, plotTop),
        size = Size(max(0f, plotRight - cutX), max(0f, cutY - plotTop)),
    )
    drawRect(
        color = tertiaryColor.copy(alpha = 0.07f),
        topLeft = Offset(plotLeft, plotTop),
        size = Size(max(0f, cutX - plotLeft), max(0f, cutY - plotTop)),
    )
    drawRect(
        color = secondaryColor.copy(alpha = 0.08f),
        topLeft = Offset(cutX, cutY),
        size = Size(max(0f, plotRight - cutX), max(0f, plotBottom - cutY)),
    )
    drawRect(
        color = outlineColor.copy(alpha = 0.06f),
        topLeft = Offset(plotLeft, cutY),
        size = Size(max(0f, cutX - plotLeft), max(0f, plotBottom - cutY)),
    )
}

private fun DrawScope.drawQuadrantHeaders(
    plotLeft: Float,
    plotTop: Float,
    plotRight: Float,
    plotBottom: Float,
    onSurface: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val labelColor = onSurface.copy(alpha = 0.72f)
    val style = labelStyle.copy(color = labelColor)
    drawText(textMeasurer, "PUZZLES", Offset(plotLeft + 8f, plotTop + 6f), style)
    val starLayout = textMeasurer.measure("STARS", style)
    drawText(starLayout, Offset(plotRight - starLayout.size.width - 8f, plotTop + 6f))
    drawText(textMeasurer, "DOGS", Offset(plotLeft + 8f, plotBottom - 22f), style)
    val plowLayout = textMeasurer.measure("PLOWHORSES", style)
    drawText(plowLayout, Offset(plotRight - plowLayout.size.width - 8f, plotBottom - 22f))
}

private fun computeCutoffCoordinates(
    analysis: MenuMatrixAnalysis,
    plotLeft: Float,
    plotTop: Float,
    plotWidth: Float,
    plotHeight: Float,
): Pair<Float, Float> {
    val summaries = analysis.summaries
    if (summaries.isEmpty()) {
        return (plotLeft + plotWidth * 0.5f) to (plotTop + plotHeight * 0.5f)
    }
    val minPop = minOf(summaries.minOf { it.popularitySharePercent }, analysis.popularityThresholdPercent) * 0.75
    val maxPop = maxOf(summaries.maxOf { it.popularitySharePercent }, analysis.popularityThresholdPercent) * 1.15
    val minMargin = minOf(
        summaries.minOf { it.contributionMarginCents.toDouble() },
        analysis.contributionThresholdCents.toDouble(),
    ) * 0.85
    val maxMargin = maxOf(
        summaries.maxOf { it.contributionMarginCents.toDouble() },
        analysis.contributionThresholdCents.toDouble(),
    ) * 1.12

    val xRatio = ((analysis.popularityThresholdPercent - minPop) / max(1.0, maxPop - minPop)).toFloat()
    val yRatio = ((analysis.contributionThresholdCents - minMargin) / max(1.0, maxMargin - minMargin)).toFloat()

    val cutX = plotLeft + xRatio.coerceIn(0.15f, 0.85f) * plotWidth
    val cutY = plotTop + (1f - yRatio.coerceIn(0.15f, 0.85f)) * plotHeight
    return cutX to cutY
}

private fun computeBubbles(
    analysis: MenuMatrixAnalysis,
    canvasSize: IntSize,
): List<ScatterBubble> {
    if (canvasSize.width <= 0 || canvasSize.height <= 0 || analysis.summaries.isEmpty()) {
        return emptyList()
    }
    val padding = 24f
    val plotLeft = padding
    val plotTop = padding
    val plotWidth = max(1f, canvasSize.width.toFloat() - padding * 2f)
    val plotHeight = max(1f, canvasSize.height.toFloat() - padding * 2f)

    val summaries = analysis.summaries
    val minPop = minOf(summaries.minOf { it.popularitySharePercent }, analysis.popularityThresholdPercent) * 0.75
    val maxPop = maxOf(summaries.maxOf { it.popularitySharePercent }, analysis.popularityThresholdPercent) * 1.15
    val minMargin = minOf(
        summaries.minOf { it.contributionMarginCents.toDouble() },
        analysis.contributionThresholdCents.toDouble(),
    ) * 0.85
    val maxMargin = maxOf(
        summaries.maxOf { it.contributionMarginCents.toDouble() },
        analysis.contributionThresholdCents.toDouble(),
    ) * 1.12
    val maxRevenue = max(1L, summaries.maxOf { it.weeklyRevenueCents }).toDouble()

    return summaries.map { summary ->
        val xNorm = ((summary.popularitySharePercent - minPop) / max(1.0, maxPop - minPop))
            .toFloat().coerceIn(0.06f, 0.94f)
        val yNorm = ((summary.contributionMarginCents - minMargin) / max(1.0, maxMargin - minMargin))
            .toFloat().coerceIn(0.06f, 0.94f)
        val cx = plotLeft + xNorm * plotWidth
        val cy = plotTop + (1f - yNorm) * plotHeight
        val sizeFactor = sqrt(max(0.05, summary.weeklyRevenueCents / maxRevenue)).toFloat()
        val radius = 14f + sizeFactor * 14f
        ScatterBubble(summary = summary, center = Offset(cx, cy), radius = radius)
    }
}

fun quadrantColor(
    quadrant: QuadrantClass,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    outlineColor: Color,
): Color = when (quadrant) {
    QuadrantClass.STAR -> primaryColor
    QuadrantClass.PLOWHORSE -> secondaryColor
    QuadrantClass.PUZZLE -> tertiaryColor
    QuadrantClass.DOG -> outlineColor
}
