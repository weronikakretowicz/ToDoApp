package com.example.todoapp

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.todoapp.Constants.TASK_DATABASE_NAME
import com.example.todoapp.entities.Attachment
import com.example.todoapp.entities.Task
import kotlinx.coroutines.CoroutineScope

@Database(entities = [Task::class, Attachment::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class TaskDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: TaskDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): TaskDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TaskDatabase::class.java,
                    TASK_DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance

            }
        }

        private class TaskDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onOpen(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                super.onOpen(db)
            }
        }
    }

}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE task_table_new (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "title TEXT NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "creationTime INTEGER NOT NULL, " +
                    "dueTime INTEGER NOT NULL, " +
                    "isCompleted INTEGER NOT NULL, " +
                    "notificationEnabled INTEGER NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "attachmentIds TEXT NOT NULL DEFAULT '')"
        )

        database.execSQL(
            "INSERT INTO task_table_new (id, title, description, creationTime, dueTime, isCompleted, notificationEnabled, category, attachmentIds) " +
                    "SELECT id, title, description, creationTime, dueTime, isCompleted, notificationEnabled, category, '' FROM task_table"
        )

        database.execSQL("DROP TABLE task_table")
        database.execSQL("ALTER TABLE task_table_new RENAME TO task_table")
    }
}

