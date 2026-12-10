package com.example.canteen.fragments.orderfragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.canteen.R
import com.example.canteen.components.EmptyScreen
import com.example.canteen.databinding.FragmentOrdersBinding
import com.example.canteen.utilities.Constants
import com.example.canteen.utilities.getPreferenceManager
import com.example.canteen.utilities.isAuthorized
import com.example.canteen.viewmodels.OrderViewModel
import com.example.composetutorialsample.ui.theme.CanteenTheme
import kotlinx.coroutines.delay

class OrdersFragment : Fragment() {

    private lateinit var orderViewModel: OrderViewModel
    private lateinit var binding: FragmentOrdersBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        orderViewModel = ViewModelProvider(this)[OrderViewModel::class.java]
        val userId = requireActivity().getPreferenceManager().getString(Constants.KEY_USER_ID)
        val isStaff = requireContext().isAuthorized()

        if (!userId.isNullOrBlank()) {
            orderViewModel.getAllOrders(userId = userId)
        }
        orderViewModel.getMessQueue()

        binding = DataBindingUtil.inflate<FragmentOrdersBinding>(
            inflater,
            R.layout.fragment_orders,
            container,
            false
        ).apply {
            composeView.setContent {
                val orderList by orderViewModel.orderListLiveData.observeAsState()
                val messQueue by orderViewModel.messQueueLiveData.observeAsState()

                // Auto-refresh live Mess Queue every 10 seconds while screen is active
                LaunchedEffect(userId) {
                    while (true) {
                        delay(10_000L)
                        orderViewModel.getMessQueue()
                        if (!userId.isNullOrBlank()) {
                            orderViewModel.getAllOrders(userId)
                        }
                    }
                }

                CanteenTheme {
                    when {
                        orderList == null && messQueue == null -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        else -> {
                            val myOrders = orderList ?: emptyList()
                            if (myOrders.isEmpty() && (messQueue?.activeQueue?.isEmpty() != false)) {
                                EmptyScreen(text = "No orders in the Mess Queue yet!")
                            } else {
                                OrderDetail(
                                    orderViewModel = orderViewModel,
                                    orderList = myOrders,
                                    messQueue = messQueue,
                                    currentUserId = userId,
                                    isStaff = isStaff,
                                    onRefresh = {
                                        orderViewModel.getMessQueue()
                                        if (!userId.isNullOrBlank()) {
                                            orderViewModel.getAllOrders(userId)
                                        }
                                    }
                                )
                            }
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
            orderViewModel.getAllOrders(userId)
        }
        orderViewModel.getMessQueue()
    }

    private fun setListeners() {
        binding.imageBack.setOnClickListener {
            requireActivity().onBackPressed()
        }
    }
}
