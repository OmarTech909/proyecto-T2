package com.yourcompany.guimax.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yourcompany.guimax.R
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.databinding.ItemTourismListBinding

class TourismListAdapter(
    private var items: List<TourismItem>,
    private val onItemClick: (TourismItem) -> Unit
) : RecyclerView.Adapter<TourismListAdapter.ViewHolder>() {

    fun updateData(newItems: List<TourismItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTourismListBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemTourismListBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TourismItem) {
            binding.tvTitle.text = item.nombre
            binding.tvCategory.text = "${item.getCategoryEmoji()} ${item.tipo}"
            binding.tvDescription.text = item.descripcion

            Glide.with(binding.root.context)
                .load(item.imagen)
                .centerCrop()
                .into(binding.ivImage)

            binding.root.setOnClickListener { onItemClick(item) }
        }
    }
}
