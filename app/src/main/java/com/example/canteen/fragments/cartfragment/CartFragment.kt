package com.example.canteen.fragments.cartfragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.canteen.R
import com.example.canteen.components.EmptyScreen
import com.example.canteen.databinding.FragmentCartBinding
import com.example.canteen.theme.ui.CanteenM3Theme
import com.example.canteen.utilities.Constants
import com.example.canteen.utilities.getPreferenceManager
import com.example.canteen.viewmodels.CartViewModel
import com.example.canteen.viewmodels.OrderViewModel

class CartFragment : Fragment() {

    private lateinit var binding: FragmentCartBinding
    private lateinit var cartViewModel: CartViewModel
    private lateinit var orderViewModel: OrderViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        cartViewModel = ViewModelProvider(this)[CartViewModel::class.java]
        orderViewModel = ViewModelProvider(this)[OrderViewModel::class.java]

        val userId = requireActivity().getPreferenceManager().getString(Constants.KEY_USER_ID)
        if (!userId.isNullOrBlank()) {
            cartViewModel.getAllCarts(userId)
        }
        orderViewModel.getMessQueue()

        binding = DataBindingUtil.inflate<FragmentCartBinding>(
            inflater, R.layout.fragment_cart, container, false
        ).apply {
            composeView.setContent {
                val cartList by cartViewModel.cartListLiveData.observeAsState()
                val placedToken = orderViewModel.placedOrderToken

                CanteenM3Theme {
                    if (placedToken != null) {
                        AlertDialog(
                            onDismissRequest = { orderViewModel.clearPlacedOrderState() },
                            title = { Text("Order Placed in Mess Q!", fontWeight = FontWeight.Bold) },
                            text = {
                                Column {
                                    Text("Your order has been added to the live Mess Queue.")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Queue Token: $placedToken",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    orderViewModel.clearPlacedOrderState()
                                    findNavController().navigate(R.id.ordersFragment)
                                }) {
                                    Text("Track Mess Queue")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    orderViewModel.clearPlacedOrderState()
                                    findNavController().navigate(R.id.homeFragment)
                                }) {
                                    Text("Back to Menu")
                                }
                            }
                        )
                    }

                    when {
                        userId.isNullOrBlank() -> {
                            EmptyScreen("Please sign in to use your cart.")
                        }
                        cartList == null -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        cartList!!.isEmpty() || orderViewModel.isEmptyCarts -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                EmptyScreen("Your cart is empty!")
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 32.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(onClick = { findNavController().navigate(R.id.homeFragment) }) {
                                        Text("Browse Menu")
                                    }
                                    Button(onClick = { findNavController().navigate(R.id.ordersFragment) }) {
                                        Text("View Mess Q")
                                    }
                                }
                            }
                        }
                        else -> {
                            CartDetail(cartViewModel, orderViewModel, this@CartFragment)
                        }
                    }
                }
            }
        }
        setListeners()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        val userId = requireActivity().getPreferenceManager().getString(Constants.KEY_USER_ID)
        if (!userId.isNullOrBlank()) {
            orderViewModel.isEmptyCarts = false
            cartViewModel.getAllCarts(userId)
        }
        orderViewModel.getMessQueue()
    }

    private fun setListeners() {
        binding.imageBack.setOnClickListener {
            requireActivity().onBackPressed()
        }
    }
}
