package com.northfield.platemargin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.BuildConfig
import com.northfield.platemargin.R
import com.northfield.platemargin.data.billing.BillingPlanOption
import com.northfield.platemargin.data.billing.EntitlementState
import com.northfield.platemargin.ui.theme.TabularCostStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ProPaywallSheet(
    entitlement: EntitlementState,
    onDismiss: () -> Unit,
    onSelectPlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PaywallHeroHeader(entitlement = entitlement)
            entitlement.plans.forEach { plan ->
                PlanOptionCard(
                    plan = plan,
                    isActive = entitlement.activeProductId == plan.productId,
                    onClick = { onSelectPlan(plan.productId) },
                )
            }
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_restore_purchases"),
            ) {
                Text(stringResource(R.string.action_restore_purchases))
            }
            if (BuildConfig.DEBUG) {
                PaywallPreviewToggleRow(
                    enabled = entitlement.isProPreviewEnabled,
                    onToggle = onToggleProPreview,
                )
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_continue_free))
            }
        }
    }
}

@Composable
private fun PaywallHeroHeader(entitlement: EntitlementState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.paywall_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.paywall_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (entitlement.isPendingPurchase) {
            Text(
                text = stringResource(R.string.paywall_pending_purchase),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(10.dp))
                    .padding(10.dp),
            )
        }
        Text(
            text = stringResource(R.string.paywall_feature_ocr),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(stringResource(R.string.paywall_feature_pdf), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.paywall_feature_sync),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PaywallPreviewToggleRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.paywall_qa_preview_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.paywall_qa_preview_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag("switch_paywall_pro_preview"),
        )
    }
}

@Composable
private fun PlanOptionCard(
    plan: BillingPlanOption,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (plan.isBestValue || isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (plan.isBestValue) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(14.dp),
            )
            .border(if (plan.isBestValue) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("plan_${plan.productId}"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (plan.isBestValue) "${plan.title} · Best Value" else plan.title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = plan.billingPeriodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = plan.displayPrice,
                style = TabularCostStyle,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 48.dp),
        ) {
            Text(
                if (isActive) {
                    stringResource(R.string.paywall_active_plan)
                } else {
                    stringResource(R.string.paywall_select_plan_fmt, plan.title)
                },
            )
        }
    }
}
