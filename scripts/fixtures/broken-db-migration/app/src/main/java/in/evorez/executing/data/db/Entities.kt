package `in`.evorez.executing.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(@PrimaryKey val id: String, val title: String, val priority: Int, val dueAt: Long?)

@Entity(tableName = "habits")
data class HabitEntity(@PrimaryKey val id: String, val streak: Int, val lastDoneAt: Long?)

@Dao
interface TaskDao

@Dao
interface HabitDao
