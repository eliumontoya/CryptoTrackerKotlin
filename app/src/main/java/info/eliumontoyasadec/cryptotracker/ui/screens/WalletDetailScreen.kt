package info.eliumontoyasadec.cryptotracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.eliumontoyasadec.cryptotracker.domain.model.MovementType
import info.eliumontoyasadec.cryptotracker.domain.repositories.MovementRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Persisted holding, including its remaining cost basis and realized P&L. */
data class WalletCryptoRow(
    val assetId: String,
    val cryptoName: String?,
    val quantity: Double,
    val costUsd: Double,
    val realizedPnlUsd: Double
)

/** Persisted movement in the current wallet, keyed by its database ID. */
data class WalletMovementRow(
    val id: Long,
    val timestamp: Long,
    val type: MovementType,
    val assetId: String,
    val quantity: Double,
    val feeQuantity: Double,
    val notes: String?
)

data class WalletDetailUiState(
    /** Stable database key from the navigation route. */
    val walletId: Long = -1L,
    val walletName: String = "",
    val isLoading: Boolean = true,
    val isEmpty: Boolean = false,
    val errorMessage: String? = null,
    /** Remaining cost basis, not a market valuation. */
    val totalCostUsd: Double = 0.0,
    val totalPnlUsd: Double = 0.0,
    val cryptos: List<WalletCryptoRow> = emptyList(),
    val movements: List<WalletMovementRow> = emptyList()
)

private enum class WalletDetailTab(val label: String) {
    HOLDINGS("Holdings"),
    MOVEMENTS("Movimientos")
}

@Composable
fun WalletDetailScreen(state: WalletDetailUiState) {
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state.errorMessage != null -> Box(
            Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
        }

        state.isEmpty -> Box(
            Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No hay holdings ni movimientos para ${state.walletName}.")
        }

        else -> WalletDetailContent(state)
    }
}

@Composable
private fun WalletDetailContent(state: WalletDetailUiState) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = WalletDetailTab.entries

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Detalle: ${state.walletName}", style = MaterialTheme.typography.headlineSmall)
        WalletSummaryCard(state.totalCostUsd, state.totalPnlUsd)

        TabRow(selectedTabIndex = selectedTabIndex) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = index == selectedTabIndex,
                    onClick = { selectedTabIndex = index },
                    text = { Text(tab.label) }
                )
            }
        }

        when (tabs[selectedTabIndex]) {
            WalletDetailTab.HOLDINGS -> WalletHoldingsList(state.cryptos)
            WalletDetailTab.MOVEMENTS -> WalletMovementsList(state.movements)
        }
    }
}

@Composable
private fun WalletSummaryCard(totalCostUsd: Double, totalPnlUsd: Double) {
    ElevatedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Resumen", style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            SummaryRow("Costo pendiente (USD)", formatUsd(totalCostUsd))
            SummaryRow("P&L realizado", formatUsd(totalPnlUsd))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun WalletHoldingsList(rows: List<WalletCryptoRow>) {
    ElevatedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Holdings", style = MaterialTheme.typography.titleMedium)
                Text("${rows.size}", style = MaterialTheme.typography.labelLarge)
            }
            HorizontalDivider()
            if (rows.isEmpty()) {
                Text("No hay cryptos en esta cartera.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(rows, key = { it.assetId }) { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.assetId, style = MaterialTheme.typography.titleMedium)
                                Text(formatQty(row.quantity), style = MaterialTheme.typography.titleMedium)
                            }
                            row.cryptoName?.takeIf { it.isNotBlank() }?.let { Text(it) }
                            SummaryRow("Costo pendiente", formatUsd(row.costUsd))
                            SummaryRow("P&L realizado", formatUsd(row.realizedPnlUsd))
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletMovementsList(rows: List<WalletMovementRow>) {
    ElevatedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Movimientos", style = MaterialTheme.typography.titleMedium)
                Text("${rows.size}", style = MaterialTheme.typography.labelLarge)
            }
            HorizontalDivider()
            if (rows.isEmpty()) {
                Text("No hay movimientos en esta cartera.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(rows, key = { it.id }) { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatDate(row.timestamp), style = MaterialTheme.typography.labelMedium)
                            Text(movementLabel(row))
                            row.notes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/**
 * Loads only data that belongs to the active default portfolio.  The route uses
 * [walletId], so changing a wallet's name cannot change what it displays.
 */
class WalletDetailViewModel(
    private val walletId: Long,
    private val portfolios: PortfolioRepository,
    private val summaries: PortfolioSummaryRepositoryRoom,
    private val movements: MovementRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WalletDetailUiState(walletId = walletId))
    val state: StateFlow<WalletDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val portfolio = portfolios.getDefault()
            if (portfolio == null || walletId <= 0L) {
                _state.value = WalletDetailUiState(
                    walletId = walletId,
                    isLoading = false,
                    isEmpty = true
                )
                return
            }

            val wallet = summaries.getWalletTotalsByPortfolio(portfolio.portfolioId)
                .firstOrNull { it.walletId == walletId }
            if (wallet == null) {
                _state.value = WalletDetailUiState(
                    walletId = walletId,
                    isLoading = false,
                    errorMessage = "La cartera no pertenece al portafolio predeterminado."
                )
                return
            }

            val holdings = summaries.getHoldingsByWallet(walletId)
                .map {
                    WalletCryptoRow(
                        assetId = it.assetId,
                        cryptoName = it.cryptoName,
                        quantity = it.quantity,
                        costUsd = it.costUsd,
                        realizedPnlUsd = it.realizedPnlUsd
                    )
                }
            val movementRows = movements.list(portfolio.portfolioId, walletId = walletId)
                .map {
                    WalletMovementRow(
                        id = it.id,
                        timestamp = it.timestamp,
                        type = it.type,
                        assetId = it.assetId,
                        quantity = it.quantity,
                        feeQuantity = it.feeQuantity,
                        notes = it.notes
                    )
                }

            _state.value = WalletDetailUiState(
                walletId = walletId,
                walletName = wallet.walletName,
                isLoading = false,
                isEmpty = holdings.isEmpty() && movementRows.isEmpty(),
                totalCostUsd = wallet.investedUsd,
                totalPnlUsd = wallet.realizedPnlUsd,
                cryptos = holdings,
                movements = movementRows
            )
        } catch (error: Throwable) {
            _state.value = WalletDetailUiState(
                walletId = walletId,
                isLoading = false,
                errorMessage = error.message ?: "No se pudo cargar el detalle de la cartera"
            )
        }
    }
}

private fun movementLabel(movement: WalletMovementRow): String {
    val direction = when (movement.type) {
        MovementType.SELL, MovementType.TRANSFER_OUT, MovementType.WITHDRAW, MovementType.FEE -> "-"
        else -> "+"
    }
    return "${movement.type.name} · $direction${formatQty(movement.quantity)} ${movement.assetId}"
}

private fun formatDate(timestamp: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date(timestamp))

private fun formatUsd(value: Double): String = "$" + "%,.2f".format(value)

private fun formatQty(value: Double): String = when {
    value >= 1000.0 -> "%,.0f".format(value)
    value >= 10.0 -> "%,.2f".format(value)
    value >= 1.0 -> "%,.4f".format(value)
    else -> "%,.6f".format(value)
}
