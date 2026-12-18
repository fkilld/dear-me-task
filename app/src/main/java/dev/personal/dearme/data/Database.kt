package dev.personal.dearme.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY archived, sortOrder, id")
    fun observeAll(): Flow<List<Habit>>

    @Query("SELECT * FROM habits ORDER BY archived, sortOrder, id")
    suspend fun getAll(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observe(id: Long): Flow<Habit?>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun get(id: Long): Habit?

    @Insert
    suspend fun insert(h: Habit): Long

    @Update
    suspend fun update(h: Habit)

    @Delete
    suspend fun delete(h: Habit)

    @Query("UPDATE habits SET sortOrder = :order WHERE id = :id")
    suspend fun setOrder(id: Long, order: Int)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM habits")
    suspend fun maxOrder(): Int

    @Query("DELETE FROM habits")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Habit>)
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY habitId, sortOrder, id")
    fun observeAll(): Flow<List<Subtask>>

    @Query("SELECT * FROM subtasks ORDER BY habitId, sortOrder, id")
    suspend fun getAll(): List<Subtask>

    @Query("SELECT * FROM subtasks WHERE habitId = :habitId ORDER BY sortOrder, id")
    suspend fun forHabit(habitId: Long): List<Subtask>

    @Query("DELETE FROM subtasks WHERE habitId = :habitId")
    suspend fun deleteForHabit(habitId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Subtask>)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM habit_logs")
    fun observeAll(): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAll(): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId")
    fun observeFor(habitId: Long): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :day")
    suspend fun get(habitId: Long, day: Long): HabitLog?

    @Query("SELECT * FROM habit_logs WHERE epochDay = :day")
    suspend fun forDay(day: Long): List<HabitLog>

    @Upsert
    suspend fun upsert(log: HabitLog)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :day")
    suspend fun delete(habitId: Long, day: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<HabitLog>)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal ORDER BY epochDay DESC")
    suspend fun getAll(): List<JournalEntry>

    @Query("SELECT * FROM journal WHERE epochDay = :day")
    suspend fun get(day: Long): JournalEntry?

    @Upsert
    suspend fun upsert(e: JournalEntry)

    @Query("DELETE FROM journal WHERE epochDay = :day")
    suspend fun delete(day: Long)

    @Query("DELETE FROM journal")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<JournalEntry>)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    suspend fun getAll(): List<FocusSession>

    @Insert
    suspend fun insert(s: FocusSession): Long

    /** Total focused minutes for a habit from sessions started in [from, to) (epoch millis). */
    @Query("SELECT COALESCE(SUM(minutes), 0) FROM focus_sessions WHERE habitId = :habitId AND startedAt >= :from AND startedAt < :to")
    suspend fun minutesForHabit(habitId: Long, from: Long, to: Long): Int

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<FocusSession>)
}

@Database(
    entities = [Habit::class, Subtask::class, HabitLog::class, JournalEntry::class, FocusSession::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habits(): HabitDao
    abstract fun subtasks(): SubtaskDao
    abstract fun logs(): LogDao
    abstract fun journal(): JournalDao
    abstract fun focus(): FocusDao

    companion object {
        fun build(context: Context, inMemory: Boolean = false): AppDatabase =
            if (inMemory) {
                Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
            } else {
                Room.databaseBuilder(context, AppDatabase::class.java, "dearme.db").build()
            }
    }
}
