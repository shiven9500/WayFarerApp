package com.wayfarer.app.ui.bookings

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.wayfarer.app.R

import com.wayfarer.app.data.models.Booking
import com.wayfarer.app.databinding.ItemBookingBinding

class BookingAdapter(private val onItemClick: (Booking) -> Unit) : ListAdapter<Booking, BookingAdapter.BookingViewHolder>(DIFF) {

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Booking>() {
            override fun areItemsTheSame(a: Booking, b: Booking) = a.id == b.id
            override fun areContentsTheSame(a: Booking, b: Booking) = a == b
        }
    }

    inner class BookingViewHolder(private val binding: ItemBookingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            binding.tvTourName.text = booking.tour?.name ?: "Tour"
            binding.tvPrice.text = "Paid: $${booking.price.toInt()}"
            binding.tvDate.text = "Booked: ${booking.createdAt.take(10)}"
            binding.tvStatus.text = if (booking.paid) "Confirmed ✓" else "Pending"

            // All tour images are full URLs from TourDataSource
            val cover = booking.tour?.imageCover ?: ""
            if (cover.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(cover)
                    .placeholder(R.drawable.bg_tour_placeholder)
                    .centerCrop()
                    .into(binding.ivTourThumb)
            }
            
            binding.root.setOnClickListener {
                onItemClick(booking)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookingViewHolder {
        val binding = ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BookingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BookingViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
