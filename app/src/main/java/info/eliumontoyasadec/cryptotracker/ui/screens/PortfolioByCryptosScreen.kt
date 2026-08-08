package info.eliumontoyasadec.cryptotracker.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import info.eliumontoyasadec.cryptotracker.ui.shell.LocalAppDeps

@Composable fun PortfolioByCryptosScreen() {
 val deps=LocalAppDeps.current
 val vm:PortfolioByCryptoViewModel=viewModel(factory=object: androidx.lifecycle.ViewModelProvider.Factory { override fun <T:androidx.lifecycle.ViewModel> create(c:Class<T>):T = PortfolioByCryptoViewModel(deps.portfolioRepository,deps.portfolioQueries) as T })
 val s = vm.state.collectAsState().value
 when(s) { PortfolioByCryptoState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment=androidx.compose.ui.Alignment.Center){CircularProgressIndicator()}; PortfolioByCryptoState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment=androidx.compose.ui.Alignment.Center){Text("No hay cryptos en el portafolio.")}; is PortfolioByCryptoState.Error -> Text(s.message); is PortfolioByCryptoState.Content -> Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Portafolio por Cryptos",style=MaterialTheme.typography.headlineSmall); s.rows.forEach { ElevatedCard { Text("${it.cryptoSymbol} · Disponible: ${it.quantity} · USD invertido: ${it.costUsd}",Modifier.padding(12.dp)) } } } }
}
