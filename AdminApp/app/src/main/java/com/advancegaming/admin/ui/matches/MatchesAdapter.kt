package com.advancegaming.admin.ui.matches

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.advancegaming.admin.databinding.ItemMatchBinding
import com.advancegaming.admin.repository.MatchData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MatchesAdapter(
    private val onEditClick: (MatchData) -> Unit,
    private val onDeleteClick: (MatchData) -> Unit,
    private val onSetWinnerClick: (MatchData) -> Unit,
    private val onStatusChange: (MatchData, String) -> Unit
) : ListAdapter<MatchData, MatchesAdapter.MatchViewHolder>(MatchDiffCallback()) {

    inner class MatchViewHolder(private val binding: ItemMatchBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(match: MatchData) {
            binding.tvMatchTitle.text = match.title
            binding.tvGameType.text = match.gameType
            binding.tvEntryFee.text = "এন্ট্রি: ৳${match.entryFee}"
            binding.tvPrizePool.text = "প্রাইজ: ৳${match.prizePool}"
            binding.tvPlayers.text = "খেলোয়াড়: ${match.currentPlayers}/${match.maxPlayers}"

            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            binding.tvScheduledTime.text = sdf.format(Date(match.scheduledTime))

            val statusColor = when (match.status) {
                "ongoing" -> android.graphics.Color.parseColor("#4CAF50")
                "completed" -> android.graphics.Color.parseColor("#9E9E9E")
                else -> android.graphics.Color.parseColor("#E53935")
            }
            binding.tvStatus.text = when (match.status) {
                "ongoing" -> "চলছে"
                "completed" -> "শেষ"
                else -> "আসছে"
            }
            binding.tvStatus.setTextColor(statusColor)

            if (match.winnerName.isNotEmpty()) {
                binding.tvWinner.text = "বিজয়ী: ${match.winnerName}"
                binding.tvWinner.visibility = android.view.View.VISIBLE
            } else {
                binding.tvWinner.visibility = android.view.View.GONE
            }

            binding.btnEdit.setOnClickListener { onEditClick(match) }
            binding.btnDelete.setOnClickListener { onDeleteClick(match) }
            binding.btnSetWinner.setOnClickListener { onSetWinnerClick(match) }
            binding.btnSetWinner.visibility = if (match.status != "completed") android.view.View.VISIBLE else android.view.View.GONE

            binding.btnToggleStatus.text = when (match.status) {
                "upcoming" -> "শুরু করুন"
                "ongoing" -> "শেষ করুন"
                else -> "শেষ"
            }
            binding.btnToggleStatus.isEnabled = match.status != "completed"
            binding.btnToggleStatus.setOnClickListener {
                val newStatus = if (match.status == "upcoming") "ongoing" else "completed"
                onStatusChange(match, newStatus)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val binding = ItemMatchBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MatchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class MatchDiffCallback : DiffUtil.ItemCallback<MatchData>() {
        override fun areItemsTheSame(oldItem: MatchData, newItem: MatchData) = oldItem.matchId == newItem.matchId
        override fun areContentsTheSame(oldItem: MatchData, newItem: MatchData) = oldItem == newItem
    }
}
