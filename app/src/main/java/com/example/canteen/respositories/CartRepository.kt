package com.example.canteen.respositories

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.canteen.models.Cart
import com.example.canteen.network.ApiClient
import com.example.canteen.network.CartApiService
import com.example.canteen.responses.BaseResponse
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CartRepository {

    private val cartApiService = ApiClient.getRetrofit()?.create(CartApiService::class.java)!!
    private val _cartListLiveData = MutableLiveData<List<Cart>>()
    val cartListLiveData: LiveData<List<Cart>> get() = _cartListLiveData

    fun getAllCarts(userId: String): MutableLiveData<List<Cart>> {
        cartApiService.getAllCarts(userId).enqueue(object : Callback<BaseResponse<List<Cart>>> {
            override fun onResponse(
                call: Call<BaseResponse<List<Cart>>>,
                response: Response<BaseResponse<List<Cart>>>
            ) {
                _cartListLiveData.value = if (response.isSuccessful) {
                    response.body()?.data ?: emptyList()
                } else {
                    emptyList()
                }
            }

            override fun onFailure(call: Call<BaseResponse<List<Cart>>>, t: Throwable) {
                t.message?.showToast()
                _cartListLiveData.value = emptyList()
            }
        })
        return _cartListLiveData
    }

    fun setLocalCarts(carts: List<Cart>) {
        _cartListLiveData.value = carts
    }

    suspend fun insertCart(cart: Cart): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = cartApiService.insertCart(cart)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    suspend fun updateCart(cart: Cart): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = cartApiService.updateCart(cart)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }

    suspend fun deleteCart(userId: String, goodsId: String): BaseResponse<String>? {
        return withContext(Dispatchers.IO) {
            val result = cartApiService.deleteCart(userId, goodsId)
            if (result.isSuccessful) {
                result.body()
            } else {
                val errorMessage = "Error ${result.code()}: ${result.message()}"
                throw Exception(errorMessage)
            }
        }
    }
}
