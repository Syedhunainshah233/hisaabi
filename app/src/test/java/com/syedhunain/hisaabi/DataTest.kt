package com.syedhunain.hisaabi

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.syedhunain.hisaabi.data.AppDatabase
import com.syedhunain.hisaabi.data.Book
import com.syedhunain.hisaabi.data.CashEntry
import com.syedhunain.hisaabi.data.Khata
import com.syedhunain.hisaabi.data.Txn
import com.syedhunain.hisaabi.util.BackupData
import com.syedhunain.hisaabi.util.BackupJson
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DataTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    @After
    fun close() = AppDatabase.resetForTests()

    /** A phone with version 1.1.x data must keep every khata and entry after updating. */
    @Test
    fun migratesVersion1Database() = runBlocking {
        AppDatabase.resetForTests()
        val file = ctx.getDatabasePath("hisaabi.db")
        file.parentFile?.mkdirs()
        file.delete()
        ctx.getSharedPreferences("hisaabi_prefs", 0).edit().putString("business", "Raza Store").commit()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `khata` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `type` TEXT NOT NULL, `address` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `txn` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `khataId` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `gave` INTEGER NOT NULL, `note` TEXT NOT NULL, `date` INTEGER NOT NULL, `isOpening` INTEGER NOT NULL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_txn_khataId` ON `txn` (`khataId`)")
            db.execSQL("INSERT INTO khata VALUES (7, 'Ahmed', '0300', 'CUSTOMER', '', '', 1, 2)")
            db.execSQL("INSERT INTO txn VALUES (3, 7, 5000, 1, 'udhaar', 10, 0)")
            db.version = 1
        }

        val dao = AppDatabase.get(ctx).dao()
        val books = dao.booksOnce()
        assertEquals(1, books.size)
        assertEquals("Raza Store", books[0].name)
        val k = dao.khatasOnce().single()
        assertEquals("Ahmed", k.name)
        assertEquals(1L, k.bookId)
        assertNull(k.dueDate)
        val t = dao.allTxnsOnce().single()
        assertEquals(5000L, t.amount)
        assertEquals("", t.photo)
        assertEquals(0, dao.allCashOnce().size)
    }

    @Test
    fun freshDatabaseHasOneBook() = runBlocking {
        AppDatabase.resetForTests()
        ctx.getDatabasePath("hisaabi.db").delete()
        assertEquals(1, AppDatabase.get(ctx).dao().booksOnce().size)
    }

    @Test
    fun backupRoundTrip() {
        val d = BackupData(
            books = listOf(Book(1, "Shop A", 5), Book(2, "Shop B", 6)),
            khatas = listOf(Khata(id = 4, name = "Ali", createdAt = 1, updatedAt = 2, bookId = 2, dueDate = 99)),
            txns = listOf(Txn(id = 9, khataId = 4, amount = 700, gave = true, date = 3, photo = "bill_1.jpg")),
            cash = listOf(CashEntry(id = 1, bookId = 2, amount = 300, isIn = false, category = "RENT", note = "x", date = 4)),
        )
        assertEquals(d, BackupJson.decode(BackupJson.encode(d)))
    }

    @Test
    fun oldBackupStillRestores() {
        val v1 = """{"app":"hisaabi","format":1,"khatas":[{"id":1,"name":"Ali","phone":"","type":"CUSTOMER","address":"","note":"","createdAt":1,"updatedAt":2}],"txns":[{"id":1,"khataId":1,"amount":50,"gave":true,"note":"","date":3,"isOpening":false}]}"""
        val d = BackupJson.decode(v1)
        assertEquals(0, d.books.size)
        assertEquals(1L, d.khatas.single().bookId)
        assertNull(d.khatas.single().dueDate)
        assertEquals("", d.txns.single().photo)
    }
}
