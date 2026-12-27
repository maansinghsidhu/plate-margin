package com.northfield.platemargin.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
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
import com.northfield.platemargin.ui.state.PlateMarginUiState
import com.northfield.platemargin.ui.state.PlateMarginViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KitchenSettingsScreen(
    state: PlateMarginUiState,
    viewModel: PlateMarginViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var kitchenNameInput by remember(state.preferences.kitchenName) {
        mutableStateOf(state.preferences.kitchenName)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Kitchen Studio & Sync",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }

        item {
            ProMembershipCard(
                state = state,
                onOpenPaywall = { viewModel.setShowPaywall(true) },
                onToggleProPreview = { viewModel.setProPreviewEnabled(it) },
                onRestorePurchases = { viewModel.restorePurchases() },
            )
        }

        item {
            CloudSyncCard(
                state = state,
                onSignIn = { if (activity != null) viewModel.signInWithGoogle(activity) },
                onSignOut = { viewModel.signOut() },
                onSyncNow = { viewModel.syncNow() },
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Kitchen Defaults & Theme", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = kitchenNameInput,
                        onValueChange = { kitchenNameInput = it },
                        label = { Text("Kitchen / Bakery Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            viewModel.setKitchenName(kitchenNameInput)
                            viewModel.postMessage("Saved kitchen name.")
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Save Kitchen Name")
                    }
                    Text("Currency Symbol", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("$", "£", "€", "¥").forEach { sym ->
                            FilterChip(
                                selected = state.preferences.currencySymbol == sym,
                                onClick = { viewModel.setCurrencySymbol(sym) },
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
                            Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Blend system wallpaper tones instead of Bistro palette",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.preferences.useDynamicColor,
                            onCheckedChange = { viewModel.setUseDynamicColor(it) },
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Data & Legal", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { viewModel.resetSampleCatalog() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Reset Sample Bistro Catalog")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL)),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.privacy_policy_label))
                    }
                }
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (ent.isPro) "PlateMargin Pro Active" else "PlateMargin Free Tier",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = when {
                    ent.hasPlayPro -> "Unlocked via Google Play (${ent.activeProductId ?: "Pro"})."
                    ent.isProPreviewEnabled -> "Unlocked via QA / Offline Pro Preview."
                    else -> "Free tier includes full offline cost trees & CSV export. Upgrade for Gemini invoice OCR, PDFs, and cloud sync."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_paywall"),
                ) {
                    Text(if (ent.isPro) "Manage Pro Plans" else stringResource(R.string.action_upgrade_pro))
                }
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_restore_purchases))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Debug / QA Pro Preview", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Test Pro features offline without Play Billing",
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Optional Cloud Kitchen Sync", style = MaterialTheme.typography.titleMedium)
            Text(
                text = sync.statusMessage ?: if (sync.isSignedIn) {
                    "Signed in as ${sync.userEmail ?: sync.userDisplayName ?: "Chef"}"
                } else {
                    "Offline-first local storage active. Sign in optionally for Pro Firestore sync."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!sync.isSignedIn) {
                    OutlinedButton(
                        onClick = onSignIn,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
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
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
        }
    }
}
