@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package info.eliumontoyasadec.cryptotracker.ui.screens.movements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import info.eliumontoyasadec.cryptotracker.domain.model.Wallet
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SwapAssetOption(
    val assetId: String,
    val label: String
)

data class SwapDraft(
    val walletId: Long? = null,
    val fromAssetId: String? = null,
    val toAssetId: String? = null,
    val fromQtyText: String = "",
    val toQtyText: String = "",
    val feeQtyText: String = "",
    val timestamp: Long? = null,
    val dateLabel: String = "Hoy",
    val notes: String = ""
)

@Composable
fun SwapFormSheetContent(
    draft: SwapDraft,
    wallets: List<Wallet>,
    assets: List<SwapAssetOption>,
    onDraftChange: (SwapDraft) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val fromQtyRaw = draft.fromQtyText.trim()
    val toQtyRaw = draft.toQtyText.trim()
    val feeRaw = draft.feeQtyText.trim()
    val assetIds = assets.mapTo(mutableSetOf()) { it.assetId }

    val canSave =
        draft.walletId != null &&
            draft.fromAssetId in assetIds &&
            draft.toAssetId in assetIds &&
            draft.fromAssetId != draft.toAssetId &&
            fromQtyRaw.toDoubleOrNull()?.let { it > 0.0 } == true &&
            toQtyRaw.toDoubleOrNull()?.let { it > 0.0 } == true &&
            (feeRaw.isBlank() || feeRaw.toDoubleOrNull()?.let { it >= 0.0 } == true)

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = draft.timestamp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag(MovementTags.SwapSheet),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Nuevo swap", style = MaterialTheme.typography.titleLarge)
        HorizontalDivider()

        Text("Cartera", style = MaterialTheme.typography.labelLarge)
        if (wallets.isEmpty()) {
            Text("No hay wallets disponibles. Crea una wallet primero.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(wallets, key = { it.walletId }) { wallet ->
                    FilterChip(
                        modifier = Modifier.testTag(MovementTags.swapWallet(wallet.walletId)),
                        selected = draft.walletId == wallet.walletId,
                        onClick = { onDraftChange(draft.copy(walletId = wallet.walletId)) },
                        label = { Text(wallet.name) }
                    )
                }
            }
        }

        HorizontalDivider()
        Text("Activos activos del catálogo", style = MaterialTheme.typography.labelLarge)
        if (assets.size < 2) {
            Text("Se requieren al menos dos cryptos activas en el catálogo para registrar un swap.")
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Vendes", style = MaterialTheme.typography.labelMedium)
                    AssetChipRow(
                        options = assets,
                        selectedAssetId = draft.fromAssetId,
                        onSelect = { onDraftChange(draft.copy(fromAssetId = it)) },
                        tagForAsset = MovementTags::swapFromAsset
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Compras", style = MaterialTheme.typography.labelMedium)
                    AssetChipRow(
                        options = assets,
                        selectedAssetId = draft.toAssetId,
                        onSelect = { onDraftChange(draft.copy(toAssetId = it)) },
                        tagForAsset = MovementTags::swapToAsset
                    )
                }
            }
        }

        OutlinedTextField(
            value = draft.fromQtyText,
            onValueChange = { onDraftChange(draft.copy(fromQtyText = it)) },
            label = { Text("Cantidad vendida") },
            modifier = Modifier.fillMaxWidth().testTag(MovementTags.SwapFromQuantity),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = draft.toQtyText,
            onValueChange = { onDraftChange(draft.copy(toQtyText = it)) },
            label = { Text("Cantidad comprada") },
            modifier = Modifier.fillMaxWidth().testTag(MovementTags.SwapToQuantity),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = draft.feeQtyText,
            onValueChange = { onDraftChange(draft.copy(feeQtyText = it)) },
            label = { Text("Fee (opcional)") },
            modifier = Modifier.fillMaxWidth().testTag(MovementTags.SwapFee),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        HorizontalDivider()
        Text("Fecha", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text(draft.dateLabel)
        }
        OutlinedTextField(
            value = draft.notes,
            onValueChange = { onDraftChange(draft.copy(notes = it)) },
            label = { Text("Notas (opcional)") },
            modifier = Modifier.fillMaxWidth().testTag(MovementTags.SwapNotes)
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            Button(
                onClick = onSave,
                enabled = canSave,
                modifier = Modifier.weight(1f).testTag(MovementTags.SwapFormSave)
            ) { Text("Guardar") }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDraftChange(
                                draft.copy(
                                    timestamp = millis,
                                    dateLabel = formatSwapDate(millis)
                                )
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AssetChipRow(
    options: List<SwapAssetOption>,
    selectedAssetId: String?,
    onSelect: (String) -> Unit,
    tagForAsset: (String) -> String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options, key = { it.assetId }) { option ->
            FilterChip(
                modifier = Modifier.testTag(tagForAsset(option.assetId)),
                selected = option.assetId == selectedAssetId,
                onClick = { onSelect(option.assetId) },
                label = { Text(option.label) }
            )
        }
    }
}

private fun formatSwapDate(timestamp: Long): String {
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd").withLocale(Locale.getDefault())
    return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
}
