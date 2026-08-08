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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import info.eliumontoyasadec.cryptotracker.domain.model.MovementType
import info.eliumontoyasadec.cryptotracker.domain.queries.PortfolioQueries
import info.eliumontoyasadec.cryptotracker.domain.repositories.MovementRepository
import info.eliumontoyasadec.cryptotracker.domain.repositories.PortfolioRepository
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** A wallet holding for the asset identified by [assetId]. */
data class CryptoWalletRow(
    val walletId: Long,
    val walletName: String,
    val quantity: Double
)

/** A persisted movement for the asset identified by [assetId]. */
data class CryptoMovementRow(
    val id: Long,
    val timestamp: Long,
    val type: MovementType,
    val quantity: Double,
    val feeQuantity: Double,
    val notes: String?
)

data class CryptoDetailUiState(
    /** Catalog primary key, never a display label. */
    val assetId: String = "",
    val isLoading: Boolean = true,
    val isEmpty: Boolean = false,
    val errorMessage: String? = null,
    val totalQty: Double = 0.0,
    /** Remaining holding cost basis; this is not a live market value. */
    val totalCostUsd: Double = 0.0,
    val totalPnlUsd: Double = 0.0,
    val byWallet: List<CryptoWalletRow> = emptyList(),
    val movements: List<CryptoMovementRow> = emptyList()
)

@Composable
fun CryptoDetailScreen(state: CryptoDetailUiState) {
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
            Text("No hay datos para ${state.assetId} en el portafolio predeterminado.")
        }

        else -> CryptoDetailContent(state)
    }
}

@Composable
private fun CryptoDetailContent(state: CryptoDetailUiState) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Detalle: ${state.assetId}", style = MaterialTheme.typography.headlineSmall)

        ElevatedCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Resumen", style = MaterialTheme.typography.titleMedium)
                HorizontalDivider()
                SummaryRow("Cantidad total", formatQty(state.totalQty))
                SummaryRow("Costo pendiente (USD)", formatUsd(state.totalCostUsd))
                SummaryRow("P&L realizado", formatUsd(state.totalPnlUsd))
            }
        }

        ElevatedCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Distribución por cartera", style = MaterialTheme.typography.titleMedium)
                    Text("${state.byWallet.size}", style = MaterialTheme.typography.labelLarge)
                }
                HorizontalDivider()
                if (state.byWallet.isEmpty()) {
                    Text("No hay holdings para esta crypto.")
                } else {
                    state.byWallet.forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.walletName)
                            Text(formatQty(row.quantity))
                        }
                    }
                }
            }
        }

        ElevatedCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Movimientos", style = MaterialTheme.typography.titleMedium)
                    Text("${state.movements.size}", style = MaterialTheme.typography.labelLarge)
                }
                HorizontalDivider()
                if (state.movements.isEmpty()) {
                    Text("No hay movimientos para esta crypto.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.movements, key = { it.id }) { movement ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(formatDate(movement.timestamp), style = MaterialTheme.typography.labelMedium)
                                Text(movementLabel(state.assetId, movement))
                                movement.notes?.takeIf { it.isNotBlank() }?.let { Text(it) }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Resolves all data from the selected default portfolio. [assetId] is the catalog
 * key (`cryptos.symbol`), so renaming a crypto cannot break an already-open route.
 */
class CryptoDetailViewModel(
    private val assetId: String,
    private val portfolios: PortfolioRepository,
    private val queries: PortfolioQueries,
    private val summaries: PortfolioSummaryRepositoryRoom,
    private val movements: MovementRepository
) : ViewModel() {

    private val normalizedAssetId = assetId.trim().uppercase(Locale.ROOT)
    private val _state = MutableStateFlow(CryptoDetailUiState(assetId = normalizedAssetId))
    val state: StateFlow<CryptoDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            load()
        }
    }

    private suspend fun load() {
        try {
            val portfolio = portfolios.getDefault()
            if (portfolio == null || normalizedAssetId.isBlank()) {
                _state.value = CryptoDetailUiState(
                    assetId = normalizedAssetId,
                    isLoading = false,
                    isEmpty = true
                )
                return
            }

            val walletRows = summaries.getHoldingsByPortfolio(portfolio.portfolioId)
                .asSequence()
                .filter { it.assetId.equals(normalizedAssetId, ignoreCase = true) }
                .map { CryptoWalletRow(it.walletId, it.walletName, it.quantity) }
                .sortedBy { it.walletName.lowercase(Locale.ROOT) }
                .toList()
            val movementRows = movements.list(
                portfolioId = portfolio.portfolioId,
                assetId = normalizedAssetId
            ).map {
                CryptoMovementRow(
                    id = it.id,
                    timestamp = it.timestamp,
                    type = it.type,
                    quantity = it.quantity,
                    feeQuantity = it.feeQuantity,
                    notes = it.notes
                )
            }

            queries.portfolioByCryptos(portfolio.portfolioId).collectLatest { rows ->
                val summary = rows.firstOrNull {
                    it.cryptoSymbol.equals(normalizedAssetId, ignoreCase = true)
                }
                _state.value = CryptoDetailUiState(
                    assetId = normalizedAssetId,
                    isLoading = false,
                    isEmpty = summary == null && walletRows.isEmpty() && movementRows.isEmpty(),
                    totalQty = summary?.quantity ?: walletRows.sumOf { it.quantity },
                    totalCostUsd = summary?.costUsd ?: 0.0,
                    totalPnlUsd = summary?.realizedPnlUsd ?: 0.0,
                    byWallet = walletRows,
                    movements = movementRows
                )
            }
        } catch (error: Throwable) {
            _state.value = CryptoDetailUiState(
                assetId = normalizedAssetId,
                isLoading = false,
                errorMessage = error.message ?: "No se pudo cargar el detalle de la crypto"
            )
        }
    }
}

private fun movementLabel(assetId: String, movement: CryptoMovementRow): String {
    val direction = when (movement.type) {
        MovementType.SELL, MovementType.TRANSFER_OUT, MovementType.WITHDRAW, MovementType.FEE -> "-"
        else -> "+"
    }
    return "${movement.type.name} · $direction${formatQty(movement.quantity)} $assetId"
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
