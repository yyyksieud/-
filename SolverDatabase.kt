package com.solverai.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SolutionEntity::class], version = 1, exportSchema = false)
abstract class SolverDatabase : RoomDatabase() {
    abstract fun solutionDao(): SolutionDao

    companion object {
        @Volatile
        private var instance: SolverDatabase? = null

        fun getInstance(context: Context): SolverDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SolverDatabase::class.java,
                    "solver_ai.db"
                ).build().also { instance = it }
            }
    }
}
