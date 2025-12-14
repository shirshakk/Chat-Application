package com.example.chatapplication.features.group.creategroup

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.chatapplication.features.common.adapters.UserSelectionAdapter
import com.example.chatapplication.databinding.ActivityCreateGroupBinding
import com.example.chatapplication.features.group.Group
import com.example.chatapplication.features.common.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.util.UUID

class CreateGroupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateGroupBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private val usersList = mutableListOf<User>()
    private val selectedUsers = mutableSetOf<String>()
    private lateinit var userSelectionAdapter: UserSelectionAdapter
    private var selectedImageUri: Uri? = null
    private var isAddingMembers = false
    private var groupId: String? = null
    private val existingMemberIds = mutableSetOf<String>()

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            Glide.with(this)
                .load(selectedImageUri)
                .centerCrop()
                .into(binding.ivGroupImage)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Check if adding members to existing group
        isAddingMembers = intent.getBooleanExtra("isAddingMembers", false)
        groupId = intent.getStringExtra("groupId")

        if (isAddingMembers) {
            binding.toolbar.title = "Add Members"
            binding.btnCreateGroup.text = "Add Members"
            binding.fabEditImage.visibility = View.GONE
            binding.tilGroupName.visibility = View.GONE
            loadExistingMembers()
        }

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        setupRecyclerView()
        loadUsers()

        binding.fabEditImage.setOnClickListener {
            pickImage()
        }

        binding.btnCreateGroup.setOnClickListener {
            if (isAddingMembers) {
                addMembersToGroup()
            } else {
                createGroup()
            }
        }
    }

    private fun loadExistingMembers() {
        groupId?.let { gId ->
            firestore.collection("groups").document(gId)
                .get()
                .addOnSuccessListener { document ->
                    val memberIds = document.get("members") as? List<String> ?: emptyList()
                    existingMemberIds.addAll(memberIds)
                }
        }
    }

    private fun setupRecyclerView() {
        userSelectionAdapter = UserSelectionAdapter(usersList, selectedUsers)
        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(this@CreateGroupActivity)
            adapter = userSelectionAdapter
        }
    }

    private fun loadUsers() {
        val currentUserId = auth.currentUser?.uid

        firestore.collection("users")
            .get()
            .addOnSuccessListener { snapshot ->
                usersList.clear()
                snapshot.documents.forEach { document ->
                    val user = document.toObject(User::class.java)
                    if (user != null && user.uid != currentUserId) {
                        // If adding members, exclude existing members
                        if (isAddingMembers && existingMemberIds.contains(user.uid)) {
                            return@forEach
                        }
                        usersList.add(user)
                    }
                }
                userSelectionAdapter.notifyDataSetChanged()
            }
    }

    private fun addMembersToGroup() {
        if (selectedUsers.isEmpty()) {
            Toast.makeText(this, "Please select at least one member", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnCreateGroup.isEnabled = false

        groupId?.let { gId ->
            firestore.collection("groups").document(gId)
                .update("members", com.google.firebase.firestore.FieldValue.arrayUnion(*selectedUsers.toTypedArray()))
                .addOnSuccessListener {
                    Toast.makeText(this, "Members added successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { exception ->
                    binding.progressBar.visibility = View.GONE
                    binding.btnCreateGroup.isEnabled = true
                    Toast.makeText(
                        this,
                        "Failed to add members: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        imagePickerLauncher.launch(intent)
    }

    private fun createGroup() {
        val groupName = binding.etGroupName.text.toString().trim()

        if (groupName.isEmpty()) {
            binding.tilGroupName.error = "Group name is required"
            return
        }
        binding.tilGroupName.error = null

        if (selectedUsers.isEmpty()) {
            Toast.makeText(this, "Please select at least one member", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnCreateGroup.isEnabled = false

        val currentUserId = auth.currentUser?.uid ?: return
        val members = selectedUsers.toMutableList()
        members.add(currentUserId)

        val base64Image = if (selectedImageUri != null) {
            convertImageToBase64(selectedImageUri!!)
        } else {
            ""
        }

        createGroupInFirestore(groupName, members, currentUserId, base64Image)
    }

    private fun convertImageToBase64(imageUri: Uri): String {
        return try {
            val inputStream = contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)

            // Compress and resize image to reduce size
            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 400, 400, true)

            val byteArrayOutputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, byteArrayOutputStream)
            val byteArray = byteArrayOutputStream.toByteArray()

            Base64.encodeToString(byteArray, Base64.DEFAULT)
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to process image: ${e.message}", Toast.LENGTH_SHORT).show()
            ""
        }
    }

    private fun createGroupInFirestore(
        groupName: String,
        members: List<String>,
        adminId: String,
        imageUrl: String
    ) {
        val groupId = UUID.randomUUID().toString()
        val group = Group(
            groupId = groupId,
            groupName = groupName,
            groupImageUrl = imageUrl,
            adminId = adminId,
            members = members,
            createdAt = System.currentTimeMillis(),
            lastMessage = "",
            lastMessageTime = 0
        )

        firestore.collection("groups").document(groupId)
            .set(group)
            .addOnSuccessListener {
                binding.progressBar.visibility = View.GONE
                binding.btnCreateGroup.isEnabled = true
                Toast.makeText(this, "Group created successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { exception ->
                binding.progressBar.visibility = View.GONE
                binding.btnCreateGroup.isEnabled = true
                Toast.makeText(
                    this,
                    "Failed to create group: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
