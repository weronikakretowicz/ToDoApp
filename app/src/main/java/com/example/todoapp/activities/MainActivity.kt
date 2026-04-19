package com.example.todoapp.activities

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.todoapp.NotificationReceiver
import com.example.todoapp.R
import com.example.todoapp.TaskViewModel
import com.example.todoapp.adapters.TaskAdapter
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity(), TaskAdapter.OnTaskClickListener, SettingsDialogFragment.SettingsDialogListener {
    private lateinit var taskViewModel: TaskViewModel
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter
    private lateinit var pickImageLauncher: ActivityResultLauncher<Intent>
    private lateinit var pickFileLauncher: ActivityResultLauncher<Intent>
    private lateinit var capturePhotoLauncher: ActivityResultLauncher<Intent>
    private lateinit var photoUri: Uri
    private lateinit var taskDetailLauncher: ActivityResultLauncher<Intent>
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var searchView: EditText
    private var currentTaskId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        if (!sharedPreferences.contains("notification_time")) {
            with(sharedPreferences.edit()) {
                putInt("notification_time", 1)
                apply()
            }
        }

        recyclerView = findViewById(R.id.recyclerView)
        searchView = findViewById(R.id.search_field)
        adapter = TaskAdapter(this, this)
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this)

        taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        taskViewModel.filteredTasks.observe(this, Observer { tasks ->
            tasks?.let { adapter.submitList(it) }
        })

        val fab: FloatingActionButton = findViewById(R.id.fab)
        fab.setOnClickListener {
            val intent = Intent(this, NewTaskActivity::class.java)
            startActivity(intent)
        }

        val settingsIcon: ImageView = findViewById(R.id.buttonSettings)
        settingsIcon.setOnClickListener {
            val dialog = SettingsDialogFragment()
            dialog.show(supportFragmentManager, "SettingsDialogFragment")
        }

        searchView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                taskViewModel.setSearchQuery(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })


        setupActivityResultLaunchers()
        setupTaskDetailLauncher()
        applySettings()
    }

    private fun setupActivityResultLaunchers() {
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val imageUri = result.data?.data
                imageUri?.let { handleAttachment("Image", it) }
            }
        }

        pickFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val fileUri = result.data?.data
                fileUri?.let { handleAttachment("File", it) }
            }
        }

        capturePhotoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                handleAttachment("Photo", photoUri)
            }
        }
    }

    private fun setupTaskDetailLauncher() {
        taskDetailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val taskDeleted = result.data?.getBooleanExtra("taskDeleted", false) ?: false
                val taskUpdated = result.data?.getBooleanExtra("taskUpdated", false) ?: false

                if (taskDeleted) {
                    Toast.makeText(this, "Task deleted successfully", Toast.LENGTH_SHORT).show()
                }

                if (taskUpdated) {
                    val taskId = result.data?.getIntExtra("taskId", 0) ?: 0
                    taskViewModel.getTaskById(taskId).observe(this, Observer { task ->
                        task?.let {
                            if (task.notificationEnabled) {
                                cancelExistingNotification(task)
                                scheduleNotification(task)
                            }
                        }
                    })
                }
            }
        }
    }

    private fun handleAttachment(type: String, uri: Uri) {
        val attachment = Attachment(
            id = 0, // Id zostanie ustawione przez Room
            taskId = currentTaskId,
            name = uri.lastPathSegment ?: "Attachment",
            type = type,
            uri = uri.toString()
        )

        taskViewModel.insertAttachment(attachment)
    }

    override fun onTaskClick(task: Task) {
        currentTaskId = task.id

        val intent = Intent(this, TaskDetailActivity::class.java).apply {
            putExtra("taskId", task.id)
        }
        taskDetailLauncher.launch(intent)
    }

    private fun scheduleNotificationsForAllTasks() {
        taskViewModel.allTasks.value?.forEach { task ->
            if (task.notificationEnabled) {
                cancelExistingNotification(task)
                scheduleNotification(task)
            }
        }
    }

    private fun scheduleNotification(task: Task) {
        val notificationTimeBefore = sharedPreferences.getInt("notification_time", 1) * 60 * 1000L
        val currentTime = System.currentTimeMillis()

        if (task.dueTime - currentTime < notificationTimeBefore) {
            // Zadanie już po terminie lub mniej niż notificationTimeBefore do terminu
            return
        }

        Toast.makeText(this, task.id, Toast.LENGTH_LONG).show()
        val intent = Intent(this, NotificationReceiver::class.java).apply {
            putExtra("title", task.title)
            putExtra("description", task.description)
            putExtra("taskId", task.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            task.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        )

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            startActivity(intent)
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                task.dueTime - notificationTimeBefore,
                pendingIntent
            )
        }
    }

    private fun cancelExistingNotification(task: Task) {
        val intent = Intent(this, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            task.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        )
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    override fun onSettingsChanged() {
        applySettings()
        taskViewModel.refreshTasks()
        scheduleNotificationsForAllTasks()
    }

    private fun applySettings() {
        val hideCompletedTasks = sharedPreferences.getBoolean("hide_completed_tasks", false)
        val taskCategories = sharedPreferences.getString("task_categories", "")

        taskViewModel.setHideCompletedTasks(hideCompletedTasks)

        val categoriesList = taskCategories?.split(",") ?: emptyList()
        taskViewModel.setTaskCategories(categoriesList)
    }
}