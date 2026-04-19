package com.example.todoapp.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.todoapp.R
import com.example.todoapp.entities.Task

class TaskAdapter(
    private val context: Context,
    private val onTaskClickListener: OnTaskClickListener
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TasksComparator()) {

    interface OnTaskClickListener {
        fun onTaskClick(task: Task)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view: View = LayoutInflater.from(parent.context)
            .inflate(R.layout.task_item, parent, false)
        return TaskViewHolder(view )
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current, context)
        holder.itemView.setOnClickListener {
            onTaskClickListener.onTaskClick(current)
        }
    }

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleView: TextView = itemView.findViewById(R.id.title)
        private val descriptionView: TextView = itemView.findViewById(R.id.description)
        private val dueTimeView: TextView = itemView.findViewById(R.id.due_time)
        private val statusView: TextView = itemView.findViewById(R.id.status)
        private val attachmentIcon: ImageView = itemView.findViewById(R.id.attachment_icon)

        fun bind(task: Task, context: Context) {
            titleView.text = task.title
            descriptionView.text = task.description
            dueTimeView.text = android.text.format.DateFormat.format("yyyy-MM-dd hh:mm", task.dueTime)
            statusView.text = if (task.isCompleted) {
                "Completed"
            } else {
                "Not Completed"
            }

            attachmentIcon.visibility = if (task.attachmentIds.isNotEmpty()) View.VISIBLE else View.GONE
        }
    }

    class TasksComparator : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean {
            return oldItem == newItem
        }
    }
}
