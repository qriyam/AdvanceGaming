package com.advancegaming.admin.ui.users

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.advancegaming.admin.databinding.FragmentUsersBinding
import com.advancegaming.admin.repository.UserData
import com.advancegaming.admin.viewmodel.AdminViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class UsersFragment : Fragment() {

    private var _binding: FragmentUsersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private lateinit var adapter: UsersAdapter
    private var allUsers: List<UserData> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupSearch()
        observeViewModel()
        viewModel.loadUsers()

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadUsers()
        }
    }

    private fun setupRecyclerView() {
        adapter = UsersAdapter(
            onBanClick = { user ->
                val action = if (user.isBanned) "আনব্যান" else "ব্যান"
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("নিশ্চিত করুন")
                    .setMessage("${user.name} কে $action করবেন?")
                    .setPositiveButton("হ্যাঁ") { _, _ ->
                        viewModel.banUser(user.uid, !user.isBanned)
                    }
                    .setNegativeButton("না", null)
                    .show()
            },
            onModeratorClick = { user ->
                if (user.isModerator) {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("নিশ্চিত করুন")
                        .setMessage("${user.name} কে মডারেটর থেকে সরাবেন?")
                        .setPositiveButton("হ্যাঁ") { _, _ ->
                            viewModel.setModerator(user.uid, false, emptyList())
                        }
                        .setNegativeButton("না", null)
                        .show()
                } else {
                    val permissionLabels = arrayOf("ইউজার ম্যানেজমেন্ট", "ম্যাচ ম্যানেজমেন্ট", "নোটিফিকেশন পাঠানো")
                    val permissionKeys = arrayOf("users", "matches", "notifications")
                    val checked = booleanArrayOf(false, true, true) // matches and notifications enabled by default
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("${user.name} এর মডারেটর পার্মিশন")
                        .setMultiChoiceItems(permissionLabels, checked) { _, which, isChecked ->
                            checked[which] = isChecked
                        }
                        .setPositiveButton("মডারেটর বানান") { _, _ ->
                            val selectedPerms = permissionKeys.filterIndexed { i, _ -> checked[i] }
                            viewModel.setModerator(user.uid, true, selectedPerms)
                        }
                        .setNegativeButton("বাতিল", null)
                        .show()
                }
            }
        )
        binding.rvUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUsers.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterUsers(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterUsers(query: String) {
        val filtered = if (query.isEmpty()) allUsers
        else allUsers.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.email.contains(query, ignoreCase = true)
        }
        adapter.submitList(filtered)
        binding.tvUserCount.text = "মোট: ${filtered.size} জন"
    }

    private fun observeViewModel() {
        viewModel.usersLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.users.observe(viewLifecycleOwner) { users ->
            allUsers = users
            filterUsers(binding.etSearch.text.toString())
        }

        viewModel.userActionResult.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearUserActionResult()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
