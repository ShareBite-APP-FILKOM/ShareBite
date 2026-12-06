package com.app.sharebite.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.app.sharebite.data.local.dao.UserDao
import com.app.sharebite.data.local.dao.FoodDao
import com.app.sharebite.data.local.dao.RequestDao
import com.app.sharebite.data.local.dao.NotificationDao
import com.app.sharebite.data.local.entity.UserEntity
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.data.local.entity.RequestEntity
import com.app.sharebite.data.local.entity.NotificationEntity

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
                ).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
