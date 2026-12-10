package com.example.canteen.respositories

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.canteen.models.MessQueueResponse
import com.example.canteen.models.Order
import com.example.canteen.network.ApiClient
import com.example.canteen.network.OrderApiService
import com.example.canteen.responses.BaseResponse
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OrderRepository {

    private val orderApiService = ApiClient.getRetrofit()?.create(OrderApiService::class.java)!!

    private val _orderListLiveData = MutableLiveData<List<Order>>()
    val orderListLiveData: LiveData<List<Order>> get() = _orderListLiveData

    private val _messQueueLiveData = MutableLiveData<MessQueueResponse?>()
    val messQueueLiveData: LiveData<MessQueueResponse?> get() = _messQueueLiveData

    fun getAllOrderByUserId(userId: String): MutableLiveData<List<Order>> {
        orderApiService.getAllOrderByUserId(userId = userId)
            .enqueue(object : Callback<BaseResponse<List<Order>>> {
                override fun onResponse(
                    call: Call<BaseResponse<List<Order>>>,
                    response: Response<BaseResponse<List<Order>>>
                ) {
                    _orderListLiveData.value = if (response.isSuccessful) {
                        response.body()?.data ?: emptyList()
                    } else {
                        emptyList()
                    }
                }

                override fun onFailure(call: Call<BaseResponse<List<Order>>>, t: Throwable) {
                    t.message?.showToast()
                    _orderListLiveData.value = emptyList()
                }
            })
        return _orderListLiveData
    }

    suspend fun getMessQueue(): BaseResponse<MessQueueResponse>? {
        return withContext(Dispatchers.IO) {
            val result = orderApiService.getMessQueue()
            if (result.isSuccessful) {
                result.body()
            } else {
                null
            }
        }
    }

    fun postMessQueue(queue: MessQueueResponse?) {
        _messQueueLiveData.value = queue
    }

    suspend fun insertOrder(order: Order): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = orderApiService.insertOrder(order)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    suspend fun updateOrderStatus(orderId: Int, status: Int): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = orderApiService.updateOrderStatus(orderId, status)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    suspend fun deleteOrder(orderId: Int): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = orderApiService.deleteOrder(orderId)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    fun removeOrder(order: Order) {
        val orders = _orderListLiveData.value?.toMutableList()
        orders?.remove(order)
        _orderListLiveData.value = orders ?: emptyList()
    }
}
