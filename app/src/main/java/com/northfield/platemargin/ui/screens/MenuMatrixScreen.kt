package com.northfield.platemargin.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.domain.codec.CsvAndReportCodec
import com.northfield.platemargin.domain.model.DishCostSummary
import com.northfield.platemargin.domain.model.QuadrantClass
import com.northfield.platemargin.ui.components.ExportHelper
import com.northfield.platemargin.ui.components.MenuQuadrantCanvas
import com.northfield.platemargin.ui.components.QuadrantBadge
import com.northfield.platemargin.ui.state.PlateMarginUiState
import com.northfield.platemargin.ui.state.PlateMarginViewModel
import com.northfield.platemargin.ui.theme.TabularCostStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuMatrixScreen(
    state: PlateMarginUiState,
    viewModel: PlateMarginViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val analysis = state.matrixAnalysis
    val selected = state.selectedMatrixSummary
    val symbol = state.preferences.currencySymbol

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Menu Quadrant Matrix",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                OutlinedButton(
                    onClick = {
                        val csv = CsvAndReportCodec.exportMatrixCsv(analysis, symbol)
                        ExportHelper.shareTextFile(
                            context = context,
                            fileName = "platemargin-matrix.csv",
                            mimeType = "text/csv",
                            content = csv,
                            chooserTitle = "Export Menu Matrix CSV",
                        ).onFailure { viewModel.postMessage("Export failed.") }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Export CSV")
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuadrantClass.entries.forEach { q ->
                    val count = state.quadrantCounts[q] ?: 0
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(10.dp),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(q.displayName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        item {
            MenuQuadrantCanvas(
                analysis = analysis,
                selectedDishId = selected?.dish?.id,
                onSelectDish = { viewModel.selectMatrixDish(it) },
            )
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                analysis.summaries.forEach { summary ->
                    FilterChip(
                        selected = summary.dish.id == selected?.dish?.id,
                        onClick = { viewModel.selectMatrixDish(summary.dish.id) },
                        label = { Text(summary.dish.name) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_matrix_${summary.dish.id}"),
                    )
                }
            }
        }

        if (selected != null) {
            item {
                MatrixRecommendationCard(
                    summary = selected,
                    currencySymbol = symbol,
                    onDrillIntoCostTree = { viewModel.openDishTree(selected.dish.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatrixRecommendationCard(
    summary: DishCostSummary,
    currencySymbol: String,
    onDrillIntoCostTree: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onDrillIntoCostTree),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = summary.dish.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                QuadrantBadge(quadrant = summary.quadrant)
            }

            Text(
                text = summary.quadrant.chefAdvice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column {
                    Text("Popularity Share", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = String.format(Locale.US, "%.1f%%", summary.popularitySharePercent),
                        style = TabularCostStyle,
                    )
                }
                Column {
                    Text("Contribution Margin", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.contributionMarginCents)}",
                        style = TabularCostStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column {
                    Text("Suggested Price", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "$currencySymbol${CsvAndReportCodec.formatMoneyValue(summary.suggestedMenuPriceCents)}",
                        style = TabularCostStyle,
                    )
                }
            }

            Button(
                onClick = onDrillIntoCostTree,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_drill_into_tree"),
            ) {
                Text("Drill into Cost Tree")
            }
        }
    }
}
