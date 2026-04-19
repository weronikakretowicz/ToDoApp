package com.example.todoapp

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task

@Dao
interface TaskDao {
    //    TASKS
    @Query("SELECT * FROM task_table WHERE isCompleted = 0 ORDER BY dueTime ASC")
    fun getTasksFilteredHideCompleted(): LiveData<List<Task>>

    @Query("SELECT * FROM task_table WHERE category IN (:categories) ORDER BY dueTime ASC")
    fun getTasksFilteredByCategories(categories: List<String>): LiveData<List<Task>>

    @Query("SELECT * FROM task_table WHERE isCompleted = 0 AND category IN (:categories) ORDER BY dueTime ASC")
    fun getTasksFilteredHideCompletedAndCategories(categories: List<String>): LiveData<List<Task>>

    @Query("SELECT * FROM task_table ORDER BY dueTime ASC")
    fun getAllTasks(): LiveData<List<Task>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(task: Task): Long

    @Query("SELECT * FROM task_table WHERE id = :taskId LIMIT 1")
    fun getTaskById(taskId: Int): LiveData<Task>

    @Query("DELETE FROM task_table WHERE id = :taskId")
    fun deleteTaskById(taskId: Int)

    @Update
    fun update(task: Task)

    @Delete
    fun delete(task: Task)


    //    ATTACHMENTS
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertAttachment(attachment: Attachment): Long

//    @Transaction
//    fun updateAttachments(taskId: Int, attachments: List<Attachment>) {
//        deleteAttachmentsByTaskId(taskId)
//        attachments.forEach { insertAttachment(it) }
//    }

    @Query("DELETE FROM attachment_table WHERE taskId = :taskId")
    fun deleteAttachmentsByTaskId(taskId: Int)

//    @Query("SELECT last_insert_rowid()")
//    suspend fun getLastInsertedAttachmentId(): Long

    @Query("SELECT * FROM attachment_table WHERE id IN (:attachmentIds)")
    fun getAttachmentsByIds(attachmentIds: List<Int>): LiveData<List<Attachment>>

//    @Query("UPDATE attachment_table SET taskId = :taskId WHERE id IN (:attachmentIds)")
//    fun updateAttachments(taskId: Int, attachmentIds: List<Int>): Int

    @Query("UPDATE task_table SET attachmentIds = :attachmentIds WHERE id = :taskId")
    fun updateAttachments(taskId: Int, attachmentIds: List<Int>): Int

    @Update
    fun updateAttachment(attachment: Attachment)

    @Query("SELECT * FROM attachment_table WHERE taskId = :taskId")
    fun getAttachmentsForTask(taskId: Int): LiveData<List<Attachment>>

    @Delete
    fun deleteAttachment(attachment: Attachment)
}



