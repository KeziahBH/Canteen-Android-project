package com.example.canteen.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.canteen.R
import com.example.canteen.databinding.ItemContainerGoodsBinding
import com.example.canteen.listeners.GoodsListener
import com.example.canteen.models.Goods

class GoodsAdapter(
    private val goodsList: List<Goods>,
    private val goodsListener: GoodsListener
) : RecyclerView.Adapter<GoodsAdapter.GoodsViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoodsViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val itemContainerGoodsBinding = DataBindingUtil.inflate<ItemContainerGoodsBinding>(
            layoutInflater,
            R.layout.item_container_goods,
            parent,
            false
        )
        return GoodsViewHolder(itemContainerGoodsBinding)
    }

    override fun onBindViewHolder(holder: GoodsViewHolder, position: Int) {
        holder.bindGoods(goodsList[position])
    }

    override fun getItemCount(): Int = goodsList.size

    inner class GoodsViewHolder(private val binding: ItemContainerGoodsBinding) :
        RecyclerView.ViewHolder(binding.root) {
        private var addCount = 0

        fun bindGoods(goods: Goods) {
            binding.goods = goods
            val stock = goods.number.trim().toIntOrNull()
            val stall = goods.place.ifBlank { "Mess Counter" }
            val stockText = when {
                stock == null -> "Available"
                stock <= 0 -> "Out of stock"
                else -> "$stock left"
            }
            binding.textMeta.text = "$stall • $stockText"

            val inStock = stock == null || stock > 0
            updateUiState(inStock)

            binding.root.setOnClickListener { goodsListener.onGoodsClicked(goods) }
            binding.imageGoods.setOnClickListener { goodsListener.onGoodsClicked(goods) }

            binding.buttonQuickAdd.setOnClickListener {
                if (inStock) {
                    addCount++
                    updateUiState(inStock)
                    goodsListener.onAddToCartClicked(goods)
                }
            }

            binding.buttonPlus.setOnClickListener {
                if (inStock) {
                    addCount++
                    updateUiState(inStock)
                    goodsListener.onAddToCartClicked(goods)
                }
            }

            binding.buttonMinus.setOnClickListener {
                if (addCount > 0) {
                    addCount--
                    updateUiState(inStock)
                }
            }
        }

        private fun updateUiState(inStock: Boolean) {
            if (addCount > 0) {
                binding.buttonQuickAdd.visibility = View.GONE
                binding.layoutQuantity.visibility = View.VISIBLE
                binding.textCount.text = addCount.toString()
            } else {
                binding.buttonQuickAdd.visibility = View.VISIBLE
                binding.layoutQuantity.visibility = View.GONE
                binding.buttonQuickAdd.isEnabled = inStock
                binding.buttonQuickAdd.text = if (inStock) "+ Add" else "Sold Out"
                binding.buttonQuickAdd.backgroundTintList = ContextCompat.getColorStateList(
                    binding.root.context,
                    if (inStock) R.color.colorPrimary else R.color.secondary_text
                )
            }
        }
    }
}
