package com.northfield.platemargin.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.R
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.engine.CostingEngine
import com.northfield.platemargin.domain.model.CostTreeNode
import com.northfield.platemargin.domain.model.CostTreeNodeType
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.ui.theme.TabularCostStyle
import com.northfield.platemargin.ui.theme.TabularHeroStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QuadrantBadge(
    quadrant: QuadrantClass,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (quadrant) {
        QuadrantClass.STAR ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        QuadrantClass.PLOWHORSE ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        QuadrantClass.PUZZLE ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        QuadrantClass.DOG ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = quadrant.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DishCostTreeDetailCard(
    summary: DishCostSummary,
    currencySymbol: String,
    onUpdateTargetFoodCost: (Double) -> Unit,
    onApplySuggestedPrice: (Long) -> Unit,
    onShareTicket: () -> Unit,
    onDeleteDish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DishSummarySliderCard(
            summary = summary,
            currencySymbol = currencySymbol,
            onUpdateTargetFoodCost = onUpdateTargetFoodCost,
            onApplySuggestedPrice = onApplySuggestedPrice,
        )
        RecursiveCostTreeCard(summary = summary, currencySymbol = currencySymbol)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onShareTicket,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_share_prep_ticket"),
            ) {
                Text(stringResource(R.string.action_share_prep_ticket))
            }
            OutlinedButton(
                onClick = onDeleteDish,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_delete_dish"),
            ) {
                Text(stringResource(R.string.action_delete_dish))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishSummarySliderCard(
    summary: DishCostSummary,
    currencySymbol: String,
    onUpdateTargetFoodCost: (Double) -> Unit,
    onApplySuggestedPrice: (Long) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var sliderTarget by remember(summary.dish.id, summary.dish.targetFoodCostPercent) {
        mutableFloatStateOf(summary.dish.targetFoodCostPercent.toFloat())
    }
    val previewSuggestedCents = CostingEngine.computeSuggestedPriceCents(
        totalPlateCostCents = summary.totalPlateCostCents,
        targetFoodCostPercent = sliderTarget.toDouble(),
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DishTitleRow(summary = summary)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricBlock(
                    stringResource(R.string.label_plate_cost),
                    "$currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.totalPlateCostCents)}",
                )
                MetricBlock(
                    stringResource(R.string.label_menu_price),
                    "$currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.dish.menuPriceCents)}",
                )
                MetricBlock(
                    stringResource(R.string.label_food_cost_pct),
                    String.format(Locale.US, "%.1f%%", summary.actualFoodCostPercent),
                )
                MetricBlock(
                    stringResource(R.string.label_margin_per_plate),
                    "$currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.contributionMarginCents)}",
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Target Food Cost % Slider (${sliderTarget.roundToInt()}%)",
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = sliderTarget,
                onValueChange = { next ->
                    if (next.roundToInt() != sliderTarget.roundToInt()) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    sliderTarget = next
                },
                onValueChangeFinished = { onUpdateTargetFoodCost(sliderTarget.toDouble()) },
                valueRange = 15f..45f,
                modifier = Modifier.testTag("slider_target_food_cost"),
            )
            SuggestedPriceRow(
                targetPct = sliderTarget.roundToInt(),
                suggestedText = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(previewSuggestedCents)}",
                onApply = { onApplySuggestedPrice(previewSuggestedCents) },
            )
        }
    }
}

@Composable
private fun DishTitleRow(summary: DishCostSummary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = summary.dish.menuCategory.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = summary.dish.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
        }
        QuadrantBadge(quadrant = summary.quadrant)
    }
}

@Composable
private fun SuggestedPriceRow(
    targetPct: Int,
    suggestedText: String,
    onApply: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Suggested Price @ $targetPct%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = suggestedText,
                style = TabularHeroStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("text_suggested_price"),
            )
        }
        Button(
            onClick = onApply,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_apply_suggested_price"),
        ) {
            Text(stringResource(R.string.action_apply_price))
        }
    }
}

@Composable
private fun RecursiveCostTreeCard(
    summary: DishCostSummary,
    currencySymbol: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.title_recursive_cost_tree), style = MaterialTheme.typography.titleMedium)
            summary.rootTree.children.forEach { child ->
                CostTreeBranchRow(node = child, currencySymbol = currencySymbol, depth = 0)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            OverheadSummaryRow(
                label = "Q-Factor (${String.format(Locale.US, "%.1f", summary.dish.qFactorPercent)}%)",
                costCents = summary.qFactorCostCents,
                currencySymbol = currencySymbol,
            )
            OverheadSummaryRow(
                label = "Labor (${summary.dish.laborMinutes}m) & Overhead",
                costCents = summary.laborCostCents + summary.overheadCostCents,
                currencySymbol = currencySymbol,
            )
        }
    }
}

@Composable
private fun MetricBlock(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = TabularCostStyle, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun OverheadSummaryRow(
    label: String,
    costCents: Long,
    currencySymbol: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(costCents)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun CostTreeBranchRow(
    node: CostTreeNode,
    currencySymbol: String,
    depth: Int,
) {
    var expanded by remember(node.id) { mutableStateOf(true) }
    val hasChildren = node.children.isNotEmpty()

    Column(modifier = Modifier.fillMaxWidth().padding(start = (depth * 14).dp)) {
        BranchHeaderRow(
            node = node,
            currencySymbol = currencySymbol,
            hasChildren = hasChildren,
            expanded = expanded,
            onToggle = { expanded = !expanded },
        )
        if (hasChildren) {
            AnimatedVisibility(visible = expanded) {
                Column {
                    node.children.forEach { child ->
                        CostTreeBranchRow(node = child, currencySymbol = currencySymbol, depth = depth + 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchHeaderRow(
    node: CostTreeNode,
    currencySymbol: String,
    hasChildren: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = hasChildren, onClick = onToggle)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasChildren) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.cd_collapse_subrecipe else R.string.cd_expand_subrecipe,
                ),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            val dotColor = if (node.nodeType == CostTreeNodeType.SUB_RECIPE) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .width(6.dp)
                    .height(6.dp)
                    .background(dotColor, RoundedCornerShape(3.dp)),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = if (node.nodeType == CostTreeNodeType.INGREDIENT) {
                "EP ${String.format(Locale.US, "%.1f", node.epQuantity)} ${node.unitLabel} " +
                    "(AP ${String.format(Locale.US, "%.1f", node.apQuantity)} · " +
                    "${String.format(Locale.US, "%.0f", node.yieldPercent)}% yield)"
            } else {
                "Sub-recipe batch portion: ${String.format(Locale.US, "%.1f", node.epQuantity)} ${node.unitLabel}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(node.yieldAdjustedCostCents)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (node.shareOfPlatePercent > 0.0) {
                Text(
                    text = String.format(Locale.US, "%.0f%% plate", node.shareOfPlatePercent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
