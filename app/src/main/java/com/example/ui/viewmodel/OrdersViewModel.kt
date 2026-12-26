package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.KiranaApp
import com.example.data.CloudOrder
import com.example.data.OrderRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrdersUiState(
    val orders: List<CloudOrder> = emptyList(),
    val isLoading: Boolean = true,
    val firebaseStatus: String = "Connecting...",
    val isConnected: Boolean = false,
    val errorMessage: String? = null,
    val totalCloudOrders: Int = 0
)

/**
 * Shopkeeper real-time orders ViewModel.
 * Attaches `addSnapshotListener` on the entire Firestore `orders` collection immediately
 * inside `init {}` (no UID/email filter, no `.orderBy` that could hide missing timestamps)
 * and removes it strictly in `onCleared()`.
 */
class OrdersViewModel(
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    private var ordersListener: ListenerRegistration? = null

    init {
        startListening()
    }

    fun startListening() {
        ordersListener?.remove()
        ordersListener = null

        _uiState.update {
            it.copy(
                isLoading = true,
                firebaseStatus = "Connecting...",
                errorMessage = null
            )
        }

        ordersListener = orderRepository.listenToAllOrders(
            onOrdersChanged = { cloudOrders ->
                _uiState.update {
                    it.copy(
                        orders = cloudOrders,
                        isLoading = false,
                        isConnected = true,
                        firebaseStatus = "Connected",
                        errorMessage = null,
                        totalCloudOrders = cloudOrders.size
                    )
                }
            },
            onError = { errMsg ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isConnected = false,
                        firebaseStatus = "Error ($errMsg)",
                        errorMessage = errMsg
                    )
                }
            }
        )
    }

    fun updateOrderStatus(
        orderId: String,
        newStatus: String,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = orderRepository.updateOrderStatus(orderId, newStatus)
            result.onFailure { err ->
                val msg = err.message ?: "Failed to update order status"
                _uiState.update {
                    it.copy(
                        firebaseStatus = "Error ($msg)",
                        errorMessage = msg
                    )
                }
                onError(msg)
            }
        }
    }

    override fun onCleared() {
        ordersListener?.remove()
        ordersListener = null
        super.onCleared()
    }

    class Factory(private val app: KiranaApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrdersViewModel(app.container.orderRepository) as T
        }
    }
}
