package com.example.canteen.network

import com.example.canteen.models.MessQueueResponse
import com.example.canteen.models.Order
import com.example.canteen.responses.BaseResponse
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.*

interface OrderApiService {
    @GET("order")
    fun getAllOrderByUserId(@Query("userid") userId: String): Call<BaseResponse<List<Order>>>

    @GET("order/queue")
    suspend fun getMessQueue(): Response<BaseResponse<MessQueueResponse>>

    @POST("order")
    suspend fun insertOrder(@Body order: Order): Response<BaseResponse<String>>

    @PUT("order/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: Int,
        @Query("status") status: Int
    ): Response<BaseResponse<String>>

    @DELETE("order/{id}")
    suspend fun deleteOrder(@Path("id") id: Int): Response<BaseResponse<String>>
}
