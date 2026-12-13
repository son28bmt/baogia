package vn.baogia.trungvit.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [QuoteEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun quoteDao(): QuoteDao
    companion object { @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context) = INSTANCE ?: synchronized(this) { INSTANCE ?: Room.databaseBuilder(context, AppDatabase::class.java, "bao_gia.db").build().also { INSTANCE = it } }
    }
}
