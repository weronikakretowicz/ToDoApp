package com.example.todoapp.activities

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.MultiAutoCompleteTextView
import android.widget.Spinner
import android.widget.Switch
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager
import com.example.todoapp.R

class SettingsDialogFragment : DialogFragment() {

    interface SettingsDialogListener {
        fun onSettingsChanged()
    }

    private lateinit var listener: SettingsDialogListener
    private lateinit var sharedPreferences: SharedPreferences

    override fun onAttach(context: Context) {
        super.onAttach(context)
        try {
            listener = context as SettingsDialogListener
        } catch (e: ClassCastException) {
            throw ClassCastException("$context must implement SettingsDialogListener")
        }
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val view = inflater.inflate(R.layout.dialog_settings, null)

        val customTitleView = inflater.inflate(R.layout.dialog_custom_title, null)

        val notificationTimeSpinner: Spinner = view.findViewById(R.id.notification_time_spinner)
        val hideCompletedTasksSwitch: Switch = view.findViewById(R.id.hide_completed_tasks_switch)
        val categoriesMultiAutoComplete: MultiAutoCompleteTextView = view.findViewById(R.id.categories_multi_autocomplete)
        val saveButton: Button = view.findViewById(R.id.button_save)

        ArrayAdapter.createFromResource(
            requireContext(),
            R.array.notification_time_entries,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            notificationTimeSpinner.adapter = adapter
        }

        ArrayAdapter.createFromResource(
            requireContext(),
            R.array.categories_entries,
            android.R.layout.simple_dropdown_item_1line
        ).also { adapter ->
            categoriesMultiAutoComplete.setAdapter(adapter)
            categoriesMultiAutoComplete.setTokenizer(MultiAutoCompleteTextView.CommaTokenizer())
        }

        val notificationTime = sharedPreferences.getInt("notification_time", 1)
        val notificationTimeEntries = resources.getStringArray(R.array.notification_time_entries)
        val defaultIndex = notificationTimeEntries.indexOfFirst {
            it.split(" ")[0].toIntOrNull() == notificationTime
        }
        notificationTimeSpinner.setSelection(if (defaultIndex != -1) defaultIndex else 0)

        hideCompletedTasksSwitch.isChecked = sharedPreferences.getBoolean("hide_completed_tasks", false)
        categoriesMultiAutoComplete.setText(sharedPreferences.getString("task_categories", ""))

        builder.setView(view)
            .setCustomTitle(customTitleView)

        val dialog = builder.create()

        saveButton.setOnClickListener {
            with(sharedPreferences.edit()) {
                putInt("notification_time", notificationTimeSpinner.selectedItem.toString().split(" ")[0].toInt())
                putBoolean("hide_completed_tasks", hideCompletedTasksSwitch.isChecked)
                putString("task_categories", categoriesMultiAutoComplete.text.toString())
                apply()
            }
            listener.onSettingsChanged()
            dialog.dismiss()
        }

        return dialog
    }
}
