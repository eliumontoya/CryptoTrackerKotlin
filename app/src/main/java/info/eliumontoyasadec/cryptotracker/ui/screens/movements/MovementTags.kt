package info.eliumontoyasadec.cryptotracker.ui.screens.movements

object MovementTags {

    // Screen
    const val Screen = "movements:screen"

    // List + create entry point
    const val List = "movements:list"
    const val AddButton = "movements:add"

    // Row (dinámico por id)
    fun row(id: String) = "movements:row:$id"
    fun rowMenu(id: String) = "movements:row:$id:menu"
    fun rowEdit(id: String) = "movements:row:$id:edit"
    fun rowDelete(id: String) = "movements:row:$id:delete"

    // Delete dialog
    const val DeleteDialog = "movements:delete_dialog"
    const val DeleteConfirm = "movements:delete_confirm"
    const val DeleteCancel = "movements:delete_cancel"

    // Form sheet
    const val FormSheet = "movements:form_sheet"
    const val FormSheetContainer = "movements:form_sheet_container"

    const val SwapSheet = "swaps:form_sheet"
    const val SwapFormSave = "swap:form:save"

    fun swapRow(typeName: String) = "swap_row_$typeName"


    const val FormTypeChips = "movements:form:type_chips"
    fun formTypeChip(typeName: String) = "movements:form:type:$typeName"
    fun formWallet(walletId: Long) = "movements:form:wallet:$walletId"
    fun formCrypto(crypto: CryptoFilter) = "movements:form:crypto:${crypto.name}"

    const val FormQuantity = "movements:form:quantity"
    const val FormPrice = "movements:form:price"
    const val FormFee = "movements:form:fee"
    const val FormNotes = "movements:form:notes"
    const val FormPickDate = "movements:form:pick_date"
    fun transferSourceWallet(walletId: Long) = "movements:transfer:source_wallet:$walletId"
    fun transferDestinationWallet(walletId: Long) = "movements:transfer:destination_wallet:$walletId"
    const val ErrorDialog = "movements:error_dialog"

    const val FormCancel = "movements:form:cancel"
    const val FormSave = "movements:form:save"

    fun swapWallet(walletId: Long) = "swap:form:wallet:$walletId"
    fun swapFromAsset(assetId: String) = "swap:form:from_asset:$assetId"
    fun swapToAsset(assetId: String) = "swap:form:to_asset:$assetId"
    const val SwapFromQuantity = "swap:form:from_quantity"
    const val SwapToQuantity = "swap:form:to_quantity"
    const val SwapFee = "swap:form:fee"
    const val SwapNotes = "swap:form:notes"
}
