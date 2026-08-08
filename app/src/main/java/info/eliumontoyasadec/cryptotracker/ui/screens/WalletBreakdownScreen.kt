@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package info.eliumontoyasadec.cryptotracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WalletBreakdownRow(
    val walletId: Long,
    val walletName: String,
    /** Cost basis, not a live market valuation. */
    val investedUsd: Double,
    val realizedPnlUsd: Double
)

enum class WalletSortBy(val label: String) {
    INVESTED("Invertido"),
    REALIZED_PNL("P&L realizado")
}

data class WalletBreakdownUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val showEmpty: Boolean = false,
    val sortBy: WalletSortBy = WalletSortBy.INVESTED,
    val rows: List<WalletBreakdownRow> = emptyList(),
    val visibleRows: List<WalletBreakdownRow> = emptyList()
)

@Composable
fun WalletBreakdownScreen(
    state: WalletBreakdownUiState,
    onToggleShowEmpty: () -> Unit,
    onChangeSort: (WalletSortBy) -> Unit,
    onWalletClick: (walletId: Long) -> Unit,
    onAddMovement: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Desglose por Carteras", style = MaterialTheme.typography.headlineSmall)
            IconButton(onClick = onAddMovement) {
                Icon(Icons.Filled.Add, contentDescription = "Agregar movimiento")
            }
        }

        ElevatedCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Filtros", style = MaterialTheme.typography.titleMedium)
                HorizontalDivider()

                Text("Mostrar", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.showEmpty,
                            onClick = onToggleShowEmpty,
                            label = { Text("Incluir vacías") }
                        )
                    }
                }

                Text("Orden", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WalletSortBy.entries) { option ->
                        FilterChip(
                            selected = option == state.sortBy,
                            onClick = { onChangeSort(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
            }
        }

        ElevatedCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Carteras", style = MaterialTheme.typography.titleMedium)
                    Text("${state.visibleRows.size}", style = MaterialTheme.typography.labelLarge)
                }
                HorizontalDivider()

                when {
                    state.isLoading -> Text("Cargando carteras…", style = MaterialTheme.typography.bodyMedium)
                    state.errorMessage != null -> Text(
                        state.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.visibleRows.isEmpty() -> Text(
                        "No hay carteras para mostrar con los filtros actuales.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.visibleRows, key = { it.walletId }) { row ->
                            WalletRowItem(row = row, onClick = { onWalletClick(row.walletId) })
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletRowItem(row: WalletBreakdownRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.walletName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Invertido: ${formatUsd(row.investedUsd)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(formatUsd(row.realizedPnlUsd), style = MaterialTheme.typography.titleMedium)
    }
}

private fun formatUsd(value: Double): String = "$" + "%,.2f".format(value)

class WalletBreakdownViewModel(
    private val portfolios: PortfolioRepository,
    private val summaries: PortfolioSummaryRepositoryRoom
) : ViewModel() {

    private val _state = MutableStateFlow(WalletBreakdownUiState())
    val state: StateFlow<WalletBreakdownUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { loadWallets() }
    }

    fun toggleShowEmpty() = updateFilters(showEmpty = !_state.value.showEmpty)

    fun changeSort(sort: WalletSortBy) = updateFilters(sortBy = sort)

    private fun updateFilters(
        showEmpty: Boolean = _state.value.showEmpty,
        sortBy: WalletSortBy = _state.value.sortBy
    ) {
        val next = _state.value.copy(showEmpty = showEmpty, sortBy = sortBy)
        _state.value = next.copy(visibleRows = apply(next))
    }

    private suspend fun loadWallets() {
        try {
            val portfolio = portfolios.getDefault()
            val rows = portfolio?.let { selected ->
                summaries.getWalletTotalsByPortfolio(selected.portfolioId).map { total ->
                    WalletBreakdownRow(
                        walletId = total.walletId,
                        walletName = total.walletName,
                        investedUsd = total.investedUsd,
                        realizedPnlUsd = total.realizedPnlUsd
                    )
                }
            }.orEmpty()
            val loaded = _state.value.copy(isLoading = false, errorMessage = null, rows = rows)
            _state.value = loaded.copy(visibleRows = apply(loaded))
        } catch (error: Throwable) {
            _state.value = _state.value.copy(
                isLoading = false,
                errorMessage = error.message ?: "No se pudo cargar el desglose por carteras"
            )
        }
    }

    private fun apply(state: WalletBreakdownUiState): List<WalletBreakdownRow> {
        val filtered = state.rows.filter { row ->
            state.showEmpty || row.investedUsd != 0.0 || row.realizedPnlUsd != 0.0
        }
        return when (state.sortBy) {
            WalletSortBy.INVESTED -> filtered.sortedByDescending { it.investedUsd }
            WalletSortBy.REALIZED_PNL -> filtered.sortedByDescending { it.realizedPnlUsd }
        }
    }
}
