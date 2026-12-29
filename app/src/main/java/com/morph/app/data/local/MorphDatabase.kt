package com.morph.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class, FocusSessionEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MorphDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        @Volatile
        private var INSTANCE: MorphDatabase? = null

        fun getInstance(context: Context): MorphDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MorphDatabase::class.java,
                    "morph.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
