package com.example.todoapp
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.*
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TaskRepository
    var allTasks: LiveData<List<Task>>

    private val _attachments = MutableLiveData<MutableList<Attachment>>(mutableListOf())
    val attachments: LiveData<MutableList<Attachment>> get() = _attachments

    private val hideCompletedTasks = MutableLiveData<Boolean>(false)
    private val taskCategories = MutableLiveData<List<String>>(emptyList())
    private val searchQuery = MutableLiveData<String>("")

    init {
        val taskDao = TaskDatabase.getDatabase(application, viewModelScope).taskDao()
        repository = TaskRepository(taskDao)
        allTasks = repository.allTasks
    }

    private val _filteredTasks = MediatorLiveData<List<Task>>().apply {
        addSource(allTasks) {
            filterTasks()
        }
        addSource(hideCompletedTasks) {
            filterTasks()
        }
        addSource(taskCategories) {
            filterTasks()
        }
        addSource(searchQuery) {
            filterTasks()
        }
    }

    val filteredTasks: LiveData<List<Task>> = _filteredTasks

    fun setHideCompletedTasks(hide: Boolean) {
        hideCompletedTasks.value = hide
    }

    fun setTaskCategories(categories: List<String>) {
        taskCategories.value = categories
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    private fun filterTasks() {
        val allTasksValue = allTasks.value ?: return
        val hideCompleted = hideCompletedTasks.value ?: false
        val categories = taskCategories.value ?: emptyList()
        val query = searchQuery.value ?: ""

        Log.d("TaskViewModel0", "All tasks before filtering: $allTasksValue")
        Log.d("TaskViewModel0", "Hide completed: $hideCompleted, Categories: $categories")

        if (categories.isNotEmpty()) {
            Log.d("TaskViewModel0", "Not empty Categories: ${categories.size}")
        }

        val filtered = allTasksValue.filter { task ->
            val shouldIncludeTask = (!hideCompleted || !task.isCompleted)  && (categories.size == 1 || categories.contains(task.category)) &&
                    (task.title.contains(query, ignoreCase = true))
            Log.d("TaskViewModel0", "Task: ${task.title}, Should include: $shouldIncludeTask")
            shouldIncludeTask
        }
        _filteredTasks.value = filtered

        Log.d("TaskViewModel0", "Filtering tasks: hideCompleted=$hideCompleted, categories=$categories")
        Log.d("TaskViewModel0", "Filtered tasks count: ${filtered.size}")
    }

    fun refreshTasks() {
        filterTasks()
    }

//    TASKS
    fun insert(task: Task, attachments: List<Attachment>?)  {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insert(task, attachments)
        }
    }

    fun update(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.update(task)
        }
    }

    fun getTaskById(taskId: Int): LiveData<Task> {
        return repository.getTaskById(taskId)
    }

    fun deleteTaskById(taskId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTaskById(taskId)
        }
    }

//    ATTACHMENTS
    fun addAttachment(attachment: Attachment) {
        _attachments.value?.add(attachment)
        _attachments.value = _attachments.value
    }

    fun removeAttachment(attachment: Attachment) {
        _attachments.value?.remove(attachment)
        _attachments.value = _attachments.value

        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAttachment(attachment)

//            val task = repository.getTaskById(attachment.taskId)
//            task.let {
//                val updatedAttachmentIds = it.value?.attachmentIds?.toMutableList()
//                updatedAttachmentIds?.remove(attachment.id)
//                it.value?.attachmentIds = updatedAttachmentIds?.toList()!!
//                repository.update(it)
//            }
        }
    }

    fun clearAttachments() {
        _attachments.value = mutableListOf()
    }

    fun insertAttachment(attachment: Attachment) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertAttachment(attachment)
        }
    }

    fun getAttachmentsByIds(attachmentIds: List<Int>): LiveData<List<Attachment>> {
        return repository.getAttachmentsByIds(attachmentIds)
    }

    fun updateAttachments(taskId: Int, attachmentIds: List<Int>) = viewModelScope.launch {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAttachments(taskId, attachmentIds)
        }
    }

    fun getAttachmentsForTask(taskId: Int): LiveData<List<Attachment>> {
        return repository.getAttachmentsForTask(taskId)
    }

    fun updateAttachment(updatedAttachment: Attachment) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAttachment(updatedAttachment)
        }
    }

}

