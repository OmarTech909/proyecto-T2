package com.yourcompany.guimax.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.yourcompany.guimax.R
import com.yourcompany.guimax.data.model.TourismItem
import com.yourcompany.guimax.databinding.ItemGuideHomeBinding

class GuideHomeAdapter(
    private var guides: List<TourismItem>,
    private val onGuideClick: (TourismItem) -> Unit
) : RecyclerView.Adapter<GuideHomeAdapter.ViewHolder>() {

    fun updateData(newGuides: List<TourismItem>) {
        guides = newGuides
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGuideHomeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(guides[position])
    }

    override fun getItemCount() = guides.size

    inner class ViewHolder(private val binding: ItemGuideHomeBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(guide: TourismItem) {
            binding.tvGuideName.text = guide.nombre.split(" ").firstOrNull() ?: guide.nombre
            binding.tvGuideRating.text = "⭐ ${guide.rating ?: 0.0}"

            Glide.with(binding.root.context)
                .load(guide.imagen)
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .centerCrop()
                .into(binding.ivGuideAvatar)

            // Simplificación: mostrar como disponible (verde) siempre por ahora
            binding.vStatus.setBackgroundResource(R.drawable.circle_green)

            binding.root.setOnClickListener { onGuideClick(guide) }
        }
    }
}
