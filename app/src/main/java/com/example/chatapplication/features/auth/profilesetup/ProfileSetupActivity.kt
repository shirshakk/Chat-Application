package com.example.chatapplication.features.auth.profilesetup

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
import com.example.chatapplication.features.main.MainActivity
import com.example.chatapplication.databinding.ActivityProfileSetupBinding
import com.example.chatapplication.features.common.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream

class ProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSetupBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var selectedImageUri: Uri? = null

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            Glide.with(this)
                .load(selectedImageUri)
                .centerCrop()
                .into(binding.ivProfileImage)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val name = intent.getStringExtra("name") ?: ""
        binding.etName.setText(name)

        binding.fabEditImage.setOnClickListener {
            pickImage()
        }

        binding.btnSaveProfile.setOnClickListener {
            val userName = binding.etName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()

            if (validateInputs(userName, phone)) {
                saveProfile(userName, phone)
            }
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        imagePickerLauncher.launch(intent)
    }

    private fun validateInputs(name: String, phone: String): Boolean {
        if (name.isEmpty()) {
            binding.tilName.error = "Name is required"
            return false
        }
        binding.tilName.error = null

        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            return false
        }
        if (phone.length < 10) {
            binding.tilPhone.error = "Please enter a valid phone number"
            return false
        }
        binding.tilPhone.error = null

        return true
    }

    private fun saveProfile(name: String, phone: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSaveProfile.isEnabled = false

        val uid = auth.currentUser?.uid ?: return
        val email = auth.currentUser?.email ?: ""

        val base64Image = if (selectedImageUri != null) {
            convertImageToBase64(selectedImageUri!!)
        } else {
            ""
        }

        saveUserToFirestore(uid, name, email, phone, base64Image)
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

    private fun saveUserToFirestore(
        uid: String,
        name: String,
        email: String,
        phone: String,
        imageUrl: String
    ) {
        val user = User(
            uid = uid,
            name = name,
            email = email,
            phoneNumber = phone,
            profileImageUrl = imageUrl,
            status = "online",
            lastSeen = System.currentTimeMillis()
        )

        firestore.collection("users").document(uid)
            .set(user)
            .addOnSuccessListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(this, "Profile saved successfully!", Toast.LENGTH_SHORT).show()
                navigateToMain()
            }
            .addOnFailureListener { exception ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(
                    this,
                    "Failed to save profile: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
