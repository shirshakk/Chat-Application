package com.example.chatapplication.features.group.groupchat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.chatapplication.R
import com.example.chatapplication.databinding.ActivityGroupChatBinding
import com.example.chatapplication.features.group.GroupDetailsActivity
import com.example.chatapplication.features.group.GroupMessage
import com.example.chatapplication.utils.AvatarHelper
import com.example.chatapplication.utils.CameraHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.io.File
import java.util.UUID

class GroupChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupChatBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private val messagesList = mutableListOf<GroupMessage>()
    private lateinit var messagesAdapter: GroupMessagesAdapter
    private lateinit var groupId: String
    private lateinit var currentUserId: String
    private var currentUserName: String = ""
    private var currentPhotoFile: File? = null
    private var pendingImageBase64: String? = null

    // Gallery picker launcher
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleImageSelected(it) }
    }

    // Camera launcher
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            currentPhotoFile?.let { file ->
                val base64 = CameraHelper.convertFileToBase64(file)
                if (base64 != null) {
                    pendingImageBase64 = base64
                    sendMessage()
                } else {
                    Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Camera permission launcher
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid ?: return

        groupId = intent.getStringExtra("groupId") ?: return
        val groupName = intent.getStringExtra("groupName") ?: "Group"
        val groupImage = intent.getStringExtra("groupImage") ?: ""

        binding.tvGroupName.text = groupName
        if (groupImage.isNotEmpty()) {
            try {
                // Decode base64 string to bitmap
                val decodedBytes = Base64.decode(groupImage, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                Glide.with(this)
                    .load(bitmap)
                    .circleCrop()
                    .placeholder(R.mipmap.ic_launcher)
                    .into(binding.ivGroupImage)
            } catch (e: Exception) {
                // If decoding fails, show initials avatar
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(groupName, 200)
                binding.ivGroupImage.setImageBitmap(initialsAvatar)
            }
        } else {
            val initialsAvatar = AvatarHelper.generateInitialsAvatar(groupName, 200)
            binding.ivGroupImage.setImageBitmap(initialsAvatar)
        }

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        // Click on group name/image to open group details
        binding.tvGroupName.setOnClickListener {
            openGroupDetails()
        }

        binding.ivGroupImage.setOnClickListener {
            openGroupDetails()
        }

        loadCurrentUserName()
        setupRecyclerView()
        loadMessages()

        binding.fabSend.setOnClickListener {
            sendMessage()
        }

        binding.btnCamera.setOnClickListener {
            checkCameraPermissionAndLaunch()
        }

        binding.btnGallery.setOnClickListener {
            galleryLauncher.launch("image/*")
        }
    }

    private fun openGroupDetails() {
        val intent = Intent(this, GroupDetailsActivity::class.java)
        intent.putExtra("groupId", groupId)
        startActivity(intent)
    }

    private fun loadCurrentUserName() {
        firestore.collection("users").document(currentUserId)
            .get()
            .addOnSuccessListener { document ->
                currentUserName = document.getString("name") ?: "Unknown"
            }
    }

    private fun setupRecyclerView() {
        messagesAdapter = GroupMessagesAdapter(messagesList)
        binding.rvMessages.apply {
            layoutManager = LinearLayoutManager(this@GroupChatActivity).apply {
                stackFromEnd = true
            }
            adapter = messagesAdapter
        }
    }

    private fun loadMessages() {
        firestore.collection("groups")
            .document(groupId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                messagesList.clear()
                snapshot?.documents?.forEach { document ->
                    val message = document.toObject(GroupMessage::class.java)
                    if (message != null) {
                        messagesList.add(message)
                    }
                }
                messagesAdapter.notifyDataSetChanged()
                if (messagesList.isNotEmpty()) {
                    binding.rvMessages.scrollToPosition(messagesList.size - 1)
                }
            }
    }

    private fun sendMessage() {
        val messageText = binding.etMessage.text.toString().trim()
        val imageData = pendingImageBase64 ?: ""

        // Check if there's either text or image
        if (messageText.isEmpty() && imageData.isEmpty()) {
            return
        }

        val messageId = UUID.randomUUID().toString()
        val message = GroupMessage(
            messageId = messageId,
            groupId = groupId,
            senderId = currentUserId,
            senderName = currentUserName,
            message = messageText,
            timestamp = System.currentTimeMillis(),
            imageUrl = imageData
        )

        firestore.collection("groups")
            .document(groupId)
            .collection("messages")
            .document(messageId)
            .set(message)
            .addOnSuccessListener {
                binding.etMessage.text?.clear()
                pendingImageBase64 = null
                val lastMessageText = if (imageData.isNotEmpty() && messageText.isEmpty()) {
                    "Photo"
                } else {
                    messageText
                }
                updateGroupLastMessage(lastMessageText)
            }
    }

    private fun updateGroupLastMessage(message: String) {
        firestore.collection("groups").document(groupId)
            .update(
                mapOf(
                    "lastMessage" to message,
                    "lastMessageTime" to System.currentTimeMillis()
                )
            )
    }

    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun launchCamera() {
        try {
            currentPhotoFile = CameraHelper.createImageFile(this)
            currentPhotoFile?.let { file ->
                val photoUri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    file
                )
                cameraLauncher.launch(photoUri)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to launch camera", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun handleImageSelected(uri: Uri) {
        val base64 = CameraHelper.convertImageToBase64(this, uri)
        if (base64 != null) {
            pendingImageBase64 = base64
            sendMessage()
        } else {
            Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show()
        }
    }
}
