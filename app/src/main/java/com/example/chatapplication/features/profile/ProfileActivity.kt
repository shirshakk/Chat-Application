package com.example.chatapplication.features.profile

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
import com.bumptech.glide.Glide
import com.example.chatapplication.databinding.ActivityProfileBinding
import com.example.chatapplication.features.auth.login.LoginActivity
import com.example.chatapplication.utils.AvatarHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var selectedImageUri: Uri? = null
    private var currentProfileImage: String = ""

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            Glide.with(this)
                .load(selectedImageUri)
                .circleCrop()
                .into(binding.ivProfileImage)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        loadUserProfile()

        binding.fabEditImage.setOnClickListener {
            pickImage()
        }

        binding.btnSave.setOnClickListener {
            saveProfile()
        }

        binding.btnLogout.setOnClickListener {
            logout()
        }
    }

    private fun loadUserProfile() {
        binding.progressBar.visibility = View.VISIBLE
        val userId = auth.currentUser?.uid ?: return

        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                binding.progressBar.visibility = View.GONE
                if (document.exists()) {
                    val name = document.getString("name") ?: ""
                    val email = document.getString("email") ?: ""
                    val phone = document.getString("phoneNumber") ?: ""
                    currentProfileImage = document.getString("profileImageUrl") ?: ""

                    binding.etName.setText(name)
                    binding.etEmail.setText(email)
                    binding.etPhone.setText(phone)

                    if (currentProfileImage.isNotEmpty()) {
                        try {
                            val decodedBytes = Base64.decode(currentProfileImage, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                            Glide.with(this)
                                .load(bitmap)
                                .circleCrop()
                                .into(binding.ivProfileImage)
                        } catch (e: Exception) {
                            // If decoding fails, show initials avatar
                            val initialsAvatar = AvatarHelper.generateInitialsAvatar(name, 200)
                            binding.ivProfileImage.setImageBitmap(initialsAvatar)
                        }
                    } else {
                        // No profile image, show initials avatar
                        val initialsAvatar = AvatarHelper.generateInitialsAvatar(name, 200)
                        binding.ivProfileImage.setImageBitmap(initialsAvatar)
                    }
                }
            }
            .addOnFailureListener { exception ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(
                    this,
                    "Failed to load profile: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        imagePickerLauncher.launch(intent)
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        if (name.isEmpty()) {
            binding.tilName.error = "Name is required"
            return
        }
        binding.tilName.error = null

        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            return
        }
        binding.tilPhone.error = null

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSave.isEnabled = false

        val userId = auth.currentUser?.uid ?: return
        val profileImage = if (selectedImageUri != null) {
            convertImageToBase64(selectedImageUri!!)
        } else {
            currentProfileImage
        }

        val updates = hashMapOf<String, Any>(
            "name" to name,
            "phoneNumber" to phone,
            "profileImageUrl" to profileImage
        )

        firestore.collection("users").document(userId)
            .update(updates)
            .addOnSuccessListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSave.isEnabled = true
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { exception ->
                binding.progressBar.visibility = View.GONE
                binding.btnSave.isEnabled = true
                Toast.makeText(
                    this,
                    "Failed to update profile: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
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

    private fun logout() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            firestore.collection("users").document(userId)
                .update("status", "offline")
                .addOnCompleteListener {
                    auth.signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
        }
    }
}
