package info.eliumontoyasadec.cryptotracker.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import info.eliumontoyasadec.cryptotracker.ui.admin.cryptos.AdminCryptosScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.delete.DeleteDataScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.fiat.AdminFiatScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.load.LoadInitialCatalogsScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.portfolios.AdminPortfoliosScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.setup.SetupInitialScreen
import info.eliumontoyasadec.cryptotracker.ui.admin.wallets.AdminWalletsScreen
import info.eliumontoyasadec.cryptotracker.ui.factories.PortfolioViewModelFactory
import info.eliumontoyasadec.cryptotracker.ui.portfolio.PortfolioScreen
import info.eliumontoyasadec.cryptotracker.ui.portfolio.PortfolioViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.CryptoDetailScreen
import info.eliumontoyasadec.cryptotracker.ui.screens.CryptoDetailViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.PortfolioByCryptosScreen
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletBreakdownScreen
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletBreakdownViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletDetailScreen
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletDetailViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.CryptoFilter
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementMode
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementsScreen
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementsViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.defaultMovementAssetId
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showAddMenu by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // NOTE: `destination.route` is the pattern (e.g., "crypto_detail/{assetId}") so we must read args.
    val isCryptoDetail = currentRoute == AppDestination.CryptoDetail.route
    val cryptoSymbol = backStackEntry?.arguments?.getString("assetId")?.uppercase()

    val isWalletDetail = currentRoute == AppDestination.WalletDetail.route

    // ✅ Detail screens = show Back arrow
    // (No tocamos el NavHost; esto solo cambia el ícono del TopAppBar)
    val detailRoutes = setOf(
        AppDestination.CryptoDetail.route,
        AppDestination.WalletDetail.route,

        // Admin sub-screens (opened from Setup Inicial)
        AppDestination.AdminDeleteData.route,
        AppDestination.AdminSetupCatalogs.route,
        AppDestination.AdminCryptos.route,
        AppDestination.AdminWallets.route,
        AppDestination.AdminFiat.route,
        AppDestination.AdminPortfolio.route
    )

    val isDetailScreen = currentRoute in detailRoutes

    // Detail routes expose creation shortcuts; list routes do not advertise unsupported filters.
    val isListScreen = !(isCryptoDetail || isWalletDetail)

    val snackbarHostState = remember { SnackbarHostState() }
    ModalNavigationDrawer(drawerState = drawerState, drawerContent = {
        AppDrawer(currentRoute = currentRoute, onNavigate = { route ->
            scope.launch {
                navController.navigate(route) {
                    launchSingleTop = true
                }
                drawerState.close()
            }
        })
    }) {
        Scaffold(topBar = {
            TopAppBar(title = {
                Text(
                    text = when {
                        isCryptoDetail -> cryptoSymbol ?: "Crypto"
                        isWalletDetail -> "Cartera"
                        else -> routeToTitle(currentRoute)
                    }
                )
            }, navigationIcon = {
                if (isDetailScreen) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                } else {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(
                            imageVector = Icons.Default.Menu, contentDescription = "Menú"
                        )
                    }
                }
            }, actions = {
                if (!isListScreen) {
                    Box {
                        IconButton(onClick = { showAddMenu = true }) {
                            Icon(Icons.Filled.Add, contentDescription = "Agregar")
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Movimiento") },
                                onClick = {
                                    showAddMenu = false
                                    navController.navigate(AppDestination.InMovements.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Swap") },
                                onClick = {
                                    showAddMenu = false
                                    navController.navigate(AppDestination.Swaps.route)
                                }
                            )
                        }
                    }
                }
            })
        }, snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { padding ->
            NavHost(
                navController = navController,
                startDestination = AppDestination.Portfolio.route,
                modifier = Modifier.padding(padding)
            ) {
                composable(AppDestination.Portfolio.route) {
                    val queries =
                        LocalAppDeps.current.portfolioQueries // te explico abajo cómo crear esto
                    val vm: PortfolioViewModel = viewModel(
                        factory = PortfolioViewModelFactory(
                            portfolioId = 1L, // temporal: default portfolio
                            queries = queries
                        )
                    )

                    val state = vm.state.collectAsState().value

                    PortfolioScreen(state = state, onRowClick = { assetId ->
                        navController.navigate(AppDestination.CryptoDetail.routeFor(assetId)) {
                            launchSingleTop = true
                        }
                    })
                }
                composable(AppDestination.PortfolioByCrypto.route) {
                    PortfolioByCryptosScreen()
                }
                composable(AppDestination.WalletBreakdown.route) {
                    val deps = LocalAppDeps.current
                    val vm: WalletBreakdownViewModel = viewModel(
                        factory = deps.walletBreakdownViewModelFactory()
                    )
                    val state = vm.state.collectAsState().value

                    WalletBreakdownScreen(
                        state = state,
                        onToggleShowEmpty = vm::toggleShowEmpty,
                        onChangeSort = vm::changeSort,
                        onWalletClick = { walletId ->
                            navController.navigate(AppDestination.WalletDetail.routeFor(walletId)) {
                                launchSingleTop = true
                            }
                        },
                        onAddMovement = {
                            navController.navigate(AppDestination.InMovements.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(AppDestination.InMovements.route) {
                    val deps = LocalAppDeps.current
                    val vm: MovementsViewModel = viewModel(
                        key = "movements-in",
                        factory = deps.movementsViewModelFactory( mode = MovementMode.IN,
                            assetIdResolver = ::defaultMovementAssetId)
                    )

                    val state = vm.state.collectAsState().value

                    MovementsScreen(
                        title = "Movimientos de Entrada",
                        state = state,
                        onSelectWallet = vm::selectWallet,
                        onSelectCrypto = vm::selectCrypto,
                        onCreate = vm::startCreate,
                        onEdit = vm::startEdit,
                        onRequestDelete = vm::requestDelete,
                        onCancelDelete = vm::cancelDelete,
                        onConfirmDelete = {
                            vm.confirmDelete(it)
                            scope.launch { snackbarHostState.showSnackbar("Movimiento eliminado") }
                        },
                        onDismissForms = vm::dismissForms,
                        onMovementDraftChange = vm::changeMovementDraft,
                        onMovementSave = {
                            vm.saveMovement()
                            scope.launch { snackbarHostState.showSnackbar("Movimiento guardado") }
                        },
                        onSwapDraftChange = vm::changeSwapDraft,
                        onSwapSave = {
                            vm.saveSwap()
                            scope.launch { snackbarHostState.showSnackbar("Swap guardado") }
                        }, onClearError = vm::clearError
                    )
                }
                composable(AppDestination.OutMovements.route) {
                    val vm: MovementsViewModel = viewModel(
                        key = "movements-out",
                        factory = LocalAppDeps.current.movementsViewModelFactory( mode = MovementMode.OUT,
                            assetIdResolver = ::defaultMovementAssetId)
                    )

                    val state = vm.state.collectAsState().value

                    MovementsScreen(
                        title = "Movimientos de Salida",
                        state = state,
                        onSelectWallet = vm::selectWallet,
                        onSelectCrypto = vm::selectCrypto,
                        onCreate = vm::startCreate,
                        onEdit = vm::startEdit,
                        onRequestDelete = vm::requestDelete,
                        onCancelDelete = vm::cancelDelete,
                        onConfirmDelete = {
                            vm.confirmDelete(it)
                            scope.launch { snackbarHostState.showSnackbar("Movimiento eliminado") }
                        },
                        onDismissForms = vm::dismissForms,
                        onMovementDraftChange = vm::changeMovementDraft,
                        onMovementSave = {
                            vm.saveMovement()
                            scope.launch { snackbarHostState.showSnackbar("Movimiento guardado") }
                        },
                        onSwapDraftChange = vm::changeSwapDraft,
                        onSwapSave = {
                            vm.saveSwap()
                            scope.launch { snackbarHostState.showSnackbar("Swap guardado") }
                        }, onClearError = vm::clearError
                    )
                }
                composable(AppDestination.BetweenWallets.route) {
                    val vm: MovementsViewModel = viewModel(
                        key = "movements-between",
                        factory = LocalAppDeps.current.movementsViewModelFactory( mode = MovementMode.BETWEEN,
                            assetIdResolver = ::defaultMovementAssetId)
                    )
                    val state = vm.state.collectAsState().value

                    MovementsScreen(
                        title = "Movimientos Entre Carteras",
                        state = state,
                        onSelectWallet = vm::selectWallet,
                        onSelectCrypto = vm::selectCrypto,
                        onCreate = vm::startCreate,
                        onEdit = vm::startEdit,
                        onRequestDelete = vm::requestDelete,
                        onCancelDelete = vm::cancelDelete,
                        onConfirmDelete = {
                            vm.confirmDelete(it)
                            scope.launch { snackbarHostState.showSnackbar("Movimiento eliminado") }
                        },
                        onDismissForms = vm::dismissForms,
                        onMovementDraftChange = vm::changeMovementDraft,
                        onMovementSave = vm::saveMovement,
                        onSwapDraftChange = vm::changeSwapDraft,
                        onSwapSave = {
                            vm.saveSwap()
                            scope.launch { snackbarHostState.showSnackbar("Swap guardado") }
                        },
                        onClearError = vm::clearError,
                        allowRowActions = false
                    )
                }
                composable(AppDestination.Swaps.route) {

                    val vm: MovementsViewModel = viewModel(
                        key = "movements-swap",
                        factory = LocalAppDeps.current.movementsViewModelFactory( mode = MovementMode.SWAP,
                            assetIdResolver = ::defaultMovementAssetId)
                    )

                    val state = vm.state.collectAsState().value

                    MovementsScreen(
                        title = "Movimientos de Swaps",
                        state = state,
                        onSelectWallet = vm::selectWallet,
                        onSelectCrypto = vm::selectCrypto,
                        onCreate = vm::startCreate,
                        onEdit = vm::startEdit,
                        onRequestDelete = vm::requestDelete,
                        onCancelDelete = vm::cancelDelete,
                        onConfirmDelete = {
                            vm.confirmDelete(it)
                            scope.launch { snackbarHostState.showSnackbar("Movimiento eliminado") }
                        },
                        onDismissForms = vm::dismissForms,
                        onMovementDraftChange = vm::changeMovementDraft,
                        onMovementSave = {
                            vm.saveMovement()
                            scope.launch { snackbarHostState.showSnackbar("Movimiento guardado") }
                        },
                        onSwapDraftChange = vm::changeSwapDraft,
                        onSwapSave = {
                            vm.saveSwap()
                            scope.launch { snackbarHostState.showSnackbar("Swap guardado") }
                        },
                        onClearError = vm::clearError
                    )
                }

                composable(AppDestination.Admin.route) {
                    // Admin = Setup Inicial
                    SetupInitialScreen(
                        onDeleteAllData = { navController.navigate(AppDestination.AdminDeleteData.route) },
                        onLoadInitialCatalogs = { navController.navigate(AppDestination.AdminSetupCatalogs.route) }
                    )
                }
                composable(AppDestination.AdminDeleteData.route) {
                    DeleteDataScreen(onClose = { navController.popBackStack() })
                }
                composable(AppDestination.AdminCryptos.route) {
                    AdminCryptosScreen(
                    )
                }

                composable(AppDestination.AdminWallets.route) {
                    AdminWalletsScreen(
                    )
                }

                composable(AppDestination.AdminFiat.route) {
                    AdminFiatScreen(
                    )
                }

                composable(AppDestination.AdminPortfolio.route) {
                    AdminPortfoliosScreen(
                    )
                }

                composable(
                    route = AppDestination.CryptoDetail.route,
                    arguments = listOf(navArgument("assetId") { type = NavType.StringType })
                ) { entry ->
                    val assetId = entry.arguments?.getString("assetId").orEmpty()
                    val deps = LocalAppDeps.current
                    val vm: CryptoDetailViewModel = viewModel(
                        factory = deps.cryptoDetailViewModelFactory(assetId)
                    )
                    val state = vm.state.collectAsState().value

                    CryptoDetailScreen(state = state)
                }
                composable(
                    route = AppDestination.WalletDetail.route,
                    arguments = listOf(navArgument("walletId") { type = NavType.LongType })
                ) { entry ->
                    val walletId = entry.arguments?.getLong("walletId") ?: -1L
                    val deps = LocalAppDeps.current
                    val vm: WalletDetailViewModel = viewModel(
                        factory = deps.walletDetailViewModelFactory(walletId)
                    )
                    val state = vm.state.collectAsState().value

                    WalletDetailScreen(state = state)
                }
                composable(AppDestination.AdminSetupCatalogs.route) {
                    LoadInitialCatalogsScreen(onClose = { navController.popBackStack() })
                }
            }
        }
    }

}

@Composable
private fun AppDrawer(
    currentRoute: String?, onNavigate: (String) -> Unit
) {
    ModalDrawerSheet {
        Text(
            text = "CryptoTracker",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        DrawerSectionTitle("Portafolio")
        mainMenu.forEach { dest -> DrawerItem(dest, currentRoute, onNavigate) }

        DrawerSectionTitle("Movimientos")
        movementsMenu.forEach { dest -> DrawerItem(dest, currentRoute, onNavigate) }

        DrawerSectionTitle("Administración")
        adminMenu.forEach { dest -> DrawerItem(dest, currentRoute, onNavigate) }
    }
}

@Composable
private fun DrawerSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun DrawerItem(
    dest: AppDestination,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationDrawerItem(
        label = { Text(dest.label) },
        selected = currentRoute == dest.route,
        onClick = { onNavigate(dest.route) },
        icon = { Icon(dest.icon, contentDescription = dest.label) },
        modifier = modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}

private fun routeToTitle(route: String?): String = when (route) {
    AppDestination.Portfolio.route -> "Portafolio"
    AppDestination.PortfolioByCrypto.route -> "Portafolio por Cryptos"
    AppDestination.WalletBreakdown.route -> "Desglose por Carteras"
    AppDestination.InMovements.route -> "Entrada"
    AppDestination.OutMovements.route -> "Salida"
    AppDestination.BetweenWallets.route -> "Entre Carteras"
    AppDestination.Swaps.route -> "Swaps"
    AppDestination.Admin.route -> "Setup Inicial"
    AppDestination.AdminDeleteData.route -> "Eliminar datos"
    AppDestination.AdminSetupCatalogs.route -> "Cargar catálogos"
    AppDestination.AdminCryptos.route -> "Cryptos"
    AppDestination.AdminWallets.route -> "Carteras"
    AppDestination.AdminFiat.route -> "FIAT"
    AppDestination.AdminPortfolio.route -> "Portafolio"
    else -> "CryptoTracker"
}

private fun symbolToCryptoFilter(symbol: String): CryptoFilter {
    return try {
        CryptoFilter.valueOf(symbol.trim().uppercase())
    } catch (_: Throwable) {
        CryptoFilter.BTC
    }
}
