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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.platemargin.R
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

private data class MatrixPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val outline: Color,
    val onSurface: Color,
)

private data class MatrixRenderConfig(
    val palette: MatrixPalette,
    val textMeasurer: TextMeasurer,
    val labelStyle: TextStyle,
)

private data class PlotGeometry(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cutX: Float,
    val cutY: Float,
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
    val palette = MatrixPalette(
        primary = MaterialTheme.colorScheme.primary,
        secondary = BrandTerracottaStroke,
        tertiary = MaterialTheme.colorScheme.tertiary,
        outline = MaterialTheme.colorScheme.outline,
        onSurface = MaterialTheme.colorScheme.onSurface,
    )
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
    val renderConfig = MatrixRenderConfig(palette, textMeasurer, labelStyle)
    val bubbles = remember(analysis, canvasSize) { computeBubbles(analysis, canvasSize) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        CanvasHeader(onSurface = palette.onSurface)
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
                            "Menu engineering scatter chart with ${analysis.summaries.size} dishes"
                    }
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(bubbles) {
                        detectTapGestures { tap ->
                            val hit = bubbles.minByOrNull { hypot(tap.x - it.center.x, tap.y - it.center.y) }
                            if (hit != null && hypot(tap.x - hit.center.x, tap.y - hit.center.y) <= hit.radius + 28f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDish(hit.summary.dish.id)
                            }
                        }
                    },
            ) {
                drawMatrixPlot(analysis, bubbles, selectedDishId, renderConfig)
            }
        }
    }
}

@Composable
private fun CanvasHeader(onSurface: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.matrix_chart_title),
            style = MaterialTheme.typography.titleSmall,
            color = onSurface,
        )
        Text(
            text = stringResource(R.string.matrix_tap_bubble),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun DrawScope.drawMatrixPlot(
    analysis: MenuMatrixAnalysis,
    bubbles: List<ScatterBubble>,
    selectedDishId: String?,
    config: MatrixRenderConfig,
) {
    val padding = 24f
    val plotLeft = padding
    val plotTop = padding
    val plotRight = size.width - padding
    val plotBottom = size.height - padding
    val plotWidth = max(1f, plotRight - plotLeft)
    val plotHeight = max(1f, plotBottom - plotTop)
    val (cutX, cutY) = computeCutoffCoordinates(analysis, plotLeft, plotTop, plotWidth, plotHeight)
    val geo = PlotGeometry(plotLeft, plotTop, plotRight, plotBottom, cutX, cutY)
    val palette = config.palette

    drawQuadrantZones(geo, palette)

    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    drawLine(palette.outline, Offset(cutX, plotTop), Offset(cutX, plotBottom), 2.5f, pathEffect = dash)
    drawLine(palette.outline, Offset(plotLeft, cutY), Offset(plotRight, cutY), 2.5f, pathEffect = dash)
    drawRect(
        color = palette.outline.copy(alpha = 0.4f),
        topLeft = Offset(plotLeft, plotTop),
        size = Size(plotWidth, plotHeight),
        style = Stroke(1.5f),
    )

    drawQuadrantHeaders(geo, palette.onSurface, config.textMeasurer, config.labelStyle)
    drawBubbles(bubbles, selectedDishId, palette)
}

private fun DrawScope.drawBubbles(
    bubbles: List<ScatterBubble>,
    selectedDishId: String?,
    palette: MatrixPalette,
) {
    for (bubble in bubbles) {
        val isSelected = bubble.summary.dish.id == selectedDishId
        val fillColor = quadrantColor(
            bubble.summary.quadrant,
            palette.primary,
            palette.secondary,
            palette.tertiary,
            palette.outline,
        )
        if (isSelected) {
            drawCircle(fillColor.copy(alpha = 0.25f), bubble.radius + 9f, bubble.center)
            drawCircle(palette.onSurface, bubble.radius + 3f, bubble.center, style = Stroke(3f))
        }
        drawCircle(fillColor.copy(alpha = if (isSelected) 0.96f else 0.80f), bubble.radius, bubble.center)
    }
}

private fun DrawScope.drawQuadrantZones(
    geo: PlotGeometry,
    palette: MatrixPalette,
) {
    drawRect(
        color = palette.primary.copy(alpha = 0.08f),
        topLeft = Offset(geo.cutX, geo.top),
        size = Size(max(0f, geo.right - geo.cutX), max(0f, geo.cutY - geo.top)),
    )
    drawRect(
        color = palette.tertiary.copy(alpha = 0.07f),
        topLeft = Offset(geo.left, geo.top),
        size = Size(max(0f, geo.cutX - geo.left), max(0f, geo.cutY - geo.top)),
    )
    drawRect(
        color = palette.secondary.copy(alpha = 0.08f),
        topLeft = Offset(geo.cutX, geo.cutY),
        size = Size(max(0f, geo.right - geo.cutX), max(0f, geo.bottom - geo.cutY)),
    )
    drawRect(
        color = palette.outline.copy(alpha = 0.06f),
        topLeft = Offset(geo.left, geo.cutY),
        size = Size(max(0f, geo.cutX - geo.left), max(0f, geo.bottom - geo.cutY)),
    )
}

private fun DrawScope.drawQuadrantHeaders(
    geo: PlotGeometry,
    onSurface: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val style = labelStyle.copy(color = onSurface.copy(alpha = 0.72f))
    val puzzlesLayout = textMeasurer.measure("PUZZLES", style)
    drawText(puzzlesLayout, topLeft = Offset(geo.left + 8f, geo.top + 6f))
    val starLayout = textMeasurer.measure("STARS", style)
    drawText(starLayout, topLeft = Offset(geo.right - starLayout.size.width - 8f, geo.top + 6f))
    val dogsLayout = textMeasurer.measure("DOGS", style)
    drawText(dogsLayout, topLeft = Offset(geo.left + 8f, geo.bottom - dogsLayout.size.height - 6f))
    val plowLayout = textMeasurer.measure("PLOWHORSES", style)
    drawText(
        plowLayout,
        topLeft = Offset(geo.right - plowLayout.size.width - 8f, geo.bottom - plowLayout.size.height - 6f),
    )
}

private fun computeCutoffCoordinates(
    analysis: MenuMatrixAnalysis,
    plotLeft: Float,
    plotTop: Float,
    plotWidth: Float,
    plotHeight: Float,
): Pair<Float, Float> {
    val summaries = analysis.summaries
    if (summaries.isEmpty()) return (plotLeft + plotWidth * 0.5f) to (plotTop + plotHeight * 0.5f)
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
    return (plotLeft + xRatio.coerceIn(0.15f, 0.85f) * plotWidth) to
        (plotTop + (1f - yRatio.coerceIn(0.15f, 0.85f)) * plotHeight)
}

private fun computeBubbles(
    analysis: MenuMatrixAnalysis,
    canvasSize: IntSize,
): List<ScatterBubble> {
    if (canvasSize.width <= 0 || canvasSize.height <= 0 || analysis.summaries.isEmpty()) {
        return emptyList()
    }
    val padding = 24f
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
        val sizeFactor = sqrt(max(0.05, summary.weeklyRevenueCents / maxRevenue)).toFloat()
        ScatterBubble(
            summary = summary,
            center = Offset(padding + xNorm * plotWidth, padding + (1f - yNorm) * plotHeight),
            radius = 14f + sizeFactor * 14f,
        )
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
