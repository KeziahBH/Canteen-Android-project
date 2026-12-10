package com.example.canteen.models

data class OrderDetails(
    var orderid: Int = 0,
    val goodsid: String = "",
    val num: Int = 0,
    val price: Float = 0f,
    val goods: Goods? = null
)
