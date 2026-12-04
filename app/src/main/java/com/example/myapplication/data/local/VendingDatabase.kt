package com.example.myapplication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VendLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VendingDatabase : RoomDatabase() {

    abstract fun vendLogDao(): VendLogDao


    companion object {

        @Volatile
        private var INSTANCE: VendingDatabase? = null


        fun getDatabase(
            context: Context
        ): VendingDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(

                    context.applicationContext,

                    VendingDatabase::class.java,

                    "vending_database"

                ).build()


                INSTANCE = instance


                instance
            }
        }
    }
}