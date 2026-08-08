package info.eliumontoyasadec.cryptotracker.ui.shell

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelProvider
import info.eliumontoyasadec.cryptotracker.data.seed.CatalogSeeder
import info.eliumontoyasadec.cryptotracker.data.seed.DatabaseWiper
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.DeleteMovementUseCase
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.EditMovementUseCase
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.LoadMovementsUseCase
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.MoveBetweenWalletsUseCase
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.RegisterMovementUseCase
import info.eliumontoyasadec.cryptotracker.domain.interactor.movement.SwapMovementUseCase
import info.eliumontoyasadec.cryptotracker.domain.queries.PortfolioQueries
import info.eliumontoyasadec.cryptotracker.domain.repositories.CryptoRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.FiatRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.HoldingRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.MovementRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.TransactionRunner
import info.eliumontoyasadec.cryptotracker.domain.repositories.WalletRepository
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.CryptoFilter
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementMode
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementsViewModelFactory
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletBreakdownViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.CryptoDetailViewModel
import info.eliumontoyasadec.cryptotracker.ui.screens.WalletDetailViewModel


data class AppDeps(
    val portfolioQueries: PortfolioQueries,
    val catalogSeeder: CatalogSeeder,
    val databaseWiper: DatabaseWiper,
    val portfolioRepository: PortfolioRepository,
    val portfolioSummaryRepository: PortfolioSummaryRepositoryRoom,
    val walletRepository: WalletRepository,
    val cryptoRepository: CryptoRepository,
    val fiatRepository: FiatRepository,

//  deps para Movements UseCases (interfaces dominio)
    val movementRepository: MovementRepository,
    val holdingRepository: HoldingRepository,
    val txRunner: TransactionRunner


) {
    fun cryptoDetailViewModelFactory(assetId: String): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(CryptoDetailViewModel::class.java))
                return CryptoDetailViewModel(
                    assetId = assetId,
                    portfolios = portfolioRepository,
                    queries = portfolioQueries,
                    summaries = portfolioSummaryRepository,
                    movements = movementRepository
                ) as T
            }
        }

    fun walletBreakdownViewModelFactory(): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(WalletBreakdownViewModel::class.java))
                return WalletBreakdownViewModel(
                    portfolios = portfolioRepository,
                    summaries = portfolioSummaryRepository
                ) as T
            }
        }

    fun walletDetailViewModelFactory(walletId: Long): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(WalletDetailViewModel::class.java))
                return WalletDetailViewModel(
                    walletId = walletId,
                    portfolios = portfolioRepository,
                    summaries = portfolioSummaryRepository,
                    movements = movementRepository
                ) as T
            }
        }

    /**
     * Wiring manual para MovementsViewModel (productivo).
     * En tests/E2E puedes seguir creando el VM sin pasar este factory.
     */
    fun movementsViewModelFactory(
        mode: MovementMode,
        assetIdResolver: (CryptoFilter) -> String?
    ): ViewModelProvider.Factory {
        val loadUC = LoadMovementsUseCase(
            portfolioRepo = portfolioRepository,
            walletRepo = walletRepository,
            assetRepo = cryptoRepository,
            movementRepo = movementRepository
        )

        val registerUC = RegisterMovementUseCase(
            portfolioRepo = portfolioRepository,
            walletRepo = walletRepository,
            assetRepo = cryptoRepository,
            movementRepo = movementRepository,
            holdingRepo = holdingRepository,
            tx = txRunner
        )
        val editUC = EditMovementUseCase(
            movementRepo = movementRepository,
            holdingRepo = holdingRepository,
            tx = txRunner
        )
        val deleteUC = DeleteMovementUseCase(
            movementRepo = movementRepository,
            holdingRepo = holdingRepository,
            tx = txRunner
        )
        val swapUC = SwapMovementUseCase(
            portfolioRepo = portfolioRepository,
            walletRepo = walletRepository,
            assetRepo = cryptoRepository,
            movementRepo = movementRepository,
            holdingRepo = holdingRepository,
            tx = txRunner
        )
        val moveUC = MoveBetweenWalletsUseCase(
            portfolioRepo = portfolioRepository,
            walletRepo = walletRepository,
            assetRepo = cryptoRepository,
            movementRepo = movementRepository,
            holdingRepo = holdingRepository,
            tx = txRunner
        )

        return MovementsViewModelFactory(
            mode = mode,
            loadMovements = loadUC,
            registerMovement = registerUC,
            editMovement = editUC,
            deleteMovement = deleteUC,
            swapMovement = swapUC,
            moveBetweenWallets = moveUC,
            assetIdResolver = assetIdResolver,
            portfolioRepo = portfolioRepository,
            walletRepo = walletRepository
        )
    }
}
val LocalAppDeps = staticCompositionLocalOf<AppDeps> {
    error("AppDeps not provided. Provide it from MainActivity using CompositionLocalProvider.")
}
