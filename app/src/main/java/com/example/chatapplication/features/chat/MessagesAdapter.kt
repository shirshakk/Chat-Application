package com.example.chatapplication.features.chat

import android.app.Dialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapplication.databinding.ItemMessageReceivedBinding
import com.example.chatapplication.databinding.ItemMessageSentBinding
import com.example.chatapplication.utils.CameraHelper
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessagesAdapter(private val messages: List<Message>) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
    }

    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    inner class SentMessageViewHolder(private val binding: ItemMessageSentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(message: Message) {
            binding.tvMessage.text = message.message
            binding.tvTimestamp.text = formatTimestamp(message.timestamp)

            // Handle image display
            if (message.imageUrl.isNotEmpty()) {
                binding.cvImageContainer.visibility = View.VISIBLE
                val bitmap = CameraHelper.decodeBase64ToBitmap(message.imageUrl)
                binding.ivMessageImage.setImageBitmap(bitmap)

                // Click to view full image
                binding.ivMessageImage.setOnClickListener {
                    showFullImage(message.imageUrl)
                }
            } else {
                binding.cvImageContainer.visibility = View.GONE
            }

            // Hide message text if it's empty
            if (message.message.isEmpty()) {
                binding.tvMessage.visibility = View.GONE
            } else {
                binding.tvMessage.visibility = View.VISIBLE
            }
        }

        private fun showFullImage(base64Image: String) {
            val bitmap = CameraHelper.decodeBase64ToBitmap(base64Image) ?: return

            val dialog = Dialog(itemView.context)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(android.widget.ImageView(itemView.context).apply {
                setImageBitmap(bitmap)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                setOnClickListener { dialog.dismiss() }
            })
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialog.window?.setBackgroundDrawableResource(android.R.color.black)
            dialog.show()
        }
    }

    inner class ReceivedMessageViewHolder(private val binding: ItemMessageReceivedBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(message: Message) {
            binding.tvMessage.text = message.message
            binding.tvTimestamp.text = formatTimestamp(message.timestamp)

            // Handle image display
            if (message.imageUrl.isNotEmpty()) {
                binding.cvImageContainer.visibility = View.VISIBLE
                val bitmap = CameraHelper.decodeBase64ToBitmap(message.imageUrl)
                binding.ivMessageImage.setImageBitmap(bitmap)

                // Click to view full image
                binding.ivMessageImage.setOnClickListener {
                    showFullImage(message.imageUrl)
                }
            } else {
                binding.cvImageContainer.visibility = View.GONE
            }

            // Hide message text if it's empty
            if (message.message.isEmpty()) {
                binding.tvMessage.visibility = View.GONE
            } else {
                binding.tvMessage.visibility = View.VISIBLE
            }
        }

        private fun showFullImage(base64Image: String) {
            val bitmap = CameraHelper.decodeBase64ToBitmap(base64Image) ?: return

            val dialog = Dialog(itemView.context)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(android.widget.ImageView(itemView.context).apply {
                setImageBitmap(bitmap)
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                setOnClickListener { dialog.dismiss() }
            })
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialog.window?.setBackgroundDrawableResource(android.R.color.black)
            dialog.show()
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (messages[position].senderId == currentUserId) {
            VIEW_TYPE_SENT
        } else {
            VIEW_TYPE_RECEIVED
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_SENT) {
            val binding = ItemMessageSentBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            SentMessageViewHolder(binding)
        } else {
            val binding = ItemMessageReceivedBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            ReceivedMessageViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is SentMessageViewHolder -> holder.bind(messages[position])
            is ReceivedMessageViewHolder -> holder.bind(messages[position])
        }
    }

    override fun getItemCount(): Int = messages.size

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}
