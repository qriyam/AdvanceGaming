package com.advancegaming.admin.ui.users

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.advancegaming.admin.databinding.ItemUserBinding
import com.advancegaming.admin.repository.UserData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UsersAdapter(
    private val onBanClick: (UserData) -> Unit,
    private val onModeratorClick: (UserData) -> Unit
) : ListAdapter<UserData, UsersAdapter.UserViewHolder>(UserDiffCallback()) {

    inner class UserViewHolder(private val binding: ItemUserBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: UserData) {
            binding.tvUserName.text = user.name.ifEmpty { "No Name" }
            binding.tvUserEmail.text = user.email
            binding.tvUserBalance.text = "৳${String.format("%.2f", user.balance)}"
            binding.tvUserMatches.text = "ম্যাচ: ${user.totalMatches} | জয়: ${user.wins}"

            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvJoinDate.text = "যোগদান: ${sdf.format(Date(user.createdAt))}"

            // Status chips
            binding.chipBanned.visibility = if (user.isBanned) android.view.View.VISIBLE else android.view.View.GONE
            binding.chipModerator.visibility = if (user.isModerator) android.view.View.VISIBLE else android.view.View.GONE

            // Ban button
            binding.btnBan.text = if (user.isBanned) "আনব্যান" else "ব্যান"
            binding.btnBan.setOnClickListener { onBanClick(user) }

            // Moderator button
            binding.btnModerator.text = if (user.isModerator) "মড সরাও" else "মড বানাও"
            binding.btnModerator.setOnClickListener { onModeratorClick(user) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class UserDiffCallback : DiffUtil.ItemCallback<UserData>() {
        override fun areItemsTheSame(oldItem: UserData, newItem: UserData) = oldItem.uid == newItem.uid
        override fun areContentsTheSame(oldItem: UserData, newItem: UserData) = oldItem == newItem
    }
}
