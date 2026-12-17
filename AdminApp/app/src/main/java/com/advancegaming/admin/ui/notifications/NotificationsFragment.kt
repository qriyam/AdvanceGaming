package com.advancegaming.admin.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.advancegaming.admin.databinding.FragmentNotificationsBinding
import com.advancegaming.admin.viewmodel.AdminViewModel

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private lateinit var adapter: NotificationsAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
        viewModel.loadNotifications()

        binding.btnSendNotification.setOnClickListener {
            val title = binding.etNotifTitle.text.toString().trim()
            val body = binding.etNotifBody.text.toString().trim()
            val topic = binding.etTopic.text.toString().trim().ifEmpty { "users" }

            if (title.isEmpty()) {
                binding.tilNotifTitle.error = "শিরোনাম দিন"
                return@setOnClickListener
            }
            if (body.isEmpty()) {
                binding.tilNotifBody.error = "বার্তা দিন"
                return@setOnClickListener
            }
            binding.tilNotifTitle.error = null
            binding.tilNotifBody.error = null
            viewModel.sendNotification(title, body, topic)
        }
    }

    private fun setupRecyclerView() {
        adapter = NotificationsAdapter()
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.notifLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnSendNotification.isEnabled = !loading
            binding.btnSendNotification.text = if (loading) "পাঠানো হচ্ছে..." else "নোটিফিকেশন পাঠান"
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.notifications.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.tvHistoryLabel.text = "ইতিহাস (${list.size})"
        }

        viewModel.notifResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                if (msg.contains("পাঠানো")) {
                    binding.etNotifTitle.setText("")
                    binding.etNotifBody.setText("")
                    binding.etTopic.setText("")
                }
                viewModel.clearNotifResult()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
