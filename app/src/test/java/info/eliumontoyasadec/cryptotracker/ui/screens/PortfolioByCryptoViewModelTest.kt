package info.eliumontoyasadec.cryptotracker.ui.screens

import info.eliumontoyasadec.cryptotracker.domain.model.Portfolio
import info.eliumontoyasadec.cryptotracker.domain.queries.PortfolioQueries
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.domain.views.PortfolioByCryptoRowView
import info.eliumontoyasadec.cryptotracker.ui.admin.MainDispatcherRule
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PortfolioByCryptoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val portfolios: PortfolioRepository = mockk()
    private val queries: PortfolioQueries = mockk()

    @Test
    fun `initial state is loading while default portfolio is resolving`() {
        val viewModel = PortfolioByCryptoViewModel(portfolios, queries)

        assertEquals(PortfolioByCryptoState.Loading, viewModel.state.value)
    }

    @Test
    fun `no default portfolio produces empty state without querying rows`() = runTest {
        coEvery { portfolios.getDefault() } returns null

        val viewModel = PortfolioByCryptoViewModel(portfolios, queries)
        advanceUntilIdle()

        assertEquals(PortfolioByCryptoState.Empty, viewModel.state.value)
        coVerify(exactly = 1) { portfolios.getDefault() }
        io.mockk.verify(exactly = 0) { queries.portfolioByCryptos(any()) }
    }

    @Test
    fun `default portfolio id is used to load portfolio by crypto rows`() = runTest {
        val defaultPortfolio = Portfolio(42L, "Main", null, isDefault = true)
        val rows = listOf(row(symbol = "BTC", quantity = 0.5))
        coEvery { portfolios.getDefault() } returns defaultPortfolio
        every { queries.portfolioByCryptos(42L) } returns flowOf(rows)

        val viewModel = PortfolioByCryptoViewModel(portfolios, queries)
        advanceUntilIdle()

        assertEquals(PortfolioByCryptoState.Content(rows), viewModel.state.value)
        coVerify(exactly = 1) { portfolios.getDefault() }
        io.mockk.verify(exactly = 1) { queries.portfolioByCryptos(42L) }
    }

    @Test
    fun `empty rows from default portfolio produce empty state`() = runTest {
        coEvery { portfolios.getDefault() } returns Portfolio(7L, "Main", null, isDefault = true)
        every { queries.portfolioByCryptos(7L) } returns flowOf(emptyList())

        val viewModel = PortfolioByCryptoViewModel(portfolios, queries)
        advanceUntilIdle()

        assertEquals(PortfolioByCryptoState.Empty, viewModel.state.value)
    }

    @Test
    fun `row query failure produces error state`() = runTest {
        coEvery { portfolios.getDefault() } returns Portfolio(9L, "Main", null, isDefault = true)
        every { queries.portfolioByCryptos(9L) } returns flow { throw IllegalStateException("boom") }

        val viewModel = PortfolioByCryptoViewModel(portfolios, queries)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is PortfolioByCryptoState.Error)
        assertEquals("boom", (state as PortfolioByCryptoState.Error).message)
    }

    private fun row(symbol: String, quantity: Double) = PortfolioByCryptoRowView(
        portfolioId = 42L,
        cryptoSymbol = symbol,
        quantity = quantity,
        costUsd = 100.0,
        realizedSalesUsd = 0.0,
        realizedPnlUsd = 0.0
    )
}
