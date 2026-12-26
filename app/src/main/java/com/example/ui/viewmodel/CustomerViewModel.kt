package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.KiranaApp
import com.example.data.CartLine
import com.example.data.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerOrderUiState(
    val isPlacingOrder: Boolean = false,
    val lastOrderId: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Handles Customer Mode order placement directly into Firebase Firestore `orders` collection
 * with explicit loading, success (`"Order sent to Firebase: #<orderId>"`), and exact error states.
 */
class CustomerViewModel(
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _orderState = MutableStateFlow(CustomerOrderUiState())
    val orderState: StateFlow<CustomerOrderUiState> = _orderState.asStateFlow()

    fun placeOrder(
        customerUid: String,
        customerEmail: String,
        customerName: String,
        mobile: String,
        address: String,
        deliveryType: String,
        paymentMethod: String,
        cart: List<CartLine>,
        parchhiPath: String?,
        notes: String,
        onSuccess: (orderId: String, message: String) -> Unit,
        onError: (message: String) -> Unit = {}
    ) {
        if (cart.isEmpty() && parchhiPath.isNullOrBlank() && notes.isBlank()) {
            val msg = "Please add items, a Parchhi photo, or order notes."
            _orderState.update { it.copy(errorMessage = msg, statusMessage = null) }
            onError(msg)
            return
        }
        if (_orderState.value.isPlacingOrder) return

        viewModelScope.launch {
            _orderState.update {
                it.copy(
                    isPlacingOrder = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }

            val result = orderRepository.placeOrder(
                customerUid = customerUid,
                customerEmail = customerEmail,
                customerName = customerName,
                mobile = mobile,
                address = address,
                deliveryType = deliveryType,
                paymentMethod = paymentMethod,
                cart = cart,
                parchhiPath = parchhiPath,
                notes = notes
            )

            result.onSuccess { orderId ->
                val msg = "Order sent to Firebase: #$orderId"
                _orderState.update {
                    it.copy(
                        isPlacingOrder = false,
                        lastOrderId = orderId,
                        statusMessage = msg,
                        errorMessage = null
                    )
                }
                onSuccess(orderId, msg)
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() }
                    ?: err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: err::class.java.simpleName
                _orderState.update {
                    it.copy(
                        isPlacingOrder = false,
                        errorMessage = msg,
                        statusMessage = null
                    )
                }
                onError(msg)
            }
        }
    }

    fun clearFeedback() {
        _orderState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    class Factory(private val app: KiranaApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerViewModel(app.container.orderRepository) as T
        }
    }
}
