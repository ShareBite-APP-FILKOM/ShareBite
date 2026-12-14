package com.app.sharebite.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.app.sharebite.data.local.dao.UserDao
import com.app.sharebite.data.local.dao.FoodDao
import com.app.sharebite.data.local.dao.RequestDao
import com.app.sharebite.data.local.dao.NotificationDao
import com.app.sharebite.data.local.entity.UserEntity
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.data.local.entity.RequestEntity
import com.app.sharebite.data.local.entity.NotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        FoodEntity::class,
        RequestEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun foodDao(): FoodDao
    abstract fun requestDao(): RequestDao
    abstract fun notificationDao(): NotificationDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sharebite_database"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            val appContext = context.applicationContext
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val dbInstance = INSTANCE ?: getDatabase(appContext)
                                    DummyData.seedDatabase(dbInstance)
                                    
                                    val prefs = appContext.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                                    prefs.edit()
                                        .putString("pwd_dimas@example.com", "12345678")
                                        .putString("pwd_resto@example.com", "12345678")
                                        .putString("pwd_rotisiti@example.com", "12345678")
                                        .apply()
                                } catch (_: Exception) {}
                            }
                        }
                    })
                    .build().also {
                        INSTANCE = it
                    }
            }
        }
    }
}
