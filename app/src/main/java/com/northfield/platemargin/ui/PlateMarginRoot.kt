package com.northfield.platemargin.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.platemargin.R
import com.northfield.platemargin.ui.components.ProPaywallSheet
import com.northfield.platemargin.ui.screens.CostTreeScreen
import com.northfield.platemargin.ui.screens.KitchenSettingsScreen
import com.northfield.platemargin.ui.screens.MenuMatrixScreen
import com.northfield.platemargin.ui.screens.VendorPantryScreen
import com.northfield.platemargin.ui.state.KitchenAction
import com.northfield.platemargin.ui.state.KitchenDestination
import com.northfield.platemargin.ui.state.PlateMarginUiState
import com.northfield.platemargin.ui.state.PlateMarginViewModel
import com.northfield.platemargin.ui.theme.PlateMarginTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlateMarginRoot(
    viewModel: PlateMarginViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val activity = LocalContext.current as? Activity
    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 600

    BackHandler(enabled = state.selectedDishId != null) {
        viewModel.onAction(KitchenAction.CloseDishTree)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onAction(KitchenAction.ClearMessage)
        }
    }

    PlateMarginTheme(useDynamicColor = state.preferences.useDynamicColor) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpandedWidth) {
                    PlateMarginBottomBar(
                        active = state.activeDestination,
                        onNavigate = { viewModel.onAction(KitchenAction.Navigate(it)) },
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpandedWidth) {
                    PlateMarginRail(
                        active = state.activeDestination,
                        onNavigate = { viewModel.onAction(KitchenAction.Navigate(it)) },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DestinationContent(state = state, onAction = viewModel::onAction)
                }
            }
        }

        if (state.showPaywall) {
            ProPaywallSheet(
                entitlement = state.entitlement,
                onDismiss = { viewModel.onAction(KitchenAction.ShowPaywall(false)) },
                onSelectPlan = { productId ->
                    if (activity != null) {
                        viewModel.onAction(KitchenAction.PurchaseProPlan(activity, productId))
                    } else {
                        viewModel.onAction(KitchenAction.PostMessage("Play Billing requires an active screen."))
                    }
                },
                onRestorePurchases = { viewModel.onAction(KitchenAction.RestorePurchases) },
                onToggleProPreview = { viewModel.onAction(KitchenAction.SetProPreview(it)) },
            )
        }
    }
}

@Composable
private fun DestinationContent(
    state: PlateMarginUiState,
    onAction: (KitchenAction) -> Unit,
) {
    when (state.activeDestination) {
        KitchenDestination.COST_TREE -> CostTreeScreen(state = state, onAction = onAction)
        KitchenDestination.MATRIX -> MenuMatrixScreen(state = state, onAction = onAction)
        KitchenDestination.PANTRY -> VendorPantryScreen(state = state, onAction = onAction)
        KitchenDestination.STUDIO -> KitchenSettingsScreen(state = state, onAction = onAction)
    }
}

@Composable
private fun PlateMarginBottomBar(
    active: KitchenDestination,
    onNavigate: (KitchenDestination) -> Unit,
) {
    NavigationBar {
        navItems().forEach { item ->
            NavigationBarItem(
                selected = active == item.destination,
                onClick = { onNavigate(item.destination) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.tag),
            )
        }
    }
}

@Composable
private fun PlateMarginRail(
    active: KitchenDestination,
    onNavigate: (KitchenDestination) -> Unit,
) {
    NavigationRail {
        navItems().forEach { item ->
            NavigationRailItem(
                selected = active == item.destination,
                onClick = { onNavigate(item.destination) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.tag),
            )
        }
    }
}

private data class NavEntry(
    val destination: KitchenDestination,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String,
)

private fun navItems(): List<NavEntry> = listOf(
    NavEntry(KitchenDestination.COST_TREE, R.string.nav_cost_tree, Icons.Default.AccountTree, "tab_cost_tree"),
    NavEntry(KitchenDestination.MATRIX, R.string.nav_matrix, Icons.Default.GridView, "tab_matrix"),
    NavEntry(KitchenDestination.PANTRY, R.string.nav_pantry, Icons.Default.Inventory2, "tab_pantry"),
    NavEntry(KitchenDestination.STUDIO, R.string.nav_studio, Icons.Default.Tune, "tab_studio"),
)
