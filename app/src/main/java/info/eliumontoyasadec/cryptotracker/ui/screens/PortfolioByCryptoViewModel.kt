package info.eliumontoyasadec.cryptotracker.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.eliumontoyasadec.cryptotracker.domain.queries.PortfolioQueries
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.domain.views.PortfolioByCryptoRowView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

sealed interface PortfolioByCryptoState { data object Loading: PortfolioByCryptoState; data object Empty: PortfolioByCryptoState; data class Content(val rows: List<PortfolioByCryptoRowView>): PortfolioByCryptoState; data class Error(val message:String): PortfolioByCryptoState }
class PortfolioByCryptoViewModel(private val portfolios: PortfolioRepository, private val queries: PortfolioQueries): ViewModel() {
 private val _state=MutableStateFlow<PortfolioByCryptoState>(PortfolioByCryptoState.Loading); val state:StateFlow<PortfolioByCryptoState> = _state.asStateFlow()
 init { viewModelScope.launch { val p=portfolios.getDefault(); if(p==null) _state.value=PortfolioByCryptoState.Empty else queries.portfolioByCryptos(p.portfolioId).catch { _state.value=PortfolioByCryptoState.Error(it.message?:"No se pudo cargar el portafolio") }.collect { _state.value=if(it.isEmpty()) PortfolioByCryptoState.Empty else PortfolioByCryptoState.Content(it) } } }
}
