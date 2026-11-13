package com.nulldnx.calistenia

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class CalisteniaDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "calistenia.db"
        private const val DATABASE_VERSION = 1

        // Table Exercises
        const val TABLE_EXERCISES = "exercises"
        const val COL_ID = "id"
        const val COL_NAME = "name"
        const val COL_CATEGORY = "category"
        const val COL_DEFAULT_REST = "default_rest"
        const val COL_IS_FAVORITE = "is_favorite"
        const val COL_IS_CUSTOM = "is_custom"

        // Table Quick Timers
        const val TABLE_TIMERS = "quick_timers"
        const val COL_TIMER_NAME = "name"
        const val COL_TIMER_DURATION = "duration"

        // Table Workout Logs
        const val TABLE_LOGS = "workout_logs"
        const val COL_LOG_TIMESTAMP = "timestamp"
        const val COL_LOG_EXERCISE = "exercise_name"
        const val COL_LOG_CATEGORY = "category"
        const val COL_LOG_MODE = "mode"
        const val COL_LOG_SETS = "sets_or_rounds"
        const val COL_LOG_REPS = "total_reps"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLE_EXERCISES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_CATEGORY TEXT NOT NULL,
                $COL_DEFAULT_REST INTEGER NOT NULL,
                $COL_IS_FAVORITE INTEGER NOT NULL DEFAULT 0,
                $COL_IS_CUSTOM INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE $TABLE_TIMERS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TIMER_NAME TEXT NOT NULL,
                $COL_TIMER_DURATION INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE $TABLE_LOGS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LOG_TIMESTAMP INTEGER NOT NULL,
                $COL_LOG_EXERCISE TEXT NOT NULL,
                $COL_LOG_CATEGORY TEXT NOT NULL,
                $COL_LOG_MODE TEXT NOT NULL,
                $COL_LOG_SETS INTEGER NOT NULL,
                $COL_LOG_REPS INTEGER NOT NULL
            )
        """.trimIndent())

        seedDefaultData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    private fun seedDefaultData(db: SQLiteDatabase) {
        // Seed Exercises
        val defaults = listOf(
            // Jalón
            Triple("Dominadas pronas", Category.JALON, 90),
            Triple("Dominadas supinas (Chin-ups)", Category.JALON, 90),
            Triple("Dominadas neutras", Category.JALON, 90),
            Triple("Remo australiano / invertido", Category.JALON, 60),
            Triple("Muscle-up", Category.JALON, 120),

            // Empuje
            Triple("Fondos en paralelas (Dips)", Category.EMPUJE, 90),
            Triple("Flexiones estándar (Push-ups)", Category.EMPUJE, 60),
            Triple("Flexiones diamante", Category.EMPUJE, 60),
            Triple("Flexiones declinadas", Category.EMPUJE, 60),
            Triple("Pike pushups", Category.EMPUJE, 75),
            Triple("Handstand pushups (HSPU)", Category.EMPUJE, 120),

            // Pierna
            Triple("Sentadillas con peso corporal", Category.PIERNA, 60),
            Triple("Sentadillas búlgaras", Category.PIERNA, 75),
            Triple("Pistol squats", Category.PIERNA, 90),
            Triple("Zancadas / Estocadas", Category.PIERNA, 60),
            Triple("Elevación de gemelos", Category.PIERNA, 45),

            // Core
            Triple("Hollow body hold", Category.CORE, 45),
            Triple("Elevación de piernas en barra", Category.CORE, 60),
            Triple("Plancha abdominal (Plank)", Category.CORE, 45),
            Triple("L-Sit en paralelas / suelo", Category.CORE, 60),
            Triple("Rueda abdominal", Category.CORE, 60)
        )

        for (item in defaults) {
            val cv = ContentValues().apply {
                put(COL_NAME, item.first)
                put(COL_CATEGORY, item.second.name)
                put(COL_DEFAULT_REST, item.third)
                put(COL_IS_FAVORITE, 0)
                put(COL_IS_CUSTOM, 0)
            }
            db.insert(TABLE_EXERCISES, null, cv)
        }

        // Seed Quick Timers
        val defaultTimers = listOf(
            "Descanso corto" to 30,
            "Descanso estándar" to 60,
            "Descanso fuerza" to 90,
            "Recuperación" to 120,
            "Pausa larga" to 180
        )
        for (timer in defaultTimers) {
            val cv = ContentValues().apply {
                put(COL_TIMER_NAME, timer.first)
                put(COL_TIMER_DURATION, timer.second)
            }
            db.insert(TABLE_TIMERS, null, cv)
        }
    }

    // --- Exercise Operations ---

    fun getAllExercises(): List<Exercise> {
        val list = mutableListOf<Exercise>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_EXERCISES ORDER BY $COL_IS_FAVORITE DESC, $COL_NAME ASC",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    Exercise(
                        id = it.getLong(it.getColumnIndexOrThrow(COL_ID)),
                        name = it.getString(it.getColumnIndexOrThrow(COL_NAME)),
                        category = Category.fromString(it.getString(it.getColumnIndexOrThrow(COL_CATEGORY))),
                        defaultRestSeconds = it.getInt(it.getColumnIndexOrThrow(COL_DEFAULT_REST)),
                        isFavorite = it.getInt(it.getColumnIndexOrThrow(COL_IS_FAVORITE)) == 1,
                        isCustom = it.getInt(it.getColumnIndexOrThrow(COL_IS_CUSTOM)) == 1
                    )
                )
            }
        }
        return list
    }

    fun getExercisesByCategory(category: Category): List<Exercise> {
        val list = mutableListOf<Exercise>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_EXERCISES WHERE $COL_CATEGORY = ? ORDER BY $COL_IS_FAVORITE DESC, $COL_NAME ASC",
            arrayOf(category.name)
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    Exercise(
                        id = it.getLong(it.getColumnIndexOrThrow(COL_ID)),
                        name = it.getString(it.getColumnIndexOrThrow(COL_NAME)),
                        category = Category.fromString(it.getString(it.getColumnIndexOrThrow(COL_CATEGORY))),
                        defaultRestSeconds = it.getInt(it.getColumnIndexOrThrow(COL_DEFAULT_REST)),
                        isFavorite = it.getInt(it.getColumnIndexOrThrow(COL_IS_FAVORITE)) == 1,
                        isCustom = it.getInt(it.getColumnIndexOrThrow(COL_IS_CUSTOM)) == 1
                    )
                )
            }
        }
        return list
    }

    fun addExercise(name: String, category: Category, defaultRestSeconds: Int): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_NAME, name.trim())
            put(COL_CATEGORY, category.name)
            put(COL_DEFAULT_REST, defaultRestSeconds)
            put(COL_IS_FAVORITE, 0)
            put(COL_IS_CUSTOM, 1)
        }
        return db.insert(TABLE_EXERCISES, null, cv)
    }

    fun toggleFavorite(exerciseId: Long, currentFavorite: Boolean) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_IS_FAVORITE, if (currentFavorite) 0 else 1)
        }
        db.update(TABLE_EXERCISES, cv, "$COL_ID = ?", arrayOf(exerciseId.toString()))
    }

    fun updateDefaultRest(exerciseId: Long, newRestSeconds: Int) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_DEFAULT_REST, newRestSeconds)
        }
        db.update(TABLE_EXERCISES, cv, "$COL_ID = ?", arrayOf(exerciseId.toString()))
    }

    fun deleteExercise(exerciseId: Long): Boolean {
        val db = writableDatabase
        return db.delete(TABLE_EXERCISES, "$COL_ID = ? AND $COL_IS_CUSTOM = 1", arrayOf(exerciseId.toString())) > 0
    }

    // --- Quick Timers Operations ---

    fun getAllQuickTimers(): List<QuickTimer> {
        val list = mutableListOf<QuickTimer>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_TIMERS ORDER BY $COL_TIMER_DURATION ASC", null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    QuickTimer(
                        id = it.getLong(it.getColumnIndexOrThrow(COL_ID)),
                        name = it.getString(it.getColumnIndexOrThrow(COL_TIMER_NAME)),
                        durationSeconds = it.getInt(it.getColumnIndexOrThrow(COL_TIMER_DURATION))
                    )
                )
            }
        }
        return list
    }

    fun addQuickTimer(name: String, durationSeconds: Int): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_TIMER_NAME, name.trim())
            put(COL_TIMER_DURATION, durationSeconds)
        }
        return db.insert(TABLE_TIMERS, null, cv)
    }

    fun deleteQuickTimer(id: Long) {
        val db = writableDatabase
        db.delete(TABLE_TIMERS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    // --- Workout Log Operations ---

    fun logExerciseSession(exerciseName: String, category: String, mode: String, setsOrRounds: Int, totalReps: Int) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_LOG_TIMESTAMP, System.currentTimeMillis())
            put(COL_LOG_EXERCISE, exerciseName)
            put(COL_LOG_CATEGORY, category)
            put(COL_LOG_MODE, mode)
            put(COL_LOG_SETS, setsOrRounds)
            put(COL_LOG_REPS, totalReps)
        }
        db.insert(TABLE_LOGS, null, cv)
    }
}
