package com.burixer85.minevera.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.local.ALL_MIGRATIONS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Builds a version 1 database from its exported schema, as it exists on phones that installed the first
 * release, then lets Room migrate and validate it on open.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"

    private fun createVersion1(fill: SQLiteDatabase.() -> Unit) = createVersion(1, fill)

    private fun createVersion(version: Int, fill: SQLiteDatabase.() -> Unit) {
        val schema = Json.parseToJsonElement(
            File("schemas/com.burixer85.minevera.core.data.local.AppDatabase/$version.json").readText(),
        ).jsonObject.getValue("database").jsonObject
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs(); delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getValue("entities").jsonArray.forEach { entity ->
                val table = entity.jsonObject.getValue("tableName").jsonPrimitive.content
                val statements = listOf(entity.jsonObject.getValue("createSql")) +
                    entity.jsonObject["indices"]?.jsonArray.orEmpty().map { it.jsonObject.getValue("createSql") }
                statements.forEach { db.execSQL(it.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            db.version = version
            db.fill()
        }
    }

    @Test
    fun `version 1 keeps the fridge and fills my products from it`() = runTest {
        createVersion1 {
            fun insert(barcode: String?, name: String, date: String, source: String) = execSQL(
                "INSERT INTO food_items (barcode, name, brand, imageUrl, packageSize, emoji, expiryDate, dateSource, " +
                    "location, quantity, addedAt) VALUES (?, ?, NULL, NULL, NULL, '🛒', ?, ?, 'FRIDGE', 1, 1000)",
                arrayOf(barcode, name, date, source),
            )
            insert("8402001013447", "Panettone chocolate", "2027-05-10", "SCANNED")
            insert("8402001013447", "Panettone chocolate", "2027-06-01", "SCANNED")
            insert(null, "Queso de cabra", "2027-01-02", "MANUAL")
            insert(null, "Plátanos", "2026-12-24", "ESTIMATED")
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val known = db.knownProductDao().observeAll().first()
        assertEquals(listOf("Panettone chocolate", "Queso de cabra"), known.map { it.name })
        assertEquals(2, known.first().timesAdded)
        assertEquals(4, db.foodItemDao().observeAll().first().size)
        db.close()
    }

    @Test
    fun `version 2 keeps the fridge and starts an empty shopping list`() = runTest {
        createVersion(2) {
            execSQL(
                "INSERT INTO food_items (barcode, name, brand, imageUrl, packageSize, emoji, expiryDate, dateSource, " +
                    "location, quantity, addedAt) VALUES (NULL, 'Queso', NULL, NULL, NULL, '🧀', '2027-01-02', " +
                    "'MANUAL', 'FRIDGE', 1, 1000)",
            )
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        assertEquals(listOf("Queso"), db.foodItemDao().observeAll().first().map { it.name })
        assertEquals(0, db.shoppingListDao().observeAll().first().size)
        db.close()
    }

    @Test
    fun `version 3 gives every fridge item its own sync id, waiting to be shared`() = runTest {
        createVersion(3) {
            repeat(2) {
                execSQL(
                    "INSERT INTO food_items (barcode, name, brand, imageUrl, packageSize, emoji, expiryDate, dateSource, " +
                        "location, quantity, addedAt) VALUES (NULL, 'Queso', NULL, NULL, NULL, '🧀', '2027-01-0${it + 1}', " +
                        "'MANUAL', 'FRIDGE', 1, 1000)",
                )
            }
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val items = db.foodItemDao().observeAll().first()
        assertEquals(2, items.map { it.syncId }.filter { it.isNotBlank() }.toSet().size)
        assertTrue(items.all { it.pendingSync })
        db.close()
    }

    @Test
    fun `version 4 keeps the fridge with nothing opened`() = runTest {
        createVersion(4) {
            execSQL(
                "INSERT INTO food_items (barcode, name, brand, imageUrl, packageSize, emoji, expiryDate, dateSource, " +
                    "location, quantity, addedAt, syncId, pendingSync, version) VALUES (NULL, 'Queso', NULL, NULL, NULL, " +
                    "'🧀', '2027-01-02', 'MANUAL', 'FRIDGE', 1, 1000, 'abc', 0, 0)",
            )
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val item = db.foodItemDao().observeAll().first().single()
        assertEquals("Queso", item.name)
        assertEquals(null, item.openedAt)
        db.close()
    }

    @Test
    fun `version 5 keeps my products, none with a usual duration`() = runTest {
        createVersion(5) {
            execSQL(
                "INSERT INTO known_products (`key`, barcode, name, brand, imageUrl, packageSize, emoji, location, " +
                    "timesAdded, lastAddedAt) VALUES ('name:queso', NULL, 'Queso', NULL, NULL, NULL, '🧀', 'FRIDGE', 1, 1000)",
            )
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val product = db.knownProductDao().observeAll().first().single()
        assertEquals("Queso", product.name)
        assertEquals(null, product.usualDays)
        db.close()
    }
    @Test
    fun `version 6 shares again the items with a picture taken on the phone`() = runTest {
        createVersion(6) {
            fun insert(syncId: String, image: String?) = execSQL(
                "INSERT INTO food_items (barcode, name, brand, imageUrl, packageSize, emoji, expiryDate, dateSource, " +
                    "location, quantity, addedAt, syncId, pendingSync, version) VALUES (NULL, ?, NULL, ?, NULL, '🍮', " +
                    "'2027-01-02', 'MANUAL', 'FRIDGE', 1, 1000, ?, 0, 3)",
                arrayOf(syncId, image, syncId),
            )
            insert("cream", "file:///data/images/crema.jpg")
            insert("milk", "https://images.openfoodfacts.org/leche.jpg")
            insert("cheese", null)
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val items = db.foodItemDao().observeAll().first().associateBy { it.syncId }
        assertEquals(true, items.getValue("cream").pendingSync)
        assertEquals(4L, items.getValue("cream").version)
        assertEquals(false, items.getValue("milk").pendingSync)
        assertEquals(false, items.getValue("cheese").pendingSync)
        db.close()
    }
}
