package com.example.agriapp.ui.screens.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.repository.SaleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SaleFormState(
    val quantityText: String = "",
    val unit: String = "kg",
    val pricePerUnitText: String = "",
    val date: Long = System.currentTimeMillis(),
    val buyer: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val savedSuccessfully: Boolean = false
) {
    val total: Double
        get() = (quantityText.toDoubleOrNull() ?: 0.0) *
                (pricePerUnitText.toDoubleOrNull() ?: 0.0)
}

@HiltViewModel
class SaleViewModel @Inject constructor(
    private val saleRepo: SaleRepository
) : ViewModel() {

    private val _form = MutableStateFlow(SaleFormState())
    val form: StateFlow<SaleFormState> = _form.asStateFlow()

    private inline fun MutableStateFlow<SaleFormState>.update(
        block: (SaleFormState) -> SaleFormState
    ) {
        value = block(value)
    }

    fun onQuantityChanged(v: String) = _form.update { it.copy(quantityText = v, error = null) }
    fun onUnitChanged(v: String) = _form.update { it.copy(unit = v, error = null) }
    fun onPriceChanged(v: String) = _form.update { it.copy(pricePerUnitText = v, error = null) }
    fun onDateChanged(v: Long) = _form.update { it.copy(date = v, error = null) }
    fun onBuyerChanged(v: String) = _form.update { it.copy(buyer = v) }
    fun onNotesChanged(v: String) = _form.update { it.copy(notes = v) }

    fun save(userCropId: String) {
        val state = _form.value
        val qty = state.quantityText.toDoubleOrNull()
        val price = state.pricePerUnitText.toDoubleOrNull()
        if (qty == null || qty <= 0) {
            _form.value = state.copy(error = "Enter a valid quantity")
            return
        }
        if (price == null || price <= 0) {
            _form.value = state.copy(error = "Enter a valid price per unit")
            return
        }

        viewModelScope.launch {
            _form.value = state.copy(isSaving = true, error = null)
            try {
                saleRepo.logSale(
                    userCropId = userCropId,
                    quantity = qty,
                    unit = state.unit,
                    pricePerUnit = price,
                    date = state.date,
                    buyer = state.buyer.ifBlank { null },
                    notes = state.notes.ifBlank { null }
                )
                _form.value = _form.value.copy(
                    isSaving = false,
                    savedSuccessfully = true
                )
            } catch (t: Throwable) {
                _form.value = _form.value.copy(
                    isSaving = false,
                    error = t.message ?: "Failed to save"
                )
            }
        }
    }
}