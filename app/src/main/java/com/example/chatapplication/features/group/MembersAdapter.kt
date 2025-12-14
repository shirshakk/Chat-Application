package com.example.chatapplication.features.group

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.chatapplication.databinding.ItemMemberBinding
import com.example.chatapplication.features.common.models.User
import com.example.chatapplication.utils.AvatarHelper

class MembersAdapter(
    private val members: List<User>,
    private val currentUserId: String,
    private val adminId: String,
    private val onRemoveMember: (User) -> Unit
) : RecyclerView.Adapter<MembersAdapter.MemberViewHolder>() {

    inner class MemberViewHolder(private val binding: ItemMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(member: User) {
            binding.tvMemberName.text = member.name

            // Show role
            when {
                member.uid == adminId -> binding.tvMemberRole.text = "Admin"
                else -> binding.tvMemberRole.text = "Member"
            }

            // Load profile image
            if (member.profileImageUrl.isNotEmpty()) {
                try {
                    val decodedBytes = Base64.decode(member.profileImageUrl, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                    Glide.with(binding.root.context)
                        .load(bitmap)
                        .circleCrop()
                        .into(binding.ivMemberImage)
                } catch (e: Exception) {
                    val initialsAvatar = AvatarHelper.generateInitialsAvatar(member.name, 200)
                    binding.ivMemberImage.setImageBitmap(initialsAvatar)
                }
            } else {
                val initialsAvatar = AvatarHelper.generateInitialsAvatar(member.name, 200)
                binding.ivMemberImage.setImageBitmap(initialsAvatar)
            }

            // Show remove button only if current user is admin and member is not admin
            if (currentUserId == adminId && member.uid != adminId) {
                binding.btnRemoveMember.visibility = View.VISIBLE
                binding.btnRemoveMember.setOnClickListener {
                    onRemoveMember(member)
                }
            } else {
                binding.btnRemoveMember.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(members[position])
    }

    override fun getItemCount(): Int = members.size
}
