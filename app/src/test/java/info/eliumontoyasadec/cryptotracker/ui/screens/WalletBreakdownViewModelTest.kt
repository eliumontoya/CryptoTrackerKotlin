package info.eliumontoyasadec.cryptotracker.ui.screens

import info.eliumontoyasadec.cryptotracker.domain.model.Portfolio
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.room.queries.PortfolioSummaryDao
import info.eliumontoyasadec.cryptotracker.room.queries.rows.PortfolioWalletTotalRow
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import info.eliumontoyasadec.cryptotracker.ui.admin.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletBreakdownViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val portfolios: PortfolioRepository = mockk()
    private val summaryDao: PortfolioSummaryDao = mockk()
    private val summaries = PortfolioSummaryRepositoryRoom(summaryDao)

    @Test
    fun `no default portfolio produces a loaded empty state without querying totals`() = runTest {
        coEvery { portfolios.getDefault() } returns null

        val viewModel = WalletBreakdownViewModel(portfolios, summaries)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(emptyList<WalletBreakdownRow>(), viewModel.state.value.rows)
        assertNull(viewModel.state.value.errorMessage)
        coVerify(exactly = 0) { summaryDao.getWalletTotalsByPortfolio(any()) }
    }

    @Test
    fun `default portfolio wallet aggregates are mapped and sorted by invested cost`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(42L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(42L) } returns listOf(
            total(walletId = 2L, name = "Cold", invested = 150.0, realizedPnl = 5.0),
            total(walletId = 1L, name = "Main", invested = 500.0, realizedPnl = -10.0)
        )

        val viewModel = WalletBreakdownViewModel(portfolios, summaries)
        advanceUntilIdle()

        assertEquals(
            listOf(
                WalletBreakdownRow(1L, "Main", 500.0, -10.0),
                WalletBreakdownRow(2L, "Cold", 150.0, 5.0)
            ),
            viewModel.state.value.visibleRows
        )
        coVerify(exactly = 1) { summaryDao.getWalletTotalsByPortfolio(42L) }
    }

    @Test
    fun `empty wallets are hidden by default and included when requested`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(7L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(7L) } returns listOf(
            total(walletId = 1L, name = "Active", invested = 100.0, realizedPnl = 0.0),
            total(walletId = 2L, name = "Empty", invested = 0.0, realizedPnl = 0.0)
        )

        val viewModel = WalletBreakdownViewModel(portfolios, summaries)
        advanceUntilIdle()

        assertEquals(listOf("Active"), viewModel.state.value.visibleRows.map { it.walletName })

        viewModel.toggleShowEmpty()

        assertEquals(listOf("Active", "Empty"), viewModel.state.value.visibleRows.map { it.walletName })
    }

    @Test
    fun `sorting by realized P and L uses the persisted realized aggregate`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(8L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(8L) } returns listOf(
            total(walletId = 1L, name = "Loss", invested = 50.0, realizedPnl = -5.0),
            total(walletId = 2L, name = "Gain", invested = 30.0, realizedPnl = 20.0)
        )

        val viewModel = WalletBreakdownViewModel(portfolios, summaries)
        advanceUntilIdle()
        viewModel.changeSort(WalletSortBy.REALIZED_PNL)

        assertEquals(listOf("Gain", "Loss"), viewModel.state.value.visibleRows.map { it.walletName })
    }

    @Test
    fun `aggregate query failures are exposed as an error state`() = runTest {
        coEvery { portfolios.getDefault() } returns portfolio(9L)
        coEvery { summaryDao.getWalletTotalsByPortfolio(9L) } throws IllegalStateException("boom")

        val viewModel = WalletBreakdownViewModel(portfolios, summaries)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals("boom", viewModel.state.value.errorMessage)
    }

    private fun portfolio(id: Long) = Portfolio(id, "Main", null, isDefault = true)

    private fun total(
        walletId: Long,
        name: String,
        invested: Double,
        realizedPnl: Double
    ) = PortfolioWalletTotalRow(
        portfolioId = 1L,
        walletId = walletId,
        walletName = name,
        totalDistinctCryptos = 0,
        investedUsd = invested,
        realizedPnlUsd = realizedPnl,
        lastUpdatedAt = null
    )
}
