package com.example.chatapplication.features.main

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.chatapplication.R
import com.example.chatapplication.databinding.ItemUserBinding
import com.example.chatapplication.features.common.models.User
import com.example.chatapplication.utils.AvatarHelper

class UsersAdapter(
    private val users: List<User>,
    private val onUserClick: (User) -> Unit
) : RecyclerView.Adapter<UsersAdapter.UserViewHolder>() {

    inner class UserViewHolder(private val binding: ItemUserBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User) {
            binding.tvUserName.text = user.name

            if (user.status == "online") {
                binding.tvUserStatus.text = "Online"
                binding.vOnlineIndicator.visibility = View.VISIBLE
            } else {
                binding.tvUserStatus.text = "Offline"
                binding.vOnlineIndicator.visibility = View.GONE
            }

            if (user.profileImageUrl.isNotEmpty()) {
                try {
                    // Decode base64 string to bitmap
                    val decodedBytes = Base64.decode(user.profileImageUrl, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                    Glide.with(binding.root.context)
                        .load(bitmap)
                        .circleCrop()
                        .into(binding.ivProfileImage)
                } catch (e: Exception) {
                    // If decoding fails, show initials avatar
                    val initialsAvatar = AvatarHelper.generateInitialsAvatar(user.name, 200)
                    binding.ivProfileImage.setImageBitmap(initialsAvatar)
                }
            } else {
                // Show initials avatar when no profile image
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(user.name, 200)
                binding.ivProfileImage.setImageBitmap(initialsAvatar)
            }

            binding.root.setOnClickListener {
                onUserClick(user)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(users[position])
    }

    override fun getItemCount(): Int = users.size
}
