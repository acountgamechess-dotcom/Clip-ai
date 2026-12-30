package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.ClipProject
import com.example.data.model.TimedCaption
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Dao
interface ClipProjectDao {
    @Query("SELECT * FROM clip_projects ORDER BY updatedAtMs DESC")
    fun getAllProjects(): Flow<List<ClipProject>>

    @Query("SELECT * FROM clip_projects WHERE id = :id LIMIT 1")
    fun observeProject(id: String): Flow<ClipProject?>

    @Query("SELECT * FROM clip_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ClipProject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ClipProject)

    @Update
    suspend fun update(project: ClipProject)

    @Query("DELETE FROM clip_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [ClipProject::class], version = 1, exportSchema = false)
abstract class ClipDatabase : RoomDatabase() {
    abstract fun clipProjectDao(): ClipProjectDao

    companion object {
        @Volatile
        private var INSTANCE: ClipDatabase? = null

        fun getInstance(context: Context): ClipDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipDatabase::class.java,
                    "klipai_studio.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ClipRepository(private val dao: ClipProjectDao) {
    val projects: Flow<List<ClipProject>> = dao.getAllProjects()

    fun observeProject(id: String): Flow<ClipProject?> = dao.observeProject(id)

    suspend fun getById(id: String): ClipProject? = dao.getProjectById(id)

    suspend fun save(project: ClipProject) {
        dao.upsert(project.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}

object CaptionSerializer {
    fun encode(captions: List<TimedCaption>): String {
        val arr = JSONArray()
        captions.forEach { cap ->
            arr.put(
                JSONObject().apply {
                    put("id", cap.id)
                    put("startMs", cap.startMs)
                    put("endMs", cap.endMs)
                    put("text", cap.text)
                }
            )
        }
        return arr.toString()
    }

    fun decode(json: String): List<TimedCaption> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                TimedCaption(
                    id = obj.optString("id", idx.toString()),
                    startMs = obj.optLong("startMs", 0L),
                    endMs = obj.optLong("endMs", 2000L),
                    text = obj.optString("text", "")
                )
            }
        }.getOrDefault(emptyList())
    }
}
