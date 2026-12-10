package com.example.canteen.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.canteen.models.MessQueueResponse
import com.example.canteen.models.Order
import com.example.canteen.respositories.OrderRepository
import com.example.canteen.utilities.showLog
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.launch

class OrderViewModel : ViewModel() {

    private val orderRepository = OrderRepository()
    val orderListLiveData: LiveData<List<Order>> get() = orderRepository.orderListLiveData
    val messQueueLiveData: LiveData<MessQueueResponse?> get() = orderRepository.messQueueLiveData

    var isEmptyCarts by mutableStateOf(false)
    var isPlacingOrder by mutableStateOf(false)
    var placedOrderToken by mutableStateOf<String?>(null)
    var orderErrorMessage by mutableStateOf<String?>(null)

    fun clearPlacedOrderState() {
        placedOrderToken = null
        orderErrorMessage = null
    }

    fun getAllOrders(userId: String) {
        orderRepository.getAllOrderByUserId(userId)
    }

    fun getMessQueue() {
        viewModelScope.launch {
            try {
                val resp = orderRepository.getMessQueue()
                if (resp?.code == 0) {
                    orderRepository.postMessQueue(resp.data)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun insertOrder(order: Order, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            isPlacingOrder = true
            orderErrorMessage = null
            try {
                val info = orderRepository.insertOrder(order)
                if (info?.code == 0) {
                    isEmptyCarts = true
                    val token = info.data ?: "MQ-NEW"
                    placedOrderToken = token
                    getMessQueue()
                    onSuccess(token)
                } else {
                    val err = info?.msg ?: "Failed to place order"
                    orderErrorMessage = err
                    err.showToast()
                }
            } catch (e: Exception) {
                val err = e.message ?: "Network error while placing order"
                orderErrorMessage = err
                err.showToast()
            } finally {
                isPlacingOrder = false
            }
        }
    }

    fun updateOrderStatus(orderId: Int, status: Int, userId: String? = null) {
        viewModelScope.launch {
            try {
                val info = orderRepository.updateOrderStatus(orderId, status)
                if (info?.code == 0) {
                    (info.data ?: "Updated").showToast()
                    getMessQueue()
                    if (!userId.isNullOrBlank()) {
                        getAllOrders(userId)
                    }
                } else {
                    (info?.msg ?: "Status update failed").showToast()
                }
            } catch (e: Exception) {
                (e.message ?: "Error updating status").showToast()
            }
        }
    }

    fun deleteOrder(order: Order) {
        viewModelScope.launch {
            try {
                val info = orderRepository.deleteOrder(order.id!!)
                if (info?.code == 0) {
                    orderRepository.removeOrder(order)
                    getMessQueue()
                    "Delete successful".showLog()
                } else {
                    (info?.msg ?: "Delete failed!").showToast()
                }
            } catch (e: Exception) {
                (e.message ?: "Delete failed").showToast()
            }
        }
    }
}
