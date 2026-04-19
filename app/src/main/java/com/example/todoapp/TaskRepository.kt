package com.example.todoapp

import androidx.lifecycle.LiveData
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task

class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: LiveData<List<Task>> = taskDao.getAllTasks()

    fun getFilteredTasks(hideCompleted: Boolean, categories: List<String>): LiveData<List<Task>> {
        return if (hideCompleted && categories.isNotEmpty()) {
            taskDao.getTasksFilteredHideCompletedAndCategories(categories)
        } else if (hideCompleted) {
            taskDao.getTasksFilteredHideCompleted()
        } else if (categories.isNotEmpty()) {
            taskDao.getTasksFilteredByCategories(categories)
        } else {
            allTasks
        }
    }

    fun insert(task: Task) {
        taskDao.insert(task)
    }

    fun insert(task: Task, attachments: List<Attachment>?) {
        val taskId = taskDao.insert(task)
        val attachmentIds = mutableListOf<Int>()

        attachments?.forEach { attachment ->
            attachment.taskId = taskId.toInt()
            val attachmentId = taskDao.insertAttachment(attachment)
            attachmentIds.add(attachmentId.toInt())
        }

        taskDao.updateAttachments(taskId.toInt(), attachmentIds)
    }

    fun update(task: Task) {
        taskDao.update(task)
    }

    fun updateAttachment(attachment: Attachment) {
        taskDao.updateAttachment(attachment)
    }


    fun delete(task: Task) {
        taskDao.delete(task)
    }

    fun getTaskById(taskId: Int): LiveData<Task> {
        return taskDao.getTaskById(taskId)
    }

    fun deleteTaskById(taskId: Int) {
        return taskDao.deleteTaskById(taskId)
    }

    fun getAttachmentsByIds(attachmentIds: List<Int>): LiveData<List<Attachment>> {
        return taskDao.getAttachmentsByIds(attachmentIds)
    }

    fun insertAttachment(attachment: Attachment): Long {
        return taskDao.insertAttachment(attachment)
    }

    fun updateAttachments(taskId: Int, attachmentIds: List<Int>): Int {
        return taskDao.updateAttachments(taskId, attachmentIds)
    }

    fun getAttachmentsForTask(taskId: Int): LiveData<List<Attachment>> {
        return taskDao.getAttachmentsForTask(taskId)
    }

    fun deleteAttachment(attachment: Attachment) {
        taskDao.deleteAttachment(attachment)
    }

}

