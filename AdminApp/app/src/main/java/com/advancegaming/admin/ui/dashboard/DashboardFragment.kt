package com.advancegaming.admin.ui.dashboard

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.advancegaming.admin.R
import com.advancegaming.admin.databinding.FragmentDashboardBinding
import com.advancegaming.admin.repository.CreatorApplicationData
import com.advancegaming.admin.repository.SupportTicketData
import com.advancegaming.admin.repository.WalletTransactionData
import com.advancegaming.admin.viewmodel.AdminViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()
        loadAllData()
        viewModel.startListeningSupportTickets()

        binding.swipeRefresh.setOnRefreshListener {
            loadAllData()
        }
    }

    private fun loadAllData() {
        viewModel.loadDashboardStats()
        viewModel.loadPendingTransactions()
        viewModel.loadPendingCreatorApplications()
        viewModel.loadSupportTickets()
    }

    private fun observeViewModel() {
        viewModel.dashboardLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }

        viewModel.dashboardStats.observe(viewLifecycleOwner) { stats ->
            binding.tvTotalUsers.text = stats.totalUsers.toString()
            binding.tvActiveMatches.text = stats.activeMatches.toString()
            binding.tvRevenue.text = "৳ ${String.format(Locale.US, "%.2f", stats.totalRevenue)}"
            binding.tvPendingMatches.text = stats.pendingMatches.toString()
        }

        viewModel.pendingTransactions.observe(viewLifecycleOwner) { txList ->
            renderTransactions(txList)
        }

        viewModel.pendingCreatorApps.observe(viewLifecycleOwner) { appList ->
            renderCreatorApplications(appList)
        }

        viewModel.supportTickets.observe(viewLifecycleOwner) { ticketList ->
            renderSupportTickets(ticketList)
        }

        viewModel.txActionResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearTxActionResult()
            }
        }

        viewModel.creatorActionResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearCreatorActionResult()
            }
        }

        viewModel.supportActionResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearSupportActionResult()
            }
        }
    }

    private fun renderTransactions(list: List<WalletTransactionData>) {
        val container = binding.llPendingTransactions
        container.removeAllViews()

        if (list.isEmpty()) {
            binding.tvNoPendingTransactions.visibility = View.VISIBLE
            return
        }
        binding.tvNoPendingTransactions.visibility = View.GONE

        for (tx in list) {
            val card = MaterialCardView(requireContext()).apply {
                radius = 16f * resources.displayMetrics.density
                strokeWidth = (1f * resources.displayMetrics.density).toInt()
                setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.card_background))
                setStrokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.border_color))
                cardElevation = 2f * resources.displayMetrics.density
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = (12f * resources.displayMetrics.density).toInt()
                layoutParams = params
            }

            val inner = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                val p = (14f * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
            }

            val isDeposit = tx.type == "deposit"
            val typeTitle = if (isDeposit) "টাকা যোগ (Deposit)" else "টাকা উত্তোলন (Withdrawal)"
            val typeColor = if (isDeposit) Color.parseColor("#10B981") else Color.parseColor("#EF4444")

            val tvTitle = TextView(requireContext()).apply {
                text = "$typeTitle - ৳ ${String.format(Locale.US, "%.0f", tx.amount)}"
                setTextColor(typeColor)
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            inner.addView(tvTitle)

            val detailsText = StringBuilder()
            detailsText.append("ইউজার: ${tx.userName.ifBlank { "User" }} (${tx.userEmail})\n")
            detailsText.append("মেথড: ${tx.method} · মোবাইল: ${tx.accountNumber}\n")
            if (tx.transactionId.isNotBlank()) {
                detailsText.append("TrxID: ${tx.transactionId}\n")
            }
            detailsText.append("তারিখ: ${sdf.format(Date(tx.createdAt))}")

            val tvDetails = TextView(requireContext()).apply {
                text = detailsText.toString()
                textSize = 13f
                setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary))
                val topP = (4f * resources.displayMetrics.density).toInt()
                val bottomP = (10f * resources.displayMetrics.density).toInt()
                setPadding(0, topP, 0, bottomP)
            }
            inner.addView(tvDetails)

            // Buttons: Approve & Reject
            val btnRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val btnApprove = MaterialButton(requireContext()).apply {
                text = "অনুমোদন (Approve)"
                setBackgroundColor(Color.parseColor("#10B981"))
                setTextColor(Color.WHITE)
                cornerRadius = (10f * resources.displayMetrics.density).toInt()
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.marginEnd = (6f * resources.displayMetrics.density).toInt()
                layoutParams = lp
                setOnClickListener {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("নিশ্চিত করুন")
                        .setMessage("৳ ${tx.amount} এর এই ${if (isDeposit) "ডিপোজিট" else "উইথড্র"} অনুমোদন করবেন?")
                        .setPositiveButton("অনুমোদন করুন") { _, _ ->
                            viewModel.approveTransaction(tx)
                        }
                        .setNegativeButton("না", null)
                        .show()
                }
            }
            btnRow.addView(btnApprove)

            val btnReject = MaterialButton(requireContext()).apply {
                text = "বাতিল (Reject)"
                setBackgroundColor(Color.parseColor("#EF4444"))
                setTextColor(Color.WHITE)
                cornerRadius = (10f * resources.displayMetrics.density).toInt()
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.marginStart = (6f * resources.displayMetrics.density).toInt()
                layoutParams = lp
                setOnClickListener {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("বাতিল নিশ্চিতকরণ")
                        .setMessage("এই লেনদেনটি বাতিল করবেন?")
                        .setPositiveButton("বাতিল করুন") { _, _ ->
                            viewModel.rejectTransaction(tx)
                        }
                        .setNegativeButton("না", null)
                        .show()
                }
            }
            btnRow.addView(btnReject)

            inner.addView(btnRow)
            card.addView(inner)
            container.addView(card)
        }
    }

    private fun renderCreatorApplications(list: List<CreatorApplicationData>) {
        val container = binding.llPendingCreators
        container.removeAllViews()

        if (list.isEmpty()) {
            binding.tvNoPendingCreators.visibility = View.VISIBLE
            return
        }
        binding.tvNoPendingCreators.visibility = View.GONE

        for (app in list) {
            val card = MaterialCardView(requireContext()).apply {
                radius = 16f * resources.displayMetrics.density
                strokeWidth = (1f * resources.displayMetrics.density).toInt()
                setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.card_background))
                setStrokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.border_color))
                cardElevation = 2f * resources.displayMetrics.density
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = (12f * resources.displayMetrics.density).toInt()
                layoutParams = params
            }

            val inner = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                val p = (14f * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
            }

            val tvTitle = TextView(requireContext()).apply {
                text = "${app.userName.ifBlank { "Creator" }} - কোড: ${app.requestedCode}"
                setTextColor(Color.parseColor("#2563EB"))
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            inner.addView(tvTitle)

            val infoText = StringBuilder()
            infoText.append("ইমেইল: ${app.userEmail}\n")
            infoText.append("সাবস্ক্রাইবার: ${app.subscriberCount}\n")
            infoText.append("তারিখ: ${sdf.format(Date(app.createdAt))}")

            val tvInfo = TextView(requireContext()).apply {
                text = infoText.toString()
                textSize = 13f
                setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary))
                val topP = (4f * resources.displayMetrics.density).toInt()
                setPadding(0, topP, 0, 0)
            }
            inner.addView(tvInfo)

            if (app.channelLink.isNotBlank()) {
                val btnLink = MaterialButton(requireContext(), null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
                    text = "ইউটিউব চ্যানেল লিংক: ${app.channelLink}"
                    isAllCaps = false
                    textSize = 12f
                    setOnClickListener {
                        val uri = if (app.channelLink.startsWith("http")) Uri.parse(app.channelLink) else Uri.parse("https://${app.channelLink}")
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                }
                inner.addView(btnLink)
            }

            val btnRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                val topP = (8f * resources.displayMetrics.density).toInt()
                setPadding(0, topP, 0, 0)
            }

            val btnApprove = MaterialButton(requireContext()).apply {
                text = "অনুমোদন"
                setBackgroundColor(Color.parseColor("#2563EB"))
                setTextColor(Color.WHITE)
                cornerRadius = (10f * resources.displayMetrics.density).toInt()
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.marginEnd = (6f * resources.displayMetrics.density).toInt()
                layoutParams = lp
                setOnClickListener {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("ক্রিয়েটর অনুমোদন")
                        .setMessage("${app.userName} কে '${app.requestedCode}' কোড সহ ক্রিয়েটর পার্টনার বানাবেন?")
                        .setPositiveButton("অনুমোদন করুন") { _, _ ->
                            viewModel.approveCreatorApplication(app)
                        }
                        .setNegativeButton("না", null)
                        .show()
                }
            }
            btnRow.addView(btnApprove)

            val btnReject = MaterialButton(requireContext()).apply {
                text = "বাতিল"
                setBackgroundColor(Color.parseColor("#EF4444"))
                setTextColor(Color.WHITE)
                cornerRadius = (10f * resources.displayMetrics.density).toInt()
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.5f)
                lp.marginStart = (6f * resources.displayMetrics.density).toInt()
                layoutParams = lp
                setOnClickListener {
                    viewModel.rejectCreatorApplication(app.id)
                }
            }
            btnRow.addView(btnReject)

            inner.addView(btnRow)
            card.addView(inner)
            container.addView(card)
        }
    }

    private fun renderSupportTickets(list: List<SupportTicketData>) {
        val container = binding.llSupportTickets
        container.removeAllViews()

        if (list.isEmpty()) {
            binding.tvNoSupportTickets.visibility = View.VISIBLE
            return
        }
        binding.tvNoSupportTickets.visibility = View.GONE

        for (ticket in list) {
            val card = MaterialCardView(requireContext()).apply {
                radius = 16f * resources.displayMetrics.density
                strokeWidth = (1f * resources.displayMetrics.density).toInt()
                setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.card_background))
                setStrokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.border_color))
                cardElevation = 2f * resources.displayMetrics.density
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = (12f * resources.displayMetrics.density).toInt()
                layoutParams = params
            }

            val inner = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                val p = (14f * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
            }

            val tvCategory = TextView(requireContext()).apply {
                text = "ক্যাটাগরি: ${ticket.category}"
                setTextColor(Color.parseColor("#2563EB"))
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            inner.addView(tvCategory)

            val tvUser = TextView(requireContext()).apply {
                text = "ইউজার: ${ticket.userName} (${ticket.userEmail})" + (if (ticket.freeFireUid.isNotBlank()) " · FF UID: ${ticket.freeFireUid}" else "")
                textSize = 12f
                setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
            inner.addView(tvUser)

            val tvMessage = TextView(requireContext()).apply {
                text = ticket.message
                textSize = 14f
                setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_primary))
                val topP = (6f * resources.displayMetrics.density).toInt()
                val bottomP = (8f * resources.displayMetrics.density).toInt()
                setPadding(0, topP, 0, bottomP)
            }
            inner.addView(tvMessage)

            val tvDate = TextView(requireContext()).apply {
                text = "তারিখ: ${sdf.format(Date(ticket.createdAt))}"
                textSize = 11f
                setTextColor(Color.parseColor("#94A3B8"))
            }
            inner.addView(tvDate)

            // If admin already replied, show reply bubble
            if (ticket.adminReply.isNotBlank()) {
                val replyBox = MaterialCardView(requireContext()).apply {
                    radius = 10f * resources.displayMetrics.density
                    strokeWidth = 0
                    setCardBackgroundColor(Color.parseColor("#EFF6FF"))
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.topMargin = (8f * resources.displayMetrics.density).toInt()
                    lp.bottomMargin = (4f * resources.displayMetrics.density).toInt()
                    layoutParams = lp
                }
                val replyInner = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    val p = (10f * resources.displayMetrics.density).toInt()
                    setPadding(p, p, p, p)
                }
                val tvReplyTitle = TextView(requireContext()).apply {
                    text = "আপনার প্রেরিত রিপ্লাই:"
                    setTextColor(Color.parseColor("#2563EB"))
                    textSize = 12f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                }
                replyInner.addView(tvReplyTitle)

                val tvReplyBody = TextView(requireContext()).apply {
                    text = ticket.adminReply
                    textSize = 13f
                    setTextColor(Color.parseColor("#0F172A"))
                    setPadding(0, (2f * resources.displayMetrics.density).toInt(), 0, 0)
                }
                replyInner.addView(tvReplyBody)

                if (ticket.repliedAt > 0L) {
                    val tvReplyTime = TextView(requireContext()).apply {
                        text = "সময়: ${sdf.format(Date(ticket.repliedAt))}"
                        textSize = 10f
                        setTextColor(Color.parseColor("#64748B"))
                        setPadding(0, (2f * resources.displayMetrics.density).toInt(), 0, 0)
                    }
                    replyInner.addView(tvReplyTime)
                }

                replyBox.addView(replyInner)
                inner.addView(replyBox)
            }

            // শুধুমাত্র 'সমাধান হয়েছে' বাটন (চ্যাট করার কোনো অপশন নেই)
            val btnResolve = MaterialButton(requireContext()).apply {
                text = "সমাধান হয়েছে"
                setBackgroundColor(Color.parseColor("#10B981"))
                setTextColor(Color.WHITE)
                cornerRadius = (10f * resources.displayMetrics.density).toInt()
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.topMargin = (10f * resources.displayMetrics.density).toInt()
                layoutParams = lp
                setOnClickListener {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("সমাধান নিশ্চিতকরণ")
                        .setMessage("এই সাপোর্ট সমস্যাটি 'সমাধান হয়েছে' হিসেবে চিহ্নিত করবেন? ইউজারের কাছে সমাধান সংক্রান্ত নোটিফিকেশন পৌঁছে যাবে।")
                        .setPositiveButton("সমাধান হয়েছে") { _, _ ->
                            viewModel.resolveSupportTicket(ticket)
                        }
                        .setNegativeButton("না", null)
                        .show()
                }
            }
            inner.addView(btnResolve)

            card.addView(inner)
            container.addView(card)
        }
    }

    private fun showReplyDialog(ticket: SupportTicketData) {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext())
        val replyBinding = com.advancegaming.admin.databinding.DialogReplySupportBinding.inflate(layoutInflater)
        dialog.setContentView(replyBinding.root)

        replyBinding.tvReplyUserInfo.text = "ইউজার: ${ticket.userName.ifBlank { "User" }} (${ticket.userEmail})" +
                (if (ticket.freeFireUid.isNotBlank()) " · FF UID: ${ticket.freeFireUid}" else "")
        replyBinding.tvOriginalMessage.text = ticket.message

        if (ticket.adminReply.isNotBlank()) {
            replyBinding.etAdminReply.setText(ticket.adminReply)
        }

        replyBinding.btnCancelReply.setOnClickListener { dialog.dismiss() }

        replyBinding.btnSendReply.setOnClickListener {
            val replyText = replyBinding.etAdminReply.text?.toString()?.trim() ?: ""
            if (replyText.isBlank()) {
                replyBinding.tilAdminReply.error = "রিপ্লাই মেসেজ লিখুন"
                return@setOnClickListener
            }
            replyBinding.tilAdminReply.error = null
            viewModel.replyToSupportTicket(ticket, replyText)
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        viewModel.stopListeningSupportTickets()
        super.onDestroyView()
        _binding = null
    }
}
