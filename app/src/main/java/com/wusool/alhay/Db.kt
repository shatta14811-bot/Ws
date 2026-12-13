package com.wusool.alhay

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [Household::class, Person::class, Aid::class],
    version = 2,
    exportSchema = false
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        /** القاعدة مشفّرة بـ SQLCipher، والمفتاح مولَّد عشوائيًا ومحفوظ في تخزين مشفّر بمفتاح الجهاز. */
        fun build(ctx: Context, key: ByteArray): AppDb {
            System.loadLibrary("sqlcipher")
            val factory = SupportOpenHelperFactory(key)
            return Room.databaseBuilder(ctx, AppDb::class.java, "wusool.db")
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
