package com.advancegaming.admin.ui.matches

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.advancegaming.admin.databinding.FragmentMatchesBinding
import com.advancegaming.admin.databinding.DialogSetWinnerBinding
import com.advancegaming.admin.repository.MatchData
import com.advancegaming.admin.viewmodel.AdminViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.advancegaming.admin.databinding.BottomSheetCreateMatchBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MatchesFragment : Fragment() {

    private var _binding: FragmentMatchesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private lateinit var adapter: MatchesAdapter
    private var selectedStartTime: Long = System.currentTimeMillis() + (3600 * 1000)
    private var selectedEndTime: Long = System.currentTimeMillis() + (7200 * 1000)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
        viewModel.loadMatches()

        binding.swipeRefresh.setOnRefreshListener { viewModel.loadMatches() }
        binding.fabCreateMatch.setOnClickListener { showCreateMatchBottomSheet(null) }
    }

    private fun setupRecyclerView() {
        adapter = MatchesAdapter(
            onEditClick = { match -> showCreateMatchBottomSheet(match) },
            onDeleteClick = { match ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("ম্যাচ বাতিল ও ডিলেট")
                    .setMessage("\"${match.title}\" বাতিল করবেন? প্লেয়ারদের প্রদত্ত এন্ট্রি ফি থাকলে স্বয়ংক্রিয়ভাবে রিফান্ড হয়ে যাবে।")
                    .setPositiveButton("হ্যাঁ, রিফান্ড ও মুছুন") { _, _ -> viewModel.cancelAndRefundMatch(match) }
                    .setNegativeButton("না", null)
                    .show()
            },
            onSetWinnerClick = { match -> showSetWinnerDialog(match) },
            onStatusChange = { match, newStatus ->
                viewModel.updateMatch(match.matchId, mapOf("status" to newStatus))
            }
        )
        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter
    }

    private fun showCreateMatchBottomSheet(existingMatch: MatchData?) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetCreateMatchBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val gameTypes = arrayOf("PUBG Mobile", "Free Fire", "COD Mobile", "BGMI", "Valorant")
        val gameAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, gameTypes)
        sheetBinding.actvGameType.setAdapter(gameAdapter)

        selectedStartTime = existingMatch?.scheduledTime ?: (System.currentTimeMillis() + 3600000L)
        selectedEndTime = existingMatch?.endTime?.takeIf { it > 0 } ?: (selectedStartTime + 3600000L)

        existingMatch?.let {
            sheetBinding.etMatchTitle.setText(it.title)
            sheetBinding.actvGameType.setText(it.gameType, false)
            sheetBinding.etEntryFee.setText(it.entryFee.toString())
            sheetBinding.etPrizePool.setText(it.prizePool.toString())
            sheetBinding.etMaxPlayers.setText(it.maxPlayers.toString())
            sheetBinding.etRoomId.setText(it.roomId)
            sheetBinding.etRoomPassword.setText(it.roomPassword)
        }
        updateDateTimeDisplays(sheetBinding)

        sheetBinding.btnPickStartTime.setOnClickListener {
            pickDateTime(true, sheetBinding)
        }

        sheetBinding.btnPickEndTime.setOnClickListener {
            pickDateTime(false, sheetBinding)
        }

        sheetBinding.btnSave.setOnClickListener {
            val title = sheetBinding.etMatchTitle.text.toString().trim()
            val gameType = sheetBinding.actvGameType.text.toString().trim()
            val entryFee = sheetBinding.etEntryFee.text.toString().toDoubleOrNull() ?: 0.0
            val prizePool = sheetBinding.etPrizePool.text.toString().toDoubleOrNull() ?: 0.0
            val maxPlayers = sheetBinding.etMaxPlayers.text.toString().toIntOrNull() ?: 0
            val roomId = sheetBinding.etRoomId.text.toString().trim()
            val roomPassword = sheetBinding.etRoomPassword.text.toString().trim()

            if (title.isEmpty() || gameType.isEmpty()) {
                Toast.makeText(requireContext(), "শিরোনাম ও গেম টাইপ দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (existingMatch != null) {
                val isNewRoom = roomId.isNotBlank() && (existingMatch.roomId.isBlank() || existingMatch.roomId != roomId)
                viewModel.updateMatch(
                    existingMatch.matchId,
                    mapOf(
                        "title" to title,
                        "gameType" to gameType,
                        "entryFee" to entryFee,
                        "prizePool" to prizePool,
                        "maxPlayers" to maxPlayers,
                        "scheduledTime" to selectedStartTime,
                        "endTime" to selectedEndTime,
                        "roomId" to roomId,
                        "roomPassword" to roomPassword
                    )
                )
                if (isNewRoom) {
                    viewModel.sendNotification(
                        title = "কাস্টম রুম আইডি ও পাসওয়ার্ড প্রকাশ!",
                        body = "$title ম্যাচের রুম আইডি: $roomId এবং পাসওয়ার্ড: $roomPassword। দ্রুত গেমে প্রবেশ করুন!",
                        topic = "users"
                    )
                }
            } else {
                viewModel.createMatch(
                    MatchData(
                        title = title,
                        gameType = gameType,
                        entryFee = entryFee,
                        prizePool = prizePool,
                        maxPlayers = maxPlayers,
                        scheduledTime = selectedStartTime,
                        endTime = selectedEndTime,
                        roomId = roomId,
                        roomPassword = roomPassword
                    )
                )
            }
            dialog.dismiss()
        }

        sheetBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun pickDateTime(isStart: Boolean, sheetBinding: BottomSheetCreateMatchBinding) {
        val initialTime = if (isStart) selectedStartTime else selectedEndTime
        val cal = Calendar.getInstance().apply { timeInMillis = initialTime }

        DatePickerDialog(requireContext(), { _, year, month, day ->
            TimePickerDialog(requireContext(), { _, hour, minute ->
                cal.set(year, month, day, hour, minute, 0)
                if (isStart) {
                    selectedStartTime = cal.timeInMillis
                    if (selectedEndTime <= selectedStartTime) {
                        selectedEndTime = selectedStartTime + 3600000L
                    }
                } else {
                    selectedEndTime = cal.timeInMillis
                }
                updateDateTimeDisplays(sheetBinding)
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun updateDateTimeDisplays(sheetBinding: BottomSheetCreateMatchBinding) {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        sheetBinding.tvStartTime.text = sdf.format(Date(selectedStartTime))
        sheetBinding.tvEndTime.text = sdf.format(Date(selectedEndTime))
    }

    private fun showSetWinnerDialog(match: MatchData) {
        val dialog = MaterialAlertDialogBuilder(requireContext()).create()
        val winnerBinding = DialogSetWinnerBinding.inflate(layoutInflater)
        dialog.setView(winnerBinding.root)

        winnerBinding.tvMatchInfo.text = "ম্যাচ: ${match.title} · প্রাইজ: ৳${match.prizePool}"

        val participantList = mutableListOf<com.advancegaming.admin.repository.ParticipantItem>()
        viewModel.fetchMatchParticipants(match.matchId) { participants ->
            participantList.clear()
            participantList.addAll(participants)

            if (isAdded) {
                val names = participants.map {
                    val uidText = if (it.inGameUid.isNotBlank()) " (UID: ${it.inGameUid})" else ""
                    "${it.name}$uidText"
                }
                val pAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, names)
                winnerBinding.actvWinnerSelect.setAdapter(pAdapter)

                if (participants.isNotEmpty()) {
                    winnerBinding.actvWinnerSelect.setText(names[0], false)
                    winnerBinding.etWinnerUid.setText(participants[0].inGameUid.ifBlank { participants[0].userId })
                    winnerBinding.etWinnerName.setText(participants[0].name)
                }
            }
        }

        winnerBinding.actvWinnerSelect.setOnItemClickListener { _, _, position, _ ->
            if (position in participantList.indices) {
                val p = participantList[position]
                winnerBinding.etWinnerUid.setText(p.inGameUid.ifBlank { p.userId })
                winnerBinding.etWinnerName.setText(p.name)
            }
        }

        winnerBinding.btnConfirmWinner.setOnClickListener {
            val uid = winnerBinding.etWinnerUid.text.toString().trim()
            val name = winnerBinding.etWinnerName.text.toString().trim().ifBlank { uid }
            if (uid.isEmpty()) {
                Toast.makeText(requireContext(), "বিজয়ীর নাম বা UID দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.setMatchWinner(match.matchId, uid, name)
            dialog.dismiss()
        }

        winnerBinding.btnCancelWinner.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun observeViewModel() {
        viewModel.matchesLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.matches.observe(viewLifecycleOwner) { matches ->
            adapter.submitList(matches)
            binding.tvMatchCount.text = "মোট: ${matches.size}টি ম্যাচ"
        }

        viewModel.matchActionResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearMatchActionResult()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
