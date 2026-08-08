package info.eliumontoyasadec.cryptotracker.ui.screens

import info.eliumontoyasadec.cryptotracker.domain.model.Movement
import info.eliumontoyasadec.cryptotracker.domain.model.MovementType
import info.eliumontoyasadec.cryptotracker.domain.model.Portfolio
import info.eliumontoyasadec.cryptotracker.domain.queries.PortfolioQueries
import info.eliumontoyasadec.cryptotracker.domain.repositories.MovementRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.domain.views.PortfolioByCryptoRowView
import info.eliumontoyasadec.cryptotracker.room.queries.PortfolioSummaryDao
import info.eliumontoyasadec.cryptotracker.room.queries.rows.WalletHoldingRow
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import info.eliumontoyasadec.cryptotracker.ui.admin.MainDispatcherRule
import info.eliumontoyasadec.cryptotracker.ui.shell.AppDestination
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CryptoDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val portfolios: PortfolioRepository = mockk()
    private val queries: PortfolioQueries = mockk()
    private val summaryDao: PortfolioSummaryDao = mockk()
    private val summaries = PortfolioSummaryRepositoryRoom(summaryDao)
    private val movementRepository: MovementRepository = mockk()

    @Test
    fun `initial state stays loading while default portfolio is resolving`() {
        val viewModel = CryptoDetailViewModel(
            "btc", portfolios, queries, summaries, movementRepository
        )

        assertTrue(viewModel.state.value.isLoading)
        assertEquals("BTC", viewModel.state.value.assetId)
    }

    @Test
    fun `no default portfolio produces an empty state without detail queries`() = runTest {
        coEvery { portfolios.getDefault() } returns null

        val viewModel = CryptoDetailViewModel(
            "BTC", portfolios, queries, summaries, movementRepository
        )
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.isEmpty)
        coVerify(exactly = 0) { summaryDao.getHoldingsByPortfolio(any()) }
        io.mockk.verify(exactly = 0) { queries.portfolioByCryptos(any()) }
        coVerify(exactly = 0) { movementRepository.list(any(), any(), any()) }
    }

    @Test
    fun `default portfolio maps persisted summary holdings and movements for the asset id`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getHoldingsByPortfolio(42L) } returns listOf(
            holding(walletId = 2L, walletName = "Cold", assetId = "BTC", quantity = 0.1),
            holding(walletId = 1L, walletName = "Main", assetId = "BTC", quantity = 0.4),
            holding(walletId = 1L, walletName = "Main", assetId = "ETH", quantity = 2.0)
        )
        coEvery { movementRepository.list(42L, null, "BTC") } returns listOf(
            movement(id = 9L, type = MovementType.SELL, quantity = 0.1, timestamp = 2_000L),
            movement(id = 8L, type = MovementType.BUY, quantity = 0.5, timestamp = 1_000L)
        )
        every { queries.portfolioByCryptos(42L) } returns flowOf(
            listOf(
                summary(assetId = "BTC", quantity = 0.5, costUsd = 12_000.0, pnlUsd = 250.0),
                summary(assetId = "ETH", quantity = 2.0, costUsd = 4_000.0, pnlUsd = 0.0)
            )
        )

        val viewModel = CryptoDetailViewModel(
            "btc", portfolios, queries, summaries, movementRepository
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertFalse(state.isEmpty)
        assertEquals("BTC", state.assetId)
        assertEquals(0.5, state.totalQty, 0.0)
        assertEquals(12_000.0, state.totalCostUsd, 0.0)
        assertEquals(250.0, state.totalPnlUsd, 0.0)
        assertEquals(listOf("Cold", "Main"), state.byWallet.map { it.walletName })
        assertEquals(listOf(9L, 8L), state.movements.map { it.id })
        coVerify(exactly = 1) { summaryDao.getHoldingsByPortfolio(42L) }
        coVerify(exactly = 1) { movementRepository.list(42L, null, "BTC") }
        io.mockk.verify(exactly = 1) { queries.portfolioByCryptos(42L) }
    }

    @Test
    fun `asset without holdings movements or summary produces an empty state`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(7L)
        coEvery { summaryDao.getHoldingsByPortfolio(7L) } returns emptyList()
        coEvery { movementRepository.list(7L, null, "SOL") } returns emptyList()
        every { queries.portfolioByCryptos(7L) } returns flowOf(emptyList())

        val viewModel = CryptoDetailViewModel(
            "SOL", portfolios, queries, summaries, movementRepository
        )
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isEmpty)
    }

    @Test
    fun `summary query failures are exposed as an error state`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(9L)
        coEvery { summaryDao.getHoldingsByPortfolio(9L) } returns emptyList()
        coEvery { movementRepository.list(9L, null, "BTC") } returns emptyList()
        every { queries.portfolioByCryptos(9L) } returns flow { throw IllegalStateException("boom") }

        val viewModel = CryptoDetailViewModel(
            "BTC", portfolios, queries, summaries, movementRepository
        )
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals("boom", viewModel.state.value.errorMessage)
    }

    @Test
    fun `detail route uses the crypto catalog asset id rather than a display name`() {
        assertEquals("crypto_detail/BTC", AppDestination.CryptoDetail.routeFor("btc"))
        assertEquals("crypto_detail/{assetId}", AppDestination.CryptoDetail.route)
    }

    private fun portfolio(id: Long) = Portfolio(id, "Main", null, isDefault = true)

    private fun holding(
        walletId: Long,
        walletName: String,
        assetId: String,
        quantity: Double
    ) = WalletHoldingRow(
        walletId = walletId,
        walletName = walletName,
        assetId = assetId,
        cryptoName = assetId,
        quantity = quantity,
        costUsd = 0.0,
        realizedPnlUsd = 0.0,
        updatedAt = 0L
    )

    private fun summary(assetId: String, quantity: Double, costUsd: Double, pnlUsd: Double) =
        PortfolioByCryptoRowView(
            portfolioId = 42L,
            cryptoSymbol = assetId,
            quantity = quantity,
            costUsd = costUsd,
            realizedSalesUsd = 0.0,
            realizedPnlUsd = pnlUsd
        )

    private fun movement(id: Long, type: MovementType, quantity: Double, timestamp: Long) = Movement(
        id = id,
        portfolioId = 42L,
        walletId = 1L,
        assetId = "BTC",
        type = type,
        quantity = quantity,
        price = null,
        feeQuantity = 0.0,
        timestamp = timestamp,
        notes = null,
        groupId = null
    )
}
