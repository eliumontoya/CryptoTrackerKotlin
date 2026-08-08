package info.eliumontoyasadec.cryptotracker.room.queries.rows

data class PortfolioWalletTotalRow(
    val portfolioId: Long,
    val walletId: Long,
    val walletName: String,
    val totalDistinctCryptos: Int,
    val investedUsd: Double,
    val realizedPnlUsd: Double,
    val lastUpdatedAt: Long?
)

data class WalletHoldingRow(
    val walletId: Long,
    val walletName: String,
    val assetId: String,
    val cryptoName: String?,
    val quantity: Double,
    /** Remaining cost basis allocated to this asset in this wallet. */
    val costUsd: Double,
    /** Realized P&L accumulated by this asset in this wallet. */
    val realizedPnlUsd: Double,
    val updatedAt: Long
)

data class PortfolioTotalRow(
    val portfolioId: Long,
    val portfolioName: String,
    val totalWallets: Int,
    val totalDistinctCryptos: Int,
    val lastUpdatedAt: Long?
)
