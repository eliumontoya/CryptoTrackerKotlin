package info.eliumontoyasadec.cryptotracker.ui.screens

import info.eliumontoyasadec.cryptotracker.domain.model.Movement
import info.eliumontoyasadec.cryptotracker.domain.model.MovementType
import info.eliumontoyasadec.cryptotracker.domain.model.Portfolio
import info.eliumontoyasadec.cryptotracker.domain.repositories.MovementRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.room.queries.PortfolioSummaryDao
import info.eliumontoyasadec.cryptotracker.room.queries.rows.PortfolioWalletTotalRow
import info.eliumontoyasadec.cryptotracker.room.queries.rows.WalletHoldingRow
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import info.eliumontoyasadec.cryptotracker.ui.admin.MainDispatcherRule
import info.eliumontoyasadec.cryptotracker.ui.shell.AppDestination
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val portfolios: PortfolioRepository = mockk()
    private val summaryDao: PortfolioSummaryDao = mockk()
    private val summaries = PortfolioSummaryRepositoryRoom(summaryDao)
    private val movements: MovementRepository = mockk()

    @Test
    fun `missing default portfolio produces an empty state without querying wallet data`() = runTest {
        coEvery { portfolios.getDefault() } returns null

        val viewModel = WalletDetailViewModel(5L, portfolios, summaries, movements)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isEmpty)
        coVerify(exactly = 0) { summaryDao.getWalletTotalsByPortfolio(any()) }
        coVerify(exactly = 0) { summaryDao.getHoldingsByWallet(any()) }
        coVerify(exactly = 0) { movements.list(any(), any(), any()) }
    }

    @Test
    fun `wallet ID maps persisted wallet totals holdings and movements`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(42L) } returns listOf(
            walletTotal(walletId = 5L, name = "Renamed wallet", cost = 12_000.0, pnl = 250.0)
        )
        coEvery { summaryDao.getHoldingsByWallet(5L) } returns listOf(
            holding(assetId = "BTC", quantity = 0.5, cost = 12_000.0, pnl = 250.0)
        )
        coEvery { movements.list(42L, 5L, null) } returns listOf(
            movement(id = 9L, assetId = "BTC", type = MovementType.SELL, quantity = 0.1)
        )

        val viewModel = WalletDetailViewModel(5L, portfolios, summaries, movements)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertFalse(state.isEmpty)
        assertEquals(5L, state.walletId)
        assertEquals("Renamed wallet", state.walletName)
        assertEquals(12_000.0, state.totalCostUsd, 0.0)
        assertEquals(250.0, state.totalPnlUsd, 0.0)
        assertEquals(listOf("BTC"), state.cryptos.map { it.assetId })
        assertEquals(12_000.0, state.cryptos.single().costUsd, 0.0)
        assertEquals(listOf(9L), state.movements.map { it.id })
        coVerify(exactly = 1) { movements.list(42L, 5L, null) }
    }

    @Test
    fun `wallet outside the default portfolio is reported and not queried`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(42L) } returns listOf(
            walletTotal(walletId = 6L, name = "Other", cost = 0.0, pnl = 0.0)
        )

        val viewModel = WalletDetailViewModel(5L, portfolios, summaries, movements)
        advanceUntilIdle()

        assertEquals(
            "La cartera no pertenece al portafolio predeterminado.",
            viewModel.state.value.errorMessage
        )
        coVerify(exactly = 0) { summaryDao.getHoldingsByWallet(any()) }
        coVerify(exactly = 0) { movements.list(any(), any(), any()) }
    }

    @Test
    fun `wallet with no holdings or movements is empty but has no error`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(42L) } returns listOf(
            walletTotal(walletId = 5L, name = "Empty", cost = 0.0, pnl = 0.0)
        )
        coEvery { summaryDao.getHoldingsByWallet(5L) } returns emptyList()
        coEvery { movements.list(42L, 5L, null) } returns emptyList()

        val viewModel = WalletDetailViewModel(5L, portfolios, summaries, movements)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isEmpty)
        assertEquals("Empty", viewModel.state.value.walletName)
        assertEquals(null, viewModel.state.value.errorMessage)
    }

    @Test
    fun `query failures are exposed as an error state`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(42L) } throws IllegalStateException("boom")

        val viewModel = WalletDetailViewModel(5L, portfolios, summaries, movements)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals("boom", viewModel.state.value.errorMessage)
    }

    @Test
    fun `detail route stores a wallet ID rather than a wallet name`() {
        assertEquals("wallet_detail/5", AppDestination.WalletDetail.routeFor(5L))
        assertEquals("wallet_detail/{walletId}", AppDestination.WalletDetail.route)
    }

    private fun portfolio(id: Long) = Portfolio(id, "Main", null, isDefault = true)

    private fun walletTotal(walletId: Long, name: String, cost: Double, pnl: Double) =
        PortfolioWalletTotalRow(
            portfolioId = 42L,
            walletId = walletId,
            walletName = name,
            totalDistinctCryptos = 1,
            investedUsd = cost,
            realizedPnlUsd = pnl,
            lastUpdatedAt = null
        )

    private fun holding(assetId: String, quantity: Double, cost: Double, pnl: Double) =
        WalletHoldingRow(
            walletId = 5L,
            walletName = "Renamed wallet",
            assetId = assetId,
            cryptoName = "Bitcoin",
            quantity = quantity,
            costUsd = cost,
            realizedPnlUsd = pnl,
            updatedAt = 0L
        )

    private fun movement(id: Long, assetId: String, type: MovementType, quantity: Double) = Movement(
        id = id,
        portfolioId = 42L,
        walletId = 5L,
        assetId = assetId,
        type = type,
        quantity = quantity,
        price = 60_000.0,
        feeQuantity = 0.0,
        timestamp = 1_000L,
        notes = "Persisted",
        groupId = null
    )
}
