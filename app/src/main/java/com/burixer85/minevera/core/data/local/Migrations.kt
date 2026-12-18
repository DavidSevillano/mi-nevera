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
