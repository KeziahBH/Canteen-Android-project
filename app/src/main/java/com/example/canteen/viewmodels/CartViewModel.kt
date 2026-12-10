package com.example.canteen.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.canteen.models.Cart
import com.example.canteen.respositories.CartRepository
import com.example.canteen.utilities.showLog
import com.example.canteen.utilities.showToast
import kotlinx.coroutines.launch

class CartViewModel : ViewModel() {

    private val cartRepository = CartRepository()
    val cartListLiveData: LiveData<List<Cart>> get() = cartRepository.cartListLiveData

    private val _cartFeedback = MutableLiveData<Pair<Boolean, String>?>()
    val cartFeedback: LiveData<Pair<Boolean, String>?> get() = _cartFeedback

    fun clearFeedback() {
        _cartFeedback.value = null
    }

    fun getAllCarts(userId: String) {
        cartRepository.getAllCarts(userId)
    }

    fun clearLocalCart() {
        cartRepository.setLocalCarts(emptyList())
    }

    fun deleteCart(cart: Cart) {
        viewModelScope.launch {
            try {
                val info = cartRepository.deleteCart(cart.userId, cart.goodsId)
                if (info?.code == 0) {
                    removeCartLocally(cart)
                    "Delete successful".showLog()
                } else {
                    (info?.msg ?: "Delete failed!").showToast()
                }
            } catch (e: Exception) {
                (e.message ?: "Delete failed").showToast()
            }
        }
    }

    private fun removeCartLocally(cart: Cart) {
        val current = cartListLiveData.value?.toMutableList() ?: mutableListOf()
        current.removeAll { it.goodsId == cart.goodsId && it.userId == cart.userId }
        cartRepository.setLocalCarts(current)
    }

    fun insertCart(cart: Cart, showDefaultToast: Boolean = true) {
        viewModelScope.launch {
            try {
                val info = cartRepository.insertCart(cart)
                if (info?.code == 0) {
                    val msg = info.data ?: info.msg.ifBlank { "Added to cart" }
                    _cartFeedback.value = true to msg
                    if (showDefaultToast) msg.showToast()
                } else {
                    val err = info?.msg ?: "Failed to add to cart"
                    _cartFeedback.value = false to err
                    if (showDefaultToast) err.showToast()
                }
            } catch (e: Exception) {
                val err = e.message ?: "Network error"
                _cartFeedback.value = false to err
                if (showDefaultToast) err.showToast()
            }
        }
    }

    fun updateCart(cart: Cart) {
        viewModelScope.launch {
            try {
                val info = cartRepository.updateCart(cart)
                if (info?.code == 0) {
                    if (cart.num <= 0) {
                        removeCartLocally(cart)
                    } else {
                        val updated = cartListLiveData.value?.map {
                            if (it.goodsId == cart.goodsId) it.copy(num = cart.num) else it
                        } ?: emptyList()
                        cartRepository.setLocalCarts(updated)
                    }
                } else {
                    (info?.msg ?: "Could not update cart").showToast()
                    // Re-sync from backend if stock limit was hit
                    cartRepository.getAllCarts(cart.userId)
                }
            } catch (e: Exception) {
                (e.message ?: "Update failed").showToast()
            }
        }
    }
}
