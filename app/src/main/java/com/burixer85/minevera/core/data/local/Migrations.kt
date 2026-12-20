package com.burixer85.minevera.core.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds "my products" and fills it with what is already in the fridge, so the list does not start empty. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `known_products` (`key` TEXT NOT NULL, `barcode` TEXT, `name` TEXT NOT NULL, " +
                "`brand` TEXT, `imageUrl` TEXT, `packageSize` TEXT, `emoji` TEXT NOT NULL, `location` TEXT NOT NULL, " +
                "`timesAdded` INTEGER NOT NULL, `lastAddedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
        )
        db.execSQL(
            "INSERT OR IGNORE INTO known_products " +
                "SELECT COALESCE(barcode, 'name:' || lower(trim(name))), barcode, trim(name), brand, imageUrl, " +
                "packageSize, emoji, location, COUNT(*), MAX(addedAt) FROM food_items " +
                "WHERE dateSource != 'ESTIMATED' GROUP BY COALESCE(barcode, 'name:' || lower(trim(name)))"
        )
    }
}

/** Version 3 adds the shopping list. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `shopping_list` (`key` TEXT NOT NULL, `name` TEXT NOT NULL, `barcode` TEXT, " +
                "`emoji` TEXT NOT NULL, `imageUrl` TEXT, `checked` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`key`))",
        )
    }
}

/** Version 4 lets a fridge be shared: each item gets an id that is the same on every phone. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `food_items` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `food_items` ADD COLUMN `pendingSync` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `food_items` ADD COLUMN `version` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `food_items` SET `syncId` = lower(hex(randomblob(16)))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_food_items_syncId` ON `food_items` (`syncId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `deleted_items` (`syncId` TEXT NOT NULL, `at` INTEGER NOT NULL, PRIMARY KEY(`syncId`))",
        )
    }
}

/** Version 5 knows when a pack was opened and how long each product lasts once it is. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `food_items` ADD COLUMN `openedAt` TEXT")
        db.execSQL("CREATE TABLE IF NOT EXISTS `open_days` (`key` TEXT NOT NULL, `days` INTEGER NOT NULL, PRIMARY KEY(`key`))")
    }
}

/** Version 6 lets a product made by hand say how many days it usually lasts. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `known_products` ADD COLUMN `usualDays` INTEGER")
    }
}

/** Version 7 shares again the items with a picture taken on the phone, which now travels to the other phones. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE `food_items` SET `pendingSync` = 1, `version` = `version` + 1 WHERE `imageUrl` LIKE 'file:%'")
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
