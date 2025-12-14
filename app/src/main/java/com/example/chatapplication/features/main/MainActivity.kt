package com.example.chatapplication.features.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chatapplication.R
import com.example.chatapplication.features.chat.ChatActivity
import com.example.chatapplication.features.group.creategroup.CreateGroupActivity
import com.example.chatapplication.features.auth.login.LoginActivity
import com.example.chatapplication.features.profile.ProfileActivity
import com.example.chatapplication.features.group.GroupsAdapter
import com.example.chatapplication.databinding.ActivityMainBinding
import com.example.chatapplication.features.group.Group
import com.example.chatapplication.features.common.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private val usersList = mutableListOf<User>()
    private val groupsList = mutableListOf<Group>()
    private val filteredUsersList = mutableListOf<User>()
    private val filteredGroupsList = mutableListOf<Group>()
    private lateinit var usersAdapter: UsersAdapter
    private lateinit var groupsAdapter: GroupsAdapter
    private var currentView = "chats" // "chats", "groups", or "profile"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupRecyclerViews()
        setupBottomNavigation()
        setupSearchView()
        loadUsers()
        loadGroups()
        updateUserStatus("online")

        binding.fabCreateGroup.setOnClickListener {
            startActivity(Intent(this, CreateGroupActivity::class.java))
        }

        // Set default selection
        binding.bottomNavigation.selectedItemId = R.id.nav_chats
    }

    private fun setupRecyclerViews() {
        usersAdapter = UsersAdapter(filteredUsersList) { user ->
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("userId", user.uid)
            intent.putExtra("userName", user.name)
            intent.putExtra("userImage", user.profileImageUrl)
            startActivity(intent)
        }

        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = usersAdapter
        }

        groupsAdapter = GroupsAdapter(filteredGroupsList) { group ->
            val intent = Intent(this, com.example.chatapplication.features.group.groupchat.GroupChatActivity::class.java)
            intent.putExtra("groupId", group.groupId)
            intent.putExtra("groupName", group.groupName)
            intent.putExtra("groupImage", group.groupImageUrl)
            startActivity(intent)
        }

        binding.rvGroups.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = groupsAdapter
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_chats -> {
                    currentView = "chats"
                    showChatsView()
                    true
                }
                R.id.nav_groups -> {
                    currentView = "groups"
                    showGroupsView()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    false // Don't select this item as we're navigating away
                }
                else -> false
            }
        }
    }

    private fun setupSearchView() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterLists(newText ?: "")
                return true
            }
        })
    }

    private fun showChatsView() {
        binding.rvUsers.visibility = View.VISIBLE
        binding.rvGroups.visibility = View.GONE
        binding.fabCreateGroup.visibility = View.GONE
        binding.searchView.queryHint = "Search users..."
        filterLists(binding.searchView.query.toString())
    }

    private fun showGroupsView() {
        binding.rvUsers.visibility = View.GONE
        binding.rvGroups.visibility = View.VISIBLE
        binding.fabCreateGroup.visibility = View.VISIBLE
        binding.searchView.queryHint = "Search groups..."
        filterLists(binding.searchView.query.toString())
    }

    private fun filterLists(query: String) {
        val searchQuery = query.lowercase(Locale.getDefault())

        if (currentView == "chats") {
            filteredUsersList.clear()
            if (searchQuery.isEmpty()) {
                filteredUsersList.addAll(usersList)
            } else {
                filteredUsersList.addAll(
                    usersList.filter {
                        it.name.lowercase(Locale.getDefault()).contains(searchQuery) ||
                                it.email.lowercase(Locale.getDefault()).contains(searchQuery)
                    }
                )
            }
            usersAdapter.notifyDataSetChanged()
        } else if (currentView == "groups") {
            filteredGroupsList.clear()
            if (searchQuery.isEmpty()) {
                filteredGroupsList.addAll(groupsList)
            } else {
                filteredGroupsList.addAll(
                    groupsList.filter {
                        it.groupName.lowercase(Locale.getDefault()).contains(searchQuery)
                    }
                )
            }
            groupsAdapter.notifyDataSetChanged()
        }
    }

    private fun loadUsers() {
        binding.progressBar.visibility = View.VISIBLE
        val currentUserId = auth.currentUser?.uid

        firestore.collection("users")
            .addSnapshotListener { snapshot, error ->
                binding.progressBar.visibility = View.GONE
                if (error != null) {
                    return@addSnapshotListener
                }

                usersList.clear()
                snapshot?.documents?.forEach { document ->
                    val user = document.toObject(User::class.java)
                    if (user != null && user.uid != currentUserId) {
                        usersList.add(user)
                    }
                }
                filterLists(binding.searchView.query.toString())
            }
    }

    private fun loadGroups() {
        val currentUserId = auth.currentUser?.uid ?: return

        firestore.collection("groups")
            .whereArrayContains("members", currentUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                groupsList.clear()
                snapshot?.documents?.forEach { document ->
                    val group = document.toObject(Group::class.java)
                    if (group != null) {
                        groupsList.add(group)
                    }
                }
                filterLists(binding.searchView.query.toString())
            }
    }

    private fun updateUserStatus(status: String) {
        val userId = auth.currentUser?.uid ?: return
        firestore.collection("users").document(userId)
            .update(
                mapOf(
                    "status" to status,
                    "lastSeen" to System.currentTimeMillis()
                )
            )
    }

    override fun onResume() {
        super.onResume()
        updateUserStatus("online")
        // Reset bottom navigation to current view when returning from ProfileActivity
        when (currentView) {
            "chats" -> binding.bottomNavigation.selectedItemId = R.id.nav_chats
            "groups" -> binding.bottomNavigation.selectedItemId = R.id.nav_groups
        }
    }

    override fun onPause() {
        super.onPause()
        updateUserStatus("offline")
    }
}
