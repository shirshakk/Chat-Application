package com.example.chatapplication.features.group

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.chatapplication.R
import com.example.chatapplication.databinding.ItemGroupBinding
import com.example.chatapplication.utils.AvatarHelper

class GroupsAdapter(
    private val groups: List<Group>,
    private val onGroupClick: (Group) -> Unit
) : RecyclerView.Adapter<GroupsAdapter.GroupViewHolder>() {

    inner class GroupViewHolder(private val binding: ItemGroupBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(group: Group) {
            binding.tvGroupName.text = group.groupName
            binding.tvLastMessage.text = if (group.lastMessage.isNotEmpty()) {
                group.lastMessage
            } else {
                "No messages yet"
            }

            if (group.groupImageUrl.isNotEmpty()) {
                try {
                    // Decode base64 string to bitmap
                    val decodedBytes = Base64.decode(group.groupImageUrl, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                    Glide.with(binding.root.context)
                        .load(bitmap)
                        .circleCrop()
                        .placeholder(R.mipmap.ic_launcher)
                        .into(binding.ivGroupImage)
                } catch (e: Exception) {
                    // If decoding fails, show initials avatar
                    val initialsAvatar = AvatarHelper.generateInitialsAvatar(group.groupName, 200)
                    binding.ivGroupImage.setImageBitmap(initialsAvatar)
                }
            } else {
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(group.groupName, 200)
                binding.ivGroupImage.setImageBitmap(initialsAvatar)
            }

            binding.root.setOnClickListener {
                onGroupClick(group)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemGroupBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        holder.bind(groups[position])
    }

    override fun getItemCount(): Int = groups.size
}
