package com.example.todoapp.adapters
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.todoapp.R
import com.example.todoapp.entities.Attachment

class AttachmentAdapter(private val attachments: List<Attachment>) :
    RecyclerView.Adapter<AttachmentAdapter.AttachmentViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttachmentViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_attachment, parent, false)
        return AttachmentViewHolder(view)
    }

    override fun onBindViewHolder(holder: AttachmentViewHolder, position: Int) {
        val attachment = attachments[position]
        holder.bind(attachment)
    }

    override fun getItemCount(): Int {
        return attachments.size
    }

    class AttachmentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val attachmentIcon: ImageView = itemView.findViewById(R.id.attachment_icon)
        private val attachmentName: TextView = itemView.findViewById(R.id.attachment_name)

        fun bind(attachment: Attachment) {
            attachmentName.text = attachment.name
            when (attachment.type) {
                "image" -> attachmentIcon.setImageResource(R.drawable.ic_image)
                "file" -> attachmentIcon.setImageResource(R.drawable.ic_file)
                else -> attachmentIcon.setImageResource(R.drawable.ic_file)
            }
        }
    }
}
