package com.example.canteen.models

data class Order(
    val id: Int? = null,
    val userid: String? = null,
    val cdate: String? = null,
    val status: Int? = null,
    val address: String,
    val phone: String,
    val expressid: String? = null,
    val queueNumber: Int? = null,
    val orderType: String? = "Mess Queue Pickup",
    val totalAmount: Float? = null,
    val detailsList: List<OrderDetails>? = null
)
