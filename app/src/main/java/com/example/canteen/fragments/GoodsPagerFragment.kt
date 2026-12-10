package com.example.canteen.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.canteen.R
import com.example.canteen.adapters.GoodsAdapter
import com.example.canteen.databinding.FragmentGoodsPagerBinding
import com.example.canteen.listeners.GoodsListener
import com.example.canteen.models.Cart
import com.example.canteen.models.Category
import com.example.canteen.models.Goods
import com.example.canteen.utilities.Constants
import com.example.canteen.utilities.getPreferenceManager
import com.example.canteen.utilities.showDialog
import com.example.canteen.utilities.showLogD
import com.example.canteen.utilities.showToast
import com.example.canteen.viewmodels.CartViewModel
import com.example.canteen.viewmodels.GoodsViewModel

class GoodsPagerFragment(private val category: Category) : Fragment(), GoodsListener {

    private lateinit var binding: FragmentGoodsPagerBinding
    private lateinit var goodsViewModel: GoodsViewModel
    private lateinit var cartViewModel: CartViewModel
    private lateinit var goodsAdapter: GoodsAdapter
    private var goodsList: MutableList<Goods> = ArrayList()
    private var isLoaded = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_goods_pager, container, false)
        setListeners()
        doInitialization()
        return binding.root
    }

    private fun doInitialization() {
        goodsViewModel = ViewModelProvider(this)[GoodsViewModel::class.java]
        cartViewModel = ViewModelProvider(this)[CartViewModel::class.java]
        goodsAdapter = GoodsAdapter(goodsList, this)
        binding.goodsRecycleView.apply {
            adapter = goodsAdapter
            layoutManager = StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        }
        if (!isLoaded) {
            getGoodsData()
        }
    }

    private fun setListeners() {
        with(binding.swipeRefreshLayout) {
            setColorSchemeResources(R.color.colorPrimary)
            setOnRefreshListener {
                goodsList.clear()
                goodsAdapter.notifyDataSetChanged()
                getGoodsData()
            }
        }
    }

    private fun getGoodsData() {
        binding.swipeRefreshLayout.isRefreshing = true
        goodsViewModel.getGoodsByCategoryName(categoryName = category.cname, pageSize = 50)
            .observe(viewLifecycleOwner) {
                isLoaded = true
                binding.swipeRefreshLayout.isRefreshing = false
                if (it.code == 404 || it.code == -1) {
                    requireActivity().showDialog(it.msg) {}
                }
                it?.data?.let { goodsResponse ->
                    goodsList.clear()
                    goodsList.addAll(goodsResponse.listGoods)
                    goodsAdapter.notifyDataSetChanged()
                }
            }
    }

    override fun onGoodsClicked(goods: Goods) {
        Bundle().apply {
            putParcelable("KEY_GOODS", goods)
            putString("KEY_CATEGORY", category.cname)
            findNavController().navigate(R.id.goodsDetailsFragment, this)
        }
    }

    override fun onAddToCartClicked(goods: Goods) {
        val userId = requireContext().getPreferenceManager().getString(Constants.KEY_USER_ID)
        val goodsId = goods.id
        if (userId.isNullOrBlank() || goodsId.isNullOrBlank()) {
            "Please sign in first".showToast()
            return
        }
        cartViewModel.insertCart(Cart(userId = userId, goodsId = goodsId, num = 1))
    }

    override fun onStop() {
        super.onStop()
        showLogD(category.cname + "GoodsPagerFragment:onStop")
    }
}
