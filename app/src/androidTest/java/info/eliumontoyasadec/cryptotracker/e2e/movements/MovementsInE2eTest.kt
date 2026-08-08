package info.eliumontoyasadec.cryptotracker.e2e.movements

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import info.eliumontoyasadec.cryptotracker.data.queries.RoomPortfolioQueries
import info.eliumontoyasadec.cryptotracker.data.seed.CatalogSeeder
import info.eliumontoyasadec.cryptotracker.data.seed.DatabaseWiper
import info.eliumontoyasadec.cryptotracker.domain.model.Crypto
import info.eliumontoyasadec.cryptotracker.domain.model.Portfolio
import info.eliumontoyasadec.cryptotracker.domain.model.Wallet
import info.eliumontoyasadec.cryptotracker.room.db.AppDatabase
import info.eliumontoyasadec.cryptotracker.room.repositories.CryptoRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.FiatRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.HoldingRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.MovementRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.PortfolioSummaryRepositoryRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.TransactionRunnerRoom
import info.eliumontoyasadec.cryptotracker.room.repositories.WalletRepositoryRoom
import info.eliumontoyasadec.cryptotracker.ui.screens.movements.MovementTags
import info.eliumontoyasadec.cryptotracker.ui.shell.AppDeps
import info.eliumontoyasadec.cryptotracker.ui.shell.AppShell
import info.eliumontoyasadec.cryptotracker.ui.shell.LocalAppDeps
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Route-level checks that use the same Room repositories and AppShell factories as production.
 * Test data and tags are deterministic; no fake movement rows or generated display values are used.
 */
@RunWith(AndroidJUnit4::class)
class MovementsInE2eTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var portfolioRepository: PortfolioRepositoryRoom
    private lateinit var walletRepository: WalletRepositoryRoom
    private lateinit var cryptoRepository: CryptoRepositoryRoom
    private lateinit var holdingRepository: HoldingRepositoryRoom

    private var portfolioId = 0L
    private var primaryWalletId = 0L
    private var secondaryWalletId = 0L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        portfolioRepository = PortfolioRepositoryRoom(db.portfolioDao())
        walletRepository = WalletRepositoryRoom(db.walletDao())
        cryptoRepository = CryptoRepositoryRoom(db.cryptoDao())
        holdingRepository = HoldingRepositoryRoom(db.holdingDao())

        runBlocking {
            portfolioId = portfolioRepository.insert(
                Portfolio(name = "Movement E2E", description = null, isDefault = true)
            )
            primaryWalletId = walletRepository.insert(
                Wallet(0L, portfolioId, "Primary", "", isMain = true)
            )
            secondaryWalletId = walletRepository.insert(
                Wallet(0L, portfolioId, "Secondary", "", isMain = false)
            )
            cryptoRepository.upsertAll(
                listOf(
                    Crypto("BTC", "Bitcoin", isActive = true),
                    Crypto("ETH", "Ethereum", isActive = true)
                )
            )
            holdingRepository.upsert(portfolioId, primaryWalletId, "BTC", 20.0, 1L)
        }

        compose.setContent {
            CompositionLocalProvider(LocalAppDeps provides productionLikeDeps()) {
                AppShell()
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun inbound_route_creates_edits_and_deletes_a_persisted_movement() {
        openMovementRoute("Entrada")

        compose.onNodeWithTag(MovementTags.AddButton).performClick()
        compose.onNodeWithTag(MovementTags.FormSheet).assertExists()
        compose.onNodeWithTag(MovementTags.FormSave).assertIsNotEnabled()
        compose.onNodeWithTag(MovementTags.formCrypto(info.eliumontoyasadec.cryptotracker.ui.screens.movements.CryptoFilter.BTC)).performClick()
        compose.onNodeWithTag(MovementTags.FormQuantity).performTextReplacement("2.5")
        compose.onNodeWithTag(MovementTags.FormNotes).performTextReplacement("initial deposit")
        compose.onNodeWithTag(MovementTags.FormSave).assertIsEnabled().performClick()

        waitForMovementCount(1)
        val movementId = onlyMovementId()
        compose.onNodeWithTag(MovementTags.row(movementId.toString())).assertExists()

        compose.onNodeWithTag(MovementTags.rowEdit(movementId.toString())).performClick()
        // The form exposes the selected type explicitly; preserve the inbound movement type on edit.
        compose.onNodeWithTag(MovementTags.formTypeChip("DEPOSIT")).performClick()
        compose.onNodeWithTag(MovementTags.FormQuantity).performTextReplacement("3.0")
        compose.onNodeWithTag(MovementTags.FormSave).performClick()

        compose.waitUntil(5_000) {
            runBlocking { db.movementDao().findById(movementId)?.quantity == 3.0 }
        }

        compose.onNodeWithTag(MovementTags.rowDelete(movementId.toString())).performClick()
        compose.onNodeWithTag(MovementTags.DeleteDialog).assertExists()
        compose.onNodeWithTag(MovementTags.DeleteConfirm).performClick()

        compose.waitUntil(5_000) { runBlocking { db.movementDao().countAll() == 0 } }
        compose.onNodeWithTag(MovementTags.row(movementId.toString())).assertDoesNotExist()
    }

    @Test
    fun outbound_route_reduces_the_selected_wallet_holding() {
        openMovementRoute("Salida")

        compose.onNodeWithTag(MovementTags.AddButton).performClick()
        compose.onNodeWithTag(MovementTags.formCrypto(info.eliumontoyasadec.cryptotracker.ui.screens.movements.CryptoFilter.BTC)).performClick()
        compose.onNodeWithTag(MovementTags.FormQuantity).performTextReplacement("4.0")
        compose.onNodeWithTag(MovementTags.FormSave).assertIsEnabled().performClick()

        waitForMovementCount(1)
        compose.waitUntil(5_000) {
            runBlocking {
                holdingRepository.findByWalletAsset(primaryWalletId, "BTC")?.quantity == 16.0
            }
        }
    }

    @Test
    fun between_wallets_route_persists_an_atomic_pair_and_moves_holdings() {
        openMovementRoute("Entre Carteras")

        compose.onNodeWithTag(MovementTags.AddButton).performClick()
        compose.onNodeWithTag(MovementTags.FormSheet).assertExists()
        compose.onNodeWithTag(MovementTags.transferSourceWallet(primaryWalletId)).assertExists()
        compose.onNodeWithTag(MovementTags.transferDestinationWallet(secondaryWalletId)).performClick()
        compose.onNodeWithTag(MovementTags.formCrypto(info.eliumontoyasadec.cryptotracker.ui.screens.movements.CryptoFilter.BTC)).performClick()
        compose.onNodeWithTag(MovementTags.FormQuantity).performTextReplacement("5.0")
        compose.onNodeWithTag(MovementTags.FormSave).assertIsEnabled().performClick()

        waitForMovementCount(2)
        compose.waitUntil(5_000) {
            runBlocking {
                holdingRepository.findByWalletAsset(primaryWalletId, "BTC")?.quantity == 15.0 &&
                    holdingRepository.findByWalletAsset(secondaryWalletId, "BTC")?.quantity == 5.0
            }
        }
    }

    private fun openMovementRoute(label: String) {
        compose.onNodeWithContentDescription("Menú").performClick()
        compose.onNodeWithText(label).performClick()
        compose.onNodeWithTag(MovementTags.Screen).assertExists()
    }

    private fun waitForMovementCount(expected: Int) {
        compose.waitUntil(5_000) { runBlocking { db.movementDao().countAll() == expected } }
    }

    private fun onlyMovementId(): Long = runBlocking {
        db.movementDao().list(portfolioId, null, null).single().id
    }

    private fun productionLikeDeps() = AppDeps(
        portfolioQueries = RoomPortfolioQueries(db.portfolioQueriesDao()),
        catalogSeeder = CatalogSeeder(db),
        databaseWiper = DatabaseWiper(db),
        portfolioRepository = portfolioRepository,
        portfolioSummaryRepository = PortfolioSummaryRepositoryRoom(db.portfolioSummaryDao()),
        walletRepository = walletRepository,
        cryptoRepository = cryptoRepository,
        fiatRepository = FiatRepositoryRoom(db.fiatDao()),
        movementRepository = MovementRepositoryRoom(db.movementDao()),
        holdingRepository = holdingRepository,
        txRunner = TransactionRunnerRoom(db)
    )
}
