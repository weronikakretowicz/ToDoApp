package com.example.todoapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.todoapp.activities.TaskDetailActivity

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            val title = intent.getStringExtra("title") ?: "Title"
            val description = intent.getStringExtra("description") ?: "Description"
            val taskId = intent.getIntExtra("taskId", -1)

            Log.d("NotificationReceiver1", "Received notification for taskId: $taskId")

            val detailIntent = Intent(context, TaskDetailActivity::class.java).apply {
                putExtra("taskId", taskId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                taskId,
                detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            )

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    "TASK_CHANNEL",
                    "Task Notifications",
                    NotificationManager.IMPORTANCE_HIGH
                )
                notificationManager.createNotificationChannel(channel)
            }

            val notification = NotificationCompat.Builder(context, "TASK_CHANNEL")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Zbliża się termin wykonania zadania $title")
                .setContentText(description)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()

            notificationManager.notify(taskId, notification)
        } catch (e: Exception) {
            Log.e("NotificationReceiver", "Error in onReceive", e)
        }
    }
}
