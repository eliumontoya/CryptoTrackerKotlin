package info.eliumontoyasadec.cryptotracker.domain.interactor.movement

data class SwapMovementCommand(
    val portfolioId: Long,
    val walletId: Long,
    val fromAssetId: String,
    val toAssetId: String,
    val fromQuantity: Double,
    val toQuantity: Double,
    val feeQuantity: Double = 0.0,
    val timestamp: Long,
    val notes: String = ""
)
