package com.syedhunain.hisaabi

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.syedhunain.hisaabi.data.AppDatabase
import com.syedhunain.hisaabi.data.Book
import com.syedhunain.hisaabi.data.CashEntry
import com.syedhunain.hisaabi.data.Khata
import com.syedhunain.hisaabi.data.Prefs
import com.syedhunain.hisaabi.data.Txn
import com.syedhunain.hisaabi.util.BackupData
import com.syedhunain.hisaabi.util.BackupInfo
import com.syedhunain.hisaabi.util.BackupJson
import com.syedhunain.hisaabi.util.DriveError
import com.syedhunain.hisaabi.util.GoogleDrive
import com.syedhunain.hisaabi.util.HisaabiWidget
import com.syedhunain.hisaabi.util.Photos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A khata plus its live balance. balance > 0: user will get; < 0: user will give. */
data class KhataItem(val khata: Khata, val balance: Long, val lastActivity: Long, val count: Int)

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()
    val prefs = Prefs(app)

    /** True once the PIN has been entered in this session. */
    var unlocked by mutableStateOf(false)
    var lastStoppedAt: Long = 0L

    /** A khata to open (from a due-date notification). */
    var openKhataRequest by mutableStateOf<Long?>(null)

    // ---------- Books (businesses) ----------

    private val bookId = MutableStateFlow(prefs.currentBook)

    val books: StateFlow<List<Book>> =
        dao.books().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The business being shown (falls back to the first one if the saved one was deleted). */
    val currentBook: StateFlow<Book?> =
        combine(books, bookId) { list, id -> list.firstOrNull { it.id == id } ?: list.firstOrNull() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val currentBookId: Long get() = currentBook.value?.id ?: bookId.value

    fun selectBook(id: Long) {
        prefs.selectBook(id)
        bookId.value = id
    }

    fun addBook(name: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = dao.insertBook(Book(name = name.trim(), createdAt = System.currentTimeMillis()))
            selectBook(id)
            onDone(id)
        }
    }

    fun renameBook(id: Long, name: String) {
        viewModelScope.launch { dao.renameBook(id, name.trim()) }
    }

    /** Deletes a business with all its khatas, entries and cashbook. The last one cannot be deleted. */
    fun deleteBook(id: Long) {
        viewModelScope.launch {
            val all = dao.booksOnce()
            if (all.size <= 1) return@launch
            val ids = dao.khatasOnce().filter { it.bookId == id }.map { it.id }.toSet()
            dao.allTxnsOnce().filter { it.khataId in ids }.forEach { Photos.delete(app, it.photo) }
            dao.deleteBook(id)
            selectBook(all.first { it.id != id }.id)
        }
    }

    // ---------- Khatas and entries (current book) ----------

    private val allKhatas = dao.khatas()
    private val allTxns = dao.allTxns()

    val txns: StateFlow<List<Txn>> =
        combine(allKhatas, allTxns, currentBook) { ks, ts, b ->
            val id = b?.id ?: bookId.value
            val ids = ks.filter { it.bookId == id }.map { it.id }.toSet()
            ts.filter { it.khataId in ids }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val khatas: StateFlow<List<KhataItem>> =
        combine(allKhatas, allTxns, currentBook) { ks, ts, b ->
            val id = b?.id ?: bookId.value
            val byKhata = ts.groupBy { it.khataId }
            ks.filter { it.bookId == id }.map { k ->
                val list = byKhata[k.id].orEmpty()
                KhataItem(
                    khata = k,
                    balance = list.sumOf { if (it.gave) it.amount else -it.amount },
                    lastActivity = maxOf(k.updatedAt, list.maxOfOrNull { it.date } ?: 0L),
                    count = list.size,
                )
            }.sortedByDescending { it.lastActivity }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cash: StateFlow<List<CashEntry>> =
        combine(dao.allCash(), currentBook) { cs, b ->
            val id = b?.id ?: bookId.value
            cs.filter { it.bookId == id }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Keep the home screen widget in step with the data.
        viewModelScope.launch {
            khatas.drop(1).collect { runCatching { HisaabiWidget.refresh(app) } }
        }
    }

    /** Opens a khata from a notification, switching to its business first. */
    suspend fun bookOfKhata(id: Long): Long? = dao.khata(id)?.bookId

    // ---------- Google Drive backup ----------

    enum class BackupResult { OK, NO_BACKUP, ERROR }

    /** True while a sign-in, backup or restore is running. */
    var cloudBusy by mutableStateOf(false)
        private set

    /** Google's reason for the last failed Drive call (null = no reason / network). */
    var lastCloudError by mutableStateOf<String?>(null)
        private set

    /** A backup found in Drive that the user may restore (shown as a dialog). */
    var restoreOffer by mutableStateOf<BackupInfo?>(null)
        private set
    private var offerToken: String? = null

    private suspend fun backupJson(): String =
        BackupJson.encode(BackupData(dao.booksOnce(), dao.khatasOnce(), dao.allTxnsOnce(), dao.allCashOnce()))

    /** After Google sign-in: save the account and look for an existing backup. */
    fun onSignedIn(token: String, lookForBackup: Boolean, onDone: (BackupResult) -> Unit) {
        viewModelScope.launch {
            cloudBusy = true
            try {
                val (email, name) = GoogleDrive.userInfo(token)
                prefs.setGoogleAccount(email, name)
                if (lookForBackup) {
                    val info = GoogleDrive.findBackup(token)
                    if (info != null) {
                        offerToken = token
                        restoreOffer = info
                    }
                }
                onDone(BackupResult.OK)
            } catch (e: Exception) {
                lastCloudError = (e as? DriveError)?.reason
                onDone(BackupResult.ERROR)
            } finally {
                cloudBusy = false
            }
        }
    }

    fun backupNow(token: String, onDone: (BackupResult) -> Unit) {
        viewModelScope.launch {
            cloudBusy = true
            try {
                GoogleDrive.upload(token, backupJson())
                prefs.markBackup(System.currentTimeMillis())
                onDone(BackupResult.OK)
            } catch (e: Exception) {
                lastCloudError = (e as? DriveError)?.reason
                onDone(BackupResult.ERROR)
            } finally {
                cloudBusy = false
            }
        }
    }

    /** Quiet daily backup (no UI). */
    suspend fun backupSilently(token: String) {
        runCatching {
            GoogleDrive.upload(token, backupJson())
            prefs.markBackup(System.currentTimeMillis())
        }
    }

    /** "Restore" button: find the backup, then ask the user to confirm. */
    fun findBackupToRestore(token: String, onDone: (BackupResult) -> Unit) {
        viewModelScope.launch {
            cloudBusy = true
            try {
                val info = GoogleDrive.findBackup(token)
                if (info == null) {
                    onDone(BackupResult.NO_BACKUP)
                } else {
                    offerToken = token
                    restoreOffer = info
                    onDone(BackupResult.OK)
                }
            } catch (e: Exception) {
                lastCloudError = (e as? DriveError)?.reason
                onDone(BackupResult.ERROR)
            } finally {
                cloudBusy = false
            }
        }
    }

    fun dismissRestore() {
        restoreOffer = null
        offerToken = null
    }

    fun confirmRestore(onDone: (BackupResult) -> Unit) {
        val info = restoreOffer ?: return
        val token = offerToken ?: return
        restoreOffer = null
        viewModelScope.launch {
            cloudBusy = true
            try {
                val d = BackupJson.decode(GoogleDrive.download(token, info.id))
                // Bill photos are not in the backup: forget names whose file is not on this phone.
                val txns = d.txns.map { t ->
                    if (t.photo.isNotBlank() && !Photos.file(app, t.photo).exists()) t.copy(photo = "") else t
                }
                dao.replaceAll(d.books, d.khatas, txns, d.cash, prefs.business)
                selectBook(d.books.firstOrNull()?.id ?: 1L)
                onDone(BackupResult.OK)
            } catch (e: Exception) {
                lastCloudError = (e as? DriveError)?.reason
                onDone(BackupResult.ERROR)
            } finally {
                offerToken = null
                cloudBusy = false
            }
        }
    }

    fun signOut() {
        prefs.clearGoogleAccount()
    }

    fun txnsFor(khataId: Long): Flow<List<Txn>> = dao.txnsFor(khataId)

    suspend fun txnsForOnce(khataId: Long): List<Txn> = dao.txnsForOnce(khataId)

    /** Khatas of the current business (for export). */
    suspend fun khatasOnce(): List<Khata> = dao.khatasOnce().filter { it.bookId == currentBookId }

    /** Entries of the current business, oldest first (for export). */
    suspend fun allTxnsOnce(): List<Txn> {
        val ids = khatasOnce().map { it.id }.toSet()
        return dao.allTxnsOnce().filter { it.khataId in ids }
    }

    /** Cashbook of the current business, oldest first (for export). */
    suspend fun cashOnce(): List<CashEntry> = dao.allCashOnce().filter { it.bookId == currentBookId }

    fun saveKhata(
        id: Long?,
        name: String,
        phone: String,
        type: String,
        address: String,
        note: String,
        opening: Long,
        openingGave: Boolean,
        onDone: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (id == null) {
                val newId = dao.insertKhata(
                    Khata(
                        name = name.trim(), phone = phone.trim(), type = type,
                        address = address.trim(), note = note.trim(),
                        createdAt = now, updatedAt = now, bookId = currentBookId,
                    )
                )
                if (opening > 0) {
                    dao.insertTxn(
                        Txn(khataId = newId, amount = opening, gave = openingGave, date = now, isOpening = true)
                    )
                }
                onDone(newId)
            } else {
                val old = dao.khata(id) ?: return@launch
                dao.updateKhata(
                    old.copy(
                        name = name.trim(), phone = phone.trim(), type = type,
                        address = address.trim(), note = note.trim(), updatedAt = now,
                    )
                )
                onDone(id)
            }
        }
    }

    fun deleteKhata(k: Khata, onDone: () -> Unit) {
        viewModelScope.launch {
            dao.txnsForOnce(k.id).forEach { Photos.delete(app, it.photo) }
            dao.deleteKhata(k)
            onDone()
        }
    }

    /** Sets (or clears, with null) the day a khata's money is due. */
    fun setDue(khataId: Long, due: Long?) {
        viewModelScope.launch { dao.setDue(khataId, due) }
    }

    /**
     * Saves an entry. [photo]: null keeps the current photo, "" removes it, a file name sets it.
     * A replaced or removed photo file is deleted.
     */
    fun saveTxn(
        existing: Txn?,
        khataId: Long,
        amount: Long,
        gave: Boolean,
        note: String,
        date: Long,
        photo: String? = null,
    ) {
        viewModelScope.launch {
            if (existing == null) {
                dao.insertTxn(
                    Txn(khataId = khataId, amount = amount, gave = gave, note = note.trim(), date = date, photo = photo ?: "")
                )
            } else {
                val newPhoto = photo ?: existing.photo
                if (existing.photo.isNotBlank() && existing.photo != newPhoto) Photos.delete(app, existing.photo)
                dao.updateTxn(existing.copy(amount = amount, gave = gave, note = note.trim(), date = date, photo = newPhoto))
            }
            dao.touch(khataId, System.currentTimeMillis())
        }
    }

    fun deleteTxn(t: Txn) {
        viewModelScope.launch {
            Photos.delete(app, t.photo)
            dao.deleteTxn(t)
        }
    }

    // ---------- Cashbook ----------

    fun saveCash(existing: CashEntry?, amount: Long, isIn: Boolean, category: String, note: String, date: Long) {
        viewModelScope.launch {
            if (existing == null) {
                dao.insertCash(
                    CashEntry(bookId = currentBookId, amount = amount, isIn = isIn, category = category, note = note.trim(), date = date)
                )
            } else {
                dao.updateCash(existing.copy(amount = amount, isIn = isIn, category = category, note = note.trim(), date = date))
            }
        }
    }

    fun deleteCash(c: CashEntry) {
        viewModelScope.launch { dao.deleteCash(c) }
    }
}
