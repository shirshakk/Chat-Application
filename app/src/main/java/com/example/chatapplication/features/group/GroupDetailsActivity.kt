package com.example.chatapplication.features.group

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.chatapplication.databinding.ActivityGroupDetailsBinding
import com.example.chatapplication.features.common.models.User
import com.example.chatapplication.features.group.creategroup.CreateGroupActivity
import com.example.chatapplication.features.main.MainActivity
import com.example.chatapplication.utils.AvatarHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class GroupDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupDetailsBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var groupId: String
    private lateinit var currentUserId: String
    private var adminId: String = ""
    private val membersList = mutableListOf<User>()
    private lateinit var membersAdapter: MembersAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid ?: return

        groupId = intent.getStringExtra("groupId") ?: return

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        setupRecyclerView()
        loadGroupDetails()

        binding.btnAddMembers.setOnClickListener {
            val intent = Intent(this, CreateGroupActivity::class.java)
            intent.putExtra("isAddingMembers", true)
            intent.putExtra("groupId", groupId)
            startActivity(intent)
        }

        binding.btnLeaveGroup.setOnClickListener {
            showLeaveGroupDialog()
        }

        binding.btnDeleteGroup.setOnClickListener {
            showDeleteGroupDialog()
        }
    }

    private fun setupRecyclerView() {
        membersAdapter = MembersAdapter(membersList, currentUserId, adminId) { member ->
            showRemoveMemberDialog(member)
        }
        binding.rvMembers.apply {
            layoutManager = LinearLayoutManager(this@GroupDetailsActivity)
            adapter = membersAdapter
        }
    }

    private fun loadGroupDetails() {
        binding.progressBar.visibility = View.VISIBLE

        firestore.collection("groups").document(groupId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val groupName = document.getString("groupName") ?: ""
                    val groupImageUrl = document.getString("groupImageUrl") ?: ""
                    adminId = document.getString("adminId") ?: ""
                    val memberIds = document.get("members") as? List<String> ?: emptyList()

                    binding.tvGroupName.text = groupName
                    binding.tvMembersCount.text = "${memberIds.size} members"

                    // Load group image
                    if (groupImageUrl.isNotEmpty()) {
                        try {
                            val decodedBytes = Base64.decode(groupImageUrl, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                            Glide.with(this)
                                .load(bitmap)
                                .circleCrop()
                                .into(binding.ivGroupImage)
                        } catch (e: Exception) {
                            val initialsAvatar = AvatarHelper.generateInitialsAvatar(groupName, 200)
                            binding.ivGroupImage.setImageBitmap(initialsAvatar)
                        }
                    } else {
                        val initialsAvatar = AvatarHelper.generateInitialsAvatar(groupName, 200)
                        binding.ivGroupImage.setImageBitmap(initialsAvatar)
                    }

                    // Show delete button only for admin
                    if (currentUserId == adminId) {
                        binding.btnDeleteGroup.visibility = View.VISIBLE
                    }

                    // Load members
                    loadMembers(memberIds)
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load group details", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadMembers(memberIds: List<String>) {
        membersList.clear()

        if (memberIds.isEmpty()) {
            binding.progressBar.visibility = View.GONE
            return
        }

        firestore.collection("users")
            .whereIn("uid", memberIds)
            .get()
            .addOnSuccessListener { snapshot ->
                binding.progressBar.visibility = View.GONE
                snapshot.documents.forEach { document ->
                    val user = document.toObject(User::class.java)
                    if (user != null) {
                        membersList.add(user)
                    }
                }
                membersAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load members", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showRemoveMemberDialog(member: User) {
        AlertDialog.Builder(this)
            .setTitle("Remove Member")
            .setMessage("Are you sure you want to remove ${member.name} from this group?")
            .setPositiveButton("Remove") { _, _ ->
                removeMember(member.uid)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun removeMember(memberId: String) {
        binding.progressBar.visibility = View.VISIBLE

        firestore.collection("groups").document(groupId)
            .update("members", FieldValue.arrayRemove(memberId))
            .addOnSuccessListener {
                Toast.makeText(this, "Member removed successfully", Toast.LENGTH_SHORT).show()
                loadGroupDetails()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to remove member", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showLeaveGroupDialog() {
        AlertDialog.Builder(this)
            .setTitle("Leave Group")
            .setMessage("Are you sure you want to leave this group?")
            .setPositiveButton("Leave") { _, _ ->
                leaveGroup()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun leaveGroup() {
        binding.progressBar.visibility = View.VISIBLE

        firestore.collection("groups").document(groupId)
            .update("members", FieldValue.arrayRemove(currentUserId))
            .addOnSuccessListener {
                Toast.makeText(this, "You left the group", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to leave group", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showDeleteGroupDialog() {
        AlertDialog.Builder(this)
            .setTitle("Delete Group")
            .setMessage("Are you sure you want to delete this group? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deleteGroup()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteGroup() {
        binding.progressBar.visibility = View.VISIBLE

        firestore.collection("groups").document(groupId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Group deleted successfully", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to delete group", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onResume() {
        super.onResume()
        // Reload group details when returning from add members
        loadGroupDetails()
    }
}
