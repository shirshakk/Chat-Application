package com.example.chatapplication.features.chat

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
import com.example.chatapplication.databinding.ActivityChatBinding
import com.example.chatapplication.utils.AvatarHelper
import com.example.chatapplication.utils.CameraHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.io.File
import java.util.UUID

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private val messagesList = mutableListOf<Message>()
    private lateinit var messagesAdapter: MessagesAdapter
    private lateinit var receiverId: String
    private lateinit var currentUserId: String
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
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid ?: return

        receiverId = intent.getStringExtra("userId") ?: return
        val userName = intent.getStringExtra("userName") ?: "User"
        val userImage = intent.getStringExtra("userImage") ?: ""

        binding.tvUserName.text = userName
        if (userImage.isNotEmpty()) {
            try {
                // Decode base64 string to bitmap
                val decodedBytes = Base64.decode(userImage, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                Glide.with(this)
                    .load(bitmap)
                    .circleCrop()
                    .placeholder(R.mipmap.ic_launcher)
                    .into(binding.ivUserImage)
            } catch (e: Exception) {
                // If decoding fails, show initials avatar
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(userName, 200)
                binding.ivUserImage.setImageBitmap(initialsAvatar)
            }
        } else {
            val initialsAvatar = AvatarHelper.generateInitialsAvatar(userName, 200)
            binding.ivUserImage.setImageBitmap(initialsAvatar)
        }

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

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

    private fun setupRecyclerView() {
        messagesAdapter = MessagesAdapter(messagesList)
        binding.rvMessages.apply {
            layoutManager = LinearLayoutManager(this@ChatActivity).apply {
                stackFromEnd = true
            }
            adapter = messagesAdapter
        }
    }

    private fun loadMessages() {
        firestore.collection("chats")
            .document(getChatId())
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                messagesList.clear()
                snapshot?.documents?.forEach { document ->
                    val message = document.toObject(Message::class.java)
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
        val message = Message(
            messageId = messageId,
            senderId = currentUserId,
            receiverId = receiverId,
            message = messageText,
            timestamp = System.currentTimeMillis(),
            imageUrl = imageData,
            isRead = false
        )

        val chatId = getChatId()
        firestore.collection("chats")
            .document(chatId)
            .collection("messages")
            .document(messageId)
            .set(message)
            .addOnSuccessListener {
                binding.etMessage.text?.clear()
                pendingImageBase64 = null
            }
    }

    private fun getChatId(): String {
        return if (currentUserId < receiverId) {
            "${currentUserId}_${receiverId}"
        } else {
            "${receiverId}_${currentUserId}"
        }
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
