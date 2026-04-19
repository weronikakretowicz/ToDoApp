package com.example.todoapp.activities

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import com.example.todoapp.NotificationReceiver
import com.example.todoapp.R
import com.example.todoapp.TaskViewModel
import com.example.todoapp.databinding.TaskDetailBinding
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TaskDetailActivity : AppCompatActivity() {
    private lateinit var binding: TaskDetailBinding
    private val attachments = mutableListOf<Attachment>()
    private lateinit var photoUri: Uri
    private var dueTimeInMillis: Long = 0
    private var taskId: Int = 0
    private lateinit var taskViewModel: TaskViewModel

    private lateinit var pickImageLauncher: ActivityResultLauncher<Intent>
    private lateinit var pickFileLauncher: ActivityResultLauncher<Intent>
    private lateinit var capturePhotoLauncher: ActivityResultLauncher<Intent>
    private var currentAttachment: Attachment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = TaskDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        setupActivityResultLaunchers()
        setupListeners()

        try {
            taskId = intent.getIntExtra("taskId", 0)
            Log.d("TaskDetailActivity", "Loaded taskId: $taskId")
            loadTaskDetails(taskId)
        } catch (e: Exception) {
            Log.e("TaskDetailActivity", "Error loading task details", e)
            Toast.makeText(this, "Error loading task details", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun copyFileToAppDirectory(context: Context, uri: Uri, fileName: String): Uri? {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val file = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(file)
        val buffer = ByteArray(1024)
        var length: Int
        while (inputStream!!.read(buffer).also { length = it } > 0) {
            outputStream.write(buffer, 0, length)
        }

        outputStream.flush()
        outputStream.close()
        inputStream.close()

        return Uri.fromFile(file)
    }

    private fun setupActivityResultLaunchers() {
        pickImageLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == RESULT_OK) {
                    val imageUri = result.data?.data
                    imageUri?.let {
                        if (currentAttachment != null) {
                            updateAttachmentUri(it)
                        } else {
                            addAttachment("Image", it)
                        }
                    }
                }
            }

        pickFileLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == RESULT_OK) {
                    val fileUri = result.data?.data
                    fileUri?.let {
                        if (currentAttachment != null) {
                            updateAttachmentUri(it)
                        } else {
                            addAttachment("File", it)
                        }
                    }
                }
            }

        capturePhotoLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == RESULT_OK) {
                    if (currentAttachment != null) {
                        updateAttachmentUri(photoUri)
                    } else {
                        addAttachment("Photo", photoUri)
                    }
                }
            }
    }

    private fun updateAttachmentUri(newUri: Uri) {
        currentAttachment?.let {
            val copiedUri =
                copyFileToAppDirectory(this, newUri, "copied_file_${System.currentTimeMillis()}")
            it.uri = copiedUri.toString()
            taskViewModel.updateAttachment(it)
            currentAttachment = null
        }
    }

    private fun setupListeners() {
        binding.leftArrow.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.buttonAddAttachment.setOnClickListener {
            showAttachmentOptions()
        }

        binding.buttonDeleteTask.setOnClickListener {
            deleteTask()
        }

        binding.editDueTime.setOnClickListener {
            if (!binding.editDueTime.text.equals("Select Due time") && binding.editDueTime.text.isNotBlank()) {
                showConfirmationDialog()
            } else {
                showDateTimePicker()
            }
        }

        binding.buttonSave.setOnClickListener {
            saveTask()
        }
    }

    private fun showConfirmationDialog() {
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setMessage("Do you want to change the due time?")
            .setPositiveButton("Yes") { dialog, id ->
                showDateTimePicker()
            }
            .setNegativeButton("No") { dialog, id ->
                dialog.dismiss()
            }
        builder.create().show()
    }

    private fun loadTaskDetails(taskId: Int) {
        taskViewModel.getTaskById(taskId).observe(this, Observer { task ->
            if (task == null) {
                finish()
                return@Observer
            }

            binding.editTitle.setText(task.title)
            binding.editDescription.setText(task.description)
            val creationTime = task.creationTime.takeIf { it != 0L } ?: System.currentTimeMillis()
            dueTimeInMillis = task.dueTime.takeIf { it != 0L } ?: System.currentTimeMillis()
            binding.creationTime.text =
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(creationTime))
            binding.editDueTime.setText(
                SimpleDateFormat(
                    "yyyy-MM-dd HH:mm",
                    Locale.getDefault()
                ).format(Date(dueTimeInMillis))
            )
            binding.editNotificationEnabled.isChecked = task.notificationEnabled
            binding.editIsCompleted.isChecked = task.isCompleted
            val adapter = ArrayAdapter.createFromResource(
                this,
                R.array.spinner_elements,
                R.layout.spinner_item
            )
            adapter.setDropDownViewResource(R.layout.spinner_item)
            binding.editCategory.adapter = adapter
            binding.editCategory.setSelection(adapter.getPosition(task.category))

            Toast.makeText(
                this,
                "Attachments: ${taskViewModel.getAttachmentsForTask(taskId)}",
                Toast.LENGTH_SHORT
            ).show()
            taskViewModel.getAttachmentsForTask(taskId).observe(this, Observer { attachmentList ->
                binding.attachmentsContainer.removeAllViews()
                attachments.clear()
                attachmentList?.forEach { attachment ->
                    addAttachmentView(attachment)
                    attachments.add(attachment)
                }
            })
        })
    }

    private fun showAttachmentOptions() {
        val options = arrayOf("Choose from Gallery", "Choose a File", "Take a Photo")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Add Attachment")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> chooseImageFromGallery()
                1 -> chooseFile()
                2 -> takePhoto()
            }
        }
        builder.show()
    }

    private fun chooseImageFromGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImageLauncher.launch(intent)
    }

    private fun chooseFile() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "*/*"
        pickFileLauncher.launch(intent)
    }

    private fun takePhoto() {
        val photoFile = File(externalCacheDir, "temp_photo.jpg")
        photoUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photoFile)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
        capturePhotoLauncher.launch(intent)
    }

    private fun addAttachment(type: String, uri: Uri) {
        val fileName = when (type) {
            "Image" -> "copied_image_${System.currentTimeMillis()}.jpg"
            "File" -> "copied_file_${System.currentTimeMillis()}"
            "Photo" -> "copied_photo_${System.currentTimeMillis()}.jpg"
            else -> "copied_file_${System.currentTimeMillis()}"
        }

        val copiedUri = copyFileToAppDirectory(this, uri, fileName)
        val attachment = Attachment(
            id = 0,
            taskId = taskId,
            name = copiedUri?.lastPathSegment ?: "Attachment",
            type = type,
            uri = copiedUri.toString()
        )

        taskViewModel.insertAttachment(attachment)
        taskViewModel.addAttachment(attachment)
        attachments.add(attachment)
        addAttachmentView(attachment)
    }

    private fun addAttachmentView(attachment: Attachment) {
        val inflater = LayoutInflater.from(this)
        val attachmentView = inflater.inflate(
            R.layout.item_attachment,
            binding.attachmentsContainer,
            false
        ) as LinearLayout
        val attachmentIcon = attachmentView.findViewById<ImageView>(R.id.attachment_icon)
        val attachmentName = attachmentView.findViewById<TextView>(R.id.attachment_name)
        val deleteIcon = attachmentView.findViewById<ImageView>(R.id.delete_attachment_icon)
        val editIcon = attachmentView.findViewById<ImageView>(R.id.edit_attachment_icon)

        attachmentName.text = attachment.name
        when (attachment.type) {
            "Image" -> attachmentIcon.setImageResource(R.drawable.ic_image)
            "File" -> attachmentIcon.setImageResource(R.drawable.ic_file)
            "Photo" -> attachmentIcon.setImageResource(R.drawable.ic_camera)
            else -> attachmentIcon.setImageResource(R.drawable.ic_file)
        }

        deleteIcon.setOnClickListener {
            showDeleteConfirmationDialog(attachment)
        }

        editIcon.setOnClickListener {
            editAttachment(attachment)
        }

        binding.attachmentsContainer.addView(attachmentView)
        binding.attachmentsContainer.visibility = View.VISIBLE
    }

    private fun takeNewPhoto() {
        val photoFile = File(externalCacheDir, "temp_photo_${System.currentTimeMillis()}.jpg")
        photoUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photoFile)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
        capturePhotoLauncher.launch(intent)
    }

    private fun editAttachment(attachment: Attachment) {
        currentAttachment = attachment

        when (attachment.type) {
            "Image" -> {
                val options = arrayOf("Open", "Change")
                AlertDialog.Builder(this)
                    .setTitle("Edit Attachment")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> {
                                val uri = FileProvider.getUriForFile(
                                    this,
                                    "$packageName.fileprovider",
                                    File(Uri.parse(attachment.uri).path!!)
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "image/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(intent)
                                currentAttachment = null
                            }
                            1 -> {
                                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                                pickImageLauncher.launch(intent)
                            }
                        }
                    }
                    .show()
            }
            "Photo" -> {
                val options = arrayOf("Open", "Change")
                AlertDialog.Builder(this)
                    .setTitle("Edit Attachment")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> {
                                val uri = FileProvider.getUriForFile(
                                    this,
                                    "$packageName.fileprovider",
                                    File(Uri.parse(attachment.uri).path!!)
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "image/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(intent)
                                currentAttachment = null
                            }
                            1 -> {
                                takeNewPhoto()
                            }
                        }
                    }
                    .show()
            }

            "File" -> {
                val options = arrayOf("Open", "Change")
                AlertDialog.Builder(this)
                    .setTitle("Edit Attachment")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> {
                                val uri = FileProvider.getUriForFile(
                                    this,
                                    "$packageName.fileprovider",
                                    File(Uri.parse(attachment.uri).path!!)
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "*/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(intent)
                                currentAttachment = null
                            }

                            1 -> {
                                val intent = Intent(Intent.ACTION_GET_CONTENT)
                                intent.type = "*/*"
                                pickFileLauncher.launch(intent)
                            }
                        }
                    }
                    .show()
            }
        }
    }

    private fun showDeleteConfirmationDialog(attachment: Attachment) {
        AlertDialog.Builder(this)
            .setTitle("Delete Attachment")
            .setMessage("Are you sure you want to delete this attachment?")
            .setPositiveButton("Yes") { dialog, _ ->
                deleteAttachment(attachment)
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun deleteAttachment(attachment: Attachment) {
        taskViewModel.removeAttachment(attachment)
        attachments.remove(attachment)

        binding.attachmentsContainer.removeAllViews()
        taskViewModel.attachments.value?.forEach { updatedAttachment ->
            addAttachmentView(updatedAttachment)
        }
    }

    private fun showDateTimePicker() {
        val calendar = Calendar.getInstance()

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

                TimePickerDialog(this, { _, hourOfDay, minute ->
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, 0)

                    dueTimeInMillis = calendar.timeInMillis
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    binding.editDueTime.setText(sdf.format(calendar.time))
                }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePicker.show()
    }

    private fun saveTask() {
        val title = binding.editTitle.text.toString()
        val description = binding.editDescription.text.toString()
        val notificationEnabled = binding.editNotificationEnabled.isChecked
        val isCompleted = binding.editIsCompleted.isChecked
        val category = binding.editCategory.selectedItem.toString()

        if (title.isBlank() || description.isBlank()) {
            Toast.makeText(this, "Please fill out the title and description", Toast.LENGTH_SHORT)
                .show()
            return
        }

        if (title.length < 3 || description.length < 3) {
            Toast.makeText(
                this,
                "Title and description must be at least 3 characters long",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (binding.editDueTime.text.equals("Select Due Time") || binding.editDueTime.text.isBlank()) {
            Toast.makeText(this, "Please select a due time", Toast.LENGTH_SHORT).show()
            return
        }


        val attachmentIds = attachments.map { it.id }
        Toast.makeText(this, "Number of attachments: ${attachmentIds.size}", Toast.LENGTH_SHORT)
            .show()

        val task = Task(
            id = taskId,
            title = title,
            description = description,
            creationTime = SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                Locale.getDefault()
            ).parse(binding.creationTime.text.toString())?.time ?: System.currentTimeMillis(),
            dueTime = dueTimeInMillis,
            isCompleted = isCompleted,
            notificationEnabled = notificationEnabled,
            category = category,
            attachmentIds = attachmentIds
        )

        if (notificationEnabled) {
            cancelExistingNotification(task)
            scheduleNotification(task)
        }
        taskViewModel.update(task)

        val resultIntent = Intent().apply {
            putExtra("taskUpdated", true)
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private fun deleteTask() {
        AlertDialog.Builder(this)
            .setTitle("Delete Task")
            .setMessage("Are you sure you want to delete this task?")
            .setPositiveButton("Yes") { dialog, _ ->
                taskViewModel.getTaskById(taskId).observe(this) { task ->
                    if (task != null && task.notificationEnabled) {
                        cancelExistingNotification(task)
                    }

                    taskViewModel.deleteTaskById(taskId)
                    val resultIntent = Intent().apply {
                        putExtra("taskDeleted", true)
                    }

                    setResult(Activity.RESULT_OK, resultIntent)
                    dialog.dismiss()
                    finish()
                }
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun scheduleNotification(task: Task) {
        val notificationTimeBefore = PreferenceManager.getDefaultSharedPreferences(this)
            .getInt("notification_time", 1) * 60 * 1000L
        val currentTime = System.currentTimeMillis()

        if (task.dueTime - currentTime < notificationTimeBefore) {
            // Zadanie już po terminie lub mniej niż notificationTimeBefore do terminu, nie planujemy powiadomienia
            return
        }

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
}
