package com.example.canteen.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.canteen.models.Order
import com.example.canteen.responses.BaseResponse
import com.example.canteen.respositories.OrderRepository
import com.example.canteen.utilities.showLog
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class OrderViewModel : ViewModel() {

    private val orderRepository = OrderRepository()
    val orderListLiveData: LiveData<List<Order>> get() = orderRepository.orderListLiveData
    var isEmptyCarts by mutableStateOf(false)

    fun getAllOrders(userId: String) {
        orderRepository.getAllOrderByUserId(userId)
    }

    fun insertOrder(order: Order) {
        viewModelScope.launch {
            flow {
                try {
                    val info = orderRepository.insertOrder(order)
                    emit(info)
                } catch (e: Exception) {
                    e.message?.showToast()
                }
            }.collect {
                if (it?.code == 0) {
                    isEmptyCarts = true
                    "Added successfully".showToast()
                }
            }
        }

    }

    fun deleteOrder(order: Order) {
        viewModelScope.launch {
            flow {
                try {
                    val info = orderRepository.deleteOrder(order.id!!)
                    emit(info)
                } catch (e: Exception) {
                    e.message?.showToast()
                }
            }.collect {
                if (it?.code == 0) {
                    updateUI(order)
                    "Delete successful".showLog()
                } else {
                    "Delete failed!".showToast()
                }
            }

        }
    }

    private fun updateUI(order: Order) {
        orderRepository.removeOrder(order)
    }
}
