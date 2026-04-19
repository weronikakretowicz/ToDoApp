package com.example.todoapp.entities
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.todoapp.Constants.ATTACHMENT_TABLE_NAME

@Entity(tableName = ATTACHMENT_TABLE_NAME)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    var taskId: Int,
    val name: String,
    val type: String, // "Image", "File", "Photo"
    var uri: String
)

