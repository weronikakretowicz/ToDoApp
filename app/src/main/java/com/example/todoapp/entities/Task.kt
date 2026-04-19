package com.example.todoapp.entities
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.todoapp.Constants.TASK_TABLE_NAME
import com.example.todoapp.Converters

@Entity(tableName = TASK_TABLE_NAME)
@TypeConverters(Converters::class)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val creationTime: Long,
    val dueTime: Long,
    val isCompleted: Boolean,
    val notificationEnabled: Boolean,
    val category: String,
    var attachmentIds: List<Int> = emptyList()
)