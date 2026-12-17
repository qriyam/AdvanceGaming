package com.advancegaming.admin.ui.notifications

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.advancegaming.admin.databinding.ItemNotificationBinding
import com.advancegaming.admin.repository.NotificationData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationsAdapter :
    ListAdapter<NotificationData, NotificationsAdapter.NotifViewHolder>(NotifDiffCallback()) {

    inner class NotifViewHolder(private val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(notif: NotificationData) {
            binding.tvNotifTitle.text = notif.title
            binding.tvNotifBody.text = notif.body
            binding.tvTopic.text = "টপিক: ${notif.topic}"
            binding.tvSentBy.text = "পাঠিয়েছেন: ${notif.sentBy}"
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            binding.tvSentTime.text = sdf.format(Date(notif.createdAt))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotifViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class NotifDiffCallback : DiffUtil.ItemCallback<NotificationData>() {
        override fun areItemsTheSame(oldItem: NotificationData, newItem: NotificationData) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: NotificationData, newItem: NotificationData) = oldItem == newItem
    }
}
