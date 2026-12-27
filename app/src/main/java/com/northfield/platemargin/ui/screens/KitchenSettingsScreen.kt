package com.northfield.platemargin.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.platemargin.BuildConfig
import com.northfield.platemargin.R
import com.northfield.platemargin.ui.state.KitchenAction
import com.northfield.platemargin.ui.state.PlateMarginUiState

@Composable
fun KitchenSettingsScreen(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("list_studio_settings"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.title_studio_settings),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        item {
            ProMembershipCard(
                state = state,
                onOpenPaywall = { onAction(KitchenAction.ShowPaywall(true)) },
                onToggleProPreview = { onAction(KitchenAction.SetProPreview(it)) },
                onRestorePurchases = { onAction(KitchenAction.RestorePurchases) },
            )
        }
        item {
            CloudSyncCard(
                state = state,
                onSignIn = { if (activity != null) onAction(KitchenAction.SignInGoogle(activity)) },
                onSignOut = { onAction(KitchenAction.SignOut) },
                onSyncNow = { onAction(KitchenAction.SyncNow) },
            )
        }
        item {
            KitchenDefaultsCard(state = state, onAction = onAction)
        }
        item {
            DataAndLegalCard(
                onResetSample = { onAction(KitchenAction.ResetSampleCatalog) },
                onOpenPrivacy = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL)))
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KitchenDefaultsCard(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
) {
    var kitchenNameInput by remember(state.preferences.kitchenName) {
        mutableStateOf(state.preferences.kitchenName)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_defaults_theme), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = kitchenNameInput,
                onValueChange = { kitchenNameInput = it },
                label = { Text(stringResource(R.string.field_kitchen_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onAction(KitchenAction.SetKitchenName(kitchenNameInput))
                    onAction(KitchenAction.PostMessage("Saved kitchen name."))
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_save_kitchen_name))
            }
            Text(stringResource(R.string.label_currency_symbol), style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("$", "£", "€", "¥").forEach { sym ->
                    FilterChip(
                        selected = state.preferences.currencySymbol == sym,
                        onClick = { onAction(KitchenAction.SetCurrencySymbol(sym)) },
                        label = { Text(sym) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_dynamic_color_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.settings_dynamic_color_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.preferences.useDynamicColor,
                    onCheckedChange = { onAction(KitchenAction.SetDynamicColor(it)) },
                )
            }
        }
    }
}

@Composable
private fun DataAndLegalCard(
    onResetSample: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_data_legal), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = onResetSample, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_reset_sample_catalog))
            }
            OutlinedButton(onClick = onOpenPrivacy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.privacy_policy_label))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProMembershipCard(
    state: PlateMarginUiState,
    onOpenPaywall: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val ent = state.entitlement
    val statusText = when {
        ent.hasPlayPro -> "Unlocked via Google Play (${ent.activeProductId ?: "Pro"})."
        ent.isProPreviewEnabled -> stringResource(R.string.settings_pro_unlocked_preview)
        else -> stringResource(R.string.settings_free_tier_summary)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(if (ent.isPro) R.string.settings_pro_active else R.string.settings_free_tier),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_open_paywall"),
                ) {
                    Text(
                        stringResource(
                            if (ent.isPro) R.string.action_manage_pro_plans else R.string.action_upgrade_pro,
                        ),
                    )
                }
                OutlinedButton(onClick = onRestorePurchases, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_restore_purchases))
                }
            }
            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_debug_preview_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.settings_debug_preview_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = ent.isProPreviewEnabled,
                        onCheckedChange = onToggleProPreview,
                        modifier = Modifier.testTag("switch_pro_preview"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudSyncCard(
    state: PlateMarginUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val sync = state.cloudSync
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_cloud_sync_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = sync.statusMessage ?: if (sync.isSignedIn) {
                    "Signed in as ${sync.userEmail ?: sync.userDisplayName ?: "Chef"}"
                } else {
                    stringResource(R.string.settings_cloud_sync_offline_summary)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!sync.isSignedIn) {
                    OutlinedButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_sign_in_google))
                    }
                } else {
                    Button(
                        onClick = onSyncNow,
                        enabled = !sync.isSyncing,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_sync_now))
                    }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
        }
    }
}
