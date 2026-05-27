package com.yourcompany.guimax.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.yourcompany.guimax.R
import com.yourcompany.guimax.data.model.Review
import de.hdodenhof.circleimageview.CircleImageView

class ReviewAdapter(
    private var reviews: List<Review>
) : RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {

    inner class ReviewViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val ivUserAvatar: CircleImageView =
            view.findViewById(R.id.ivUserAvatar)

        val tvUserName: TextView =
            view.findViewById(R.id.tvUserName)

        val tvLocation: TextView =
            view.findViewById(R.id.tvLocation)

        val tvRating: TextView =
            view.findViewById(R.id.tvRating)

        val tvComment: TextView =
            view.findViewById(R.id.tvComment)

        val tvDate: TextView =
            view.findViewById(R.id.tvDate)

        val ivReviewImage: ImageView =
            view.findViewById(R.id.ivReviewImage)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ReviewViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_review, parent, false)

        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ReviewViewHolder,
        position: Int
    ) {

        val review = reviews[position]

        holder.tvUserName.text =
            review.userName.ifEmpty { "Usuario" }

        holder.tvLocation.text =
            review.location.ifEmpty { "Perú" }

        holder.tvRating.text =
            "⭐ ${review.rating}"

        holder.tvComment.text =
            review.comment

        holder.tvDate.text =
            review.date

        // FOTO REVIEW
        if (review.imageUrl.isNotEmpty()) {

            holder.ivReviewImage.visibility = View.VISIBLE

            Glide.with(holder.itemView.context)
                .load(review.imageUrl)
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop()
                .into(holder.ivReviewImage)

        } else {

            holder.ivReviewImage.visibility = View.GONE
        }

        // FOTO PERFIL
        Glide.with(holder.itemView.context)
            .load(review.userAvatar)
            .placeholder(R.drawable.avatar_placeholder)
            .error(R.drawable.avatar_placeholder)
            .circleCrop()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .into(holder.ivUserAvatar)
    }

    override fun getItemCount(): Int {
        return reviews.size
    }

    fun updateReviews(newReviews: List<Review>) {
        reviews = newReviews
        notifyDataSetChanged()
    }
}