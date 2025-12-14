package com.example.chatapplication.features.common.adapters

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.chatapplication.R
import com.example.chatapplication.databinding.ItemUserSelectionBinding
import com.example.chatapplication.features.common.models.User
import com.example.chatapplication.utils.AvatarHelper

class UserSelectionAdapter(
    private val users: List<User>,
    private val selectedUsers: MutableSet<String>
) : RecyclerView.Adapter<UserSelectionAdapter.UserSelectionViewHolder>() {

    inner class UserSelectionViewHolder(private val binding: ItemUserSelectionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User) {
            binding.tvUserName.text = user.name

            if (user.profileImageUrl.isNotEmpty()) {
                try {
                    // Decode base64 string to bitmap
                    val decodedBytes = Base64.decode(user.profileImageUrl, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                    Glide.with(binding.root.context)
                        .load(bitmap)
                        .circleCrop()
                        .placeholder(R.mipmap.ic_launcher)
                        .into(binding.ivProfileImage)
                } catch (e: Exception) {
                    // If decoding fails, show initials avatar
                    val initialsAvatar = AvatarHelper.generateInitialsAvatar(user.name, 200)
                    binding.ivProfileImage.setImageBitmap(initialsAvatar)
                }
            } else {
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(user.name, 200)
                binding.ivProfileImage.setImageBitmap(initialsAvatar)
            }

            binding.checkBox.isChecked = selectedUsers.contains(user.uid)

            binding.root.setOnClickListener {
                binding.checkBox.isChecked = !binding.checkBox.isChecked
                if (binding.checkBox.isChecked) {
                    selectedUsers.add(user.uid)
                } else {
                    selectedUsers.remove(user.uid)
                }
            }

            binding.checkBox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedUsers.add(user.uid)
                } else {
                    selectedUsers.remove(user.uid)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserSelectionViewHolder {
        val binding = ItemUserSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserSelectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserSelectionViewHolder, position: Int) {
        holder.bind(users[position])
    }

    override fun getItemCount(): Int = users.size
}
