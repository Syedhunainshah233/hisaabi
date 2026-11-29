package com.syedhunain.hisaabi.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * One business (book). A user can keep several shops in one app; every khata and cash entry
 * belongs to one book. A blank name means "not named yet" (PDFs then show "Hisaabi").
 */
@Entity(tableName = "book")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

/** One ledger (khata) — a person or business the user deals with. */
@Entity(tableName = "khata")
data class Khata(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val type: String = TYPE_CUSTOMER,
    val address: String = "",
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "1") val bookId: Long = 1,
    /** Day the money should come back (or be paid); start of that day, local time. */
    val dueDate: Long? = null,
) {
    companion object {
        const val TYPE_CUSTOMER = "CUSTOMER"
        const val TYPE_SUPPLIER = "SUPPLIER"
        const val TYPE_FRIEND = "FRIEND"
        const val TYPE_PERSONAL = "PERSONAL"
    }
}

/**
 * One money movement in a khata.
 * gave = true  -> "Diya": user gave money, so the other side owes more (balance goes up).
 * gave = false -> "Liya": user received money (balance goes down).
 * Amount is whole rupees. [photo] is a file name in the app's private photos folder ("" = none).
 */
@Entity(tableName = "txn", indices = [Index("khataId")])
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val khataId: Long,
    val amount: Long,
    val gave: Boolean,
    val note: String = "",
    val date: Long,
    val isOpening: Boolean = false,
    @ColumnInfo(defaultValue = "''") val photo: String = "",
)

/** Cashbook entry: money into (isIn) or out of the shop's cash box. Cash out with a category = expense. */
@Entity(tableName = "cash", indices = [Index("bookId")])
data class CashEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val amount: Long,
    val isIn: Boolean,
    val category: String,
    val note: String = "",
    val date: Long,
)

object CashCat {
    val IN = listOf("SALE", "PAYMENT", "OTHER_IN")
    val OUT = listOf("STOCK", "RENT", "BILLS", "SALARY", "TRANSPORT", "FOOD", "OTHER")
}

@Dao
abstract class HisaabDao {
    // ---------- Books ----------
    @Query("SELECT * FROM book ORDER BY id")
    abstract fun books(): Flow<List<Book>>

    @Query("SELECT * FROM book ORDER BY id")
    abstract suspend fun booksOnce(): List<Book>

    @Insert
    abstract suspend fun insertBook(b: Book): Long

    @Query("UPDATE book SET name = :name WHERE id = :id")
    abstract suspend fun renameBook(id: Long, name: String)

    @Query("DELETE FROM book WHERE id = :id")
    abstract suspend fun deleteBookRow(id: Long)

    @Query("DELETE FROM txn WHERE khataId IN (SELECT id FROM khata WHERE bookId = :bookId)")
    abstract suspend fun deleteTxnsOfBook(bookId: Long)

    @Query("DELETE FROM khata WHERE bookId = :bookId")
    abstract suspend fun deleteKhatasOfBook(bookId: Long)

    @Query("DELETE FROM cash WHERE bookId = :bookId")
    abstract suspend fun deleteCashOfBook(bookId: Long)

    @Transaction
    open suspend fun deleteBook(id: Long) {
        deleteTxnsOfBook(id)
        deleteKhatasOfBook(id)
        deleteCashOfBook(id)
        deleteBookRow(id)
    }

    // ---------- Khatas and entries ----------
    @Query("SELECT * FROM khata")
    abstract fun khatas(): Flow<List<Khata>>

    @Query("SELECT * FROM khata WHERE id = :id")
    abstract suspend fun khata(id: Long): Khata?

    @Query("SELECT * FROM txn ORDER BY date DESC, id DESC")
    abstract fun allTxns(): Flow<List<Txn>>

    @Query("SELECT * FROM txn WHERE khataId = :khataId ORDER BY date DESC, id DESC")
    abstract fun txnsFor(khataId: Long): Flow<List<Txn>>

    @Query("SELECT * FROM txn WHERE khataId = :khataId ORDER BY date ASC, id ASC")
    abstract suspend fun txnsForOnce(khataId: Long): List<Txn>

    @Query("SELECT * FROM txn ORDER BY date ASC, id ASC")
    abstract suspend fun allTxnsOnce(): List<Txn>

    @Query("SELECT * FROM khata")
    abstract suspend fun khatasOnce(): List<Khata>

    @Insert
    abstract suspend fun insertKhata(k: Khata): Long

    @Update
    abstract suspend fun updateKhata(k: Khata)

    @Delete
    abstract suspend fun deleteKhataRow(k: Khata)

    @Query("DELETE FROM txn WHERE khataId = :khataId")
    abstract suspend fun deleteTxnsFor(khataId: Long)

    @Transaction
    open suspend fun deleteKhata(k: Khata) {
        deleteTxnsFor(k.id)
        deleteKhataRow(k)
    }

    @Query("UPDATE khata SET dueDate = :due WHERE id = :id")
    abstract suspend fun setDue(id: Long, due: Long?)

    @Insert
    abstract suspend fun insertTxn(t: Txn): Long

    @Update
    abstract suspend fun updateTxn(t: Txn)

    @Delete
    abstract suspend fun deleteTxn(t: Txn)

    // ---------- Cashbook ----------
    @Query("SELECT * FROM cash ORDER BY date DESC, id DESC")
    abstract fun allCash(): Flow<List<CashEntry>>

    @Query("SELECT * FROM cash ORDER BY date ASC, id ASC")
    abstract suspend fun allCashOnce(): List<CashEntry>

    @Insert
    abstract suspend fun insertCash(c: CashEntry): Long

    @Update
    abstract suspend fun updateCash(c: CashEntry)

    @Delete
    abstract suspend fun deleteCash(c: CashEntry)

    // ---------- Restore ----------
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertBooks(list: List<Book>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertKhatas(list: List<Khata>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTxns(list: List<Txn>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCashList(list: List<CashEntry>)

    @Query("DELETE FROM txn")
    abstract suspend fun deleteAllTxns()

    @Query("DELETE FROM khata")
    abstract suspend fun deleteAllKhatas()

    @Query("DELETE FROM cash")
    abstract suspend fun deleteAllCash()

    @Query("DELETE FROM book")
    abstract suspend fun deleteAllBooks()

    /** Restore: replace everything on the phone with the backup's data. Keeps at least one book. */
    @Transaction
    open suspend fun replaceAll(
        books: List<Book>,
        khatas: List<Khata>,
        txns: List<Txn>,
        cash: List<CashEntry>,
        defaultBookName: String = "",
    ) {
        deleteAllTxns()
        deleteAllKhatas()
        deleteAllCash()
        deleteAllBooks()
        val bookList = books.ifEmpty { listOf(Book(id = 1, name = defaultBookName, createdAt = System.currentTimeMillis())) }
        insertBooks(bookList)
        insertKhatas(khatas)
        insertTxns(txns)
        insertCashList(cash)
    }

    @Query("UPDATE khata SET updatedAt = :time WHERE id = :id")
    abstract suspend fun touch(id: Long, time: Long)
}

@Database(entities = [Book::class, Khata::class, Txn::class, CashEntry::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): HisaabDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** Name for the first book: the business name the user set in version 1, if any. */
        private fun firstBookName(context: Context): String =
            context.getSharedPreferences("hisaabi_prefs", Context.MODE_PRIVATE).getString("business", "") ?: ""

        /** 1.1.x -> 1.2: books (multi business), due dates, bill photos and the cashbook. */
        fun migration1to2(context: Context) = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `book` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL(
                    "INSERT OR IGNORE INTO `book` (`id`, `name`, `createdAt`) VALUES (1, ?, ?)",
                    arrayOf<Any?>(firstBookName(context), System.currentTimeMillis()),
                )
                db.execSQL("ALTER TABLE `khata` ADD COLUMN `bookId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `khata` ADD COLUMN `dueDate` INTEGER")
                db.execSQL("ALTER TABLE `txn` ADD COLUMN `photo` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS `cash` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `isIn` INTEGER NOT NULL, `category` TEXT NOT NULL, `note` TEXT NOT NULL, `date` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_bookId` ON `cash` (`bookId`)")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hisaabi.db"
                )
                    .addMigrations(migration1to2(context.applicationContext))
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "INSERT OR IGNORE INTO `book` (`id`, `name`, `createdAt`) VALUES (1, ?, ?)",
                                arrayOf<Any?>(firstBookName(context.applicationContext), System.currentTimeMillis()),
                            )
                        }
                    })
                    .build().also { instance = it }
            }

        /** Tests only: forget the open database so the next test gets a fresh one. */
        fun resetForTests() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
