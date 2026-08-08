package info.eliumontoyasadec.cryptotracker.ui.admin.delete

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import info.eliumontoyasadec.cryptotracker.data.seed.DeleteRequest
import info.eliumontoyasadec.cryptotracker.data.seed.DeleteResult
import info.eliumontoyasadec.cryptotracker.data.seed.DatabaseWiper
import kotlinx.coroutines.launch

data class DeleteDataUiState(
    val all: Boolean = false,

    val cryptos: Boolean = true,
    val wallets: Boolean = true,
    val fiat: Boolean = true,
    val movements: Boolean = true,
    val holdings: Boolean = true,
    val portfolio: Boolean = true,

    val loading: Boolean = false,

    val showConfirm: Boolean = false,
    val pendingRequest: DeleteRequest? = null,

    val showResult: Boolean = false,
    val lastResult: DeleteResult? = null,
    val lastError: String? = null
) {
    val anySelected: Boolean
        get() = all || cryptos || wallets || fiat || movements || holdings || portfolio

    /**
     * Movements use NO_ACTION foreign keys to wallets and cryptos, so a parent
     * cannot be deleted while its movement rows remain. Holdings cascade, but
     * including them in the request keeps the result counters truthful.
     */
    val movementsRequired: Boolean
        get() = all || wallets || portfolio || cryptos

    val holdingsRequired: Boolean
        get() = all || wallets || portfolio || cryptos

    val walletsRequired: Boolean
        get() = all || portfolio
}

sealed interface DeleteDataAction {
    data class ToggleAll(val value: Boolean) : DeleteDataAction
    data class ToggleMovements(val value: Boolean) : DeleteDataAction
    data class ToggleHoldings(val value: Boolean) : DeleteDataAction
    data class ToggleWallets(val value: Boolean) : DeleteDataAction
    data class TogglePortfolio(val value: Boolean) : DeleteDataAction
    data class ToggleCryptos(val value: Boolean) : DeleteDataAction
    data class ToggleFiat(val value: Boolean) : DeleteDataAction

    data object RequestDelete : DeleteDataAction
    data object CancelConfirm : DeleteDataAction
    data object ConfirmDelete : DeleteDataAction

    data object DismissResult : DeleteDataAction
}

class DeleteDataViewModel(
    private val wiper: DatabaseWiper
) : ViewModel() {

    var state by mutableStateOf(DeleteDataUiState())

    fun dispatch(action: DeleteDataAction) {
        when (action) {
            is DeleteDataAction.ToggleAll -> {
                val v = action.value
                state = if (v) {
                    state.copy(
                        all = true,
                        cryptos = true,
                        wallets = true,
                        fiat = true,
                        movements = true,
                        holdings = true,
                        portfolio = true
                    )
                } else {
                    state.copy(all = false)
                }
            }

            is DeleteDataAction.ToggleMovements -> toggleMovements(action.value)
            is DeleteDataAction.ToggleHoldings -> toggleHoldings(action.value)
            is DeleteDataAction.ToggleWallets -> toggleWallets(action.value)
            is DeleteDataAction.TogglePortfolio -> togglePortfolio(action.value)
            is DeleteDataAction.ToggleCryptos -> toggleCryptos(action.value)
            is DeleteDataAction.ToggleFiat -> state = state.copy(fiat = action.value)

            DeleteDataAction.RequestDelete -> openConfirm()
            DeleteDataAction.CancelConfirm -> closeConfirm()
            DeleteDataAction.ConfirmDelete -> confirmDelete()

            DeleteDataAction.DismissResult -> {
                state = state.copy(showResult = false, lastResult = null, lastError = null)
            }
        }
    }

    private fun toggleMovements(value: Boolean) {
        state = if (value) state.copy(movements = true) else state.copy(
            movements = false,
            wallets = false,
            portfolio = false,
            cryptos = false
        )
    }

    private fun toggleHoldings(value: Boolean) {
        state = if (value) state.copy(holdings = true) else state.copy(
            holdings = false,
            wallets = false,
            portfolio = false,
            cryptos = false
        )
    }

    private fun toggleWallets(value: Boolean) {
        state = if (value) state.copy(
            wallets = true,
            movements = true,
            holdings = true
        ) else state.copy(wallets = false, portfolio = false)
    }

    private fun togglePortfolio(value: Boolean) {
        state = if (value) state.copy(
            portfolio = true,
            wallets = true,
            movements = true,
            holdings = true
        ) else state.copy(portfolio = false)
    }

    private fun toggleCryptos(value: Boolean) {
        state = if (value) state.copy(
            cryptos = true,
            movements = true,
            holdings = true
        ) else state.copy(cryptos = false)
    }

    private fun buildRequest(): DeleteRequest = DeleteRequest(
        all = state.all,
        wallets = if (state.all) true else state.wallets,
        cryptos = if (state.all) true else state.cryptos,
        fiat = if (state.all) true else state.fiat,
        movements = if (state.all) true else state.movements,
        holdings = if (state.all) true else state.holdings,
        portfolio = if (state.all) true else state.portfolio
    )

    private fun openConfirm() {
        if (state.loading) return
        val req = buildRequest()
        state = state.copy(showConfirm = true, pendingRequest = req)
    }

    private fun closeConfirm() {
        if (state.loading) return
        state = state.copy(showConfirm = false, pendingRequest = null)
    }

    private fun confirmDelete() {
        val req = state.pendingRequest ?: return
        if (state.loading) return

        state = state.copy(showConfirm = false, loading = true)

        viewModelScope.launch {
            try {
                val res = wiper.wipe(req)
                state = state.copy(lastResult = res, lastError = null)
            } catch (t: Throwable) {
                state = state.copy(lastResult = null, lastError = t.message ?: "Fallo desconocido")
            } finally {
                state = state.copy(
                    loading = false,
                    pendingRequest = null,
                    showResult = true
                )
            }
        }
    }
}
