package com.syedhunain.hisaabi.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.syedhunain.hisaabi.data.Khata

/** All app text in English and Roman Urdu. */
class Str(val romanUrdu: Boolean) {
    private fun t(en: String, ur: String) = if (romanUrdu) ur else en

    // Tabs
    val tabKhatay get() = t("Ledgers", "Khatay")
    val tabReports get() = t("Reports", "Hisaab")
    val tabSettings get() = t("Settings", "Settings")

    // Home
    val youWillGet get() = t("You will get", "Aap ne lene hain")
    val youWillGive get() = t("You will give", "Aap ne dene hain")
    val netBalance get() = t("Net balance", "Net baqi")
    val filterAll get() = t("All", "Sab")
    val filterGet get() = t("To get", "Lene hain")
    val filterGive get() = t("To give", "Dene hain")
    val settled get() = t("Settled", "Barabar")
    val newKhata get() = t("New Ledger", "Naya Khata")
    val searchHint get() = t("Search name or number", "Naam ya number talash karein")
    val searchOpen get() = t("Search", "Talash karein")
    val searchClose get() = t("Close search", "Talash band karein")
    val emptyHome get() = t(
        "No ledgers yet.\nTap \"New Ledger\" to add your first one.",
        "Abhi koi khata nahi.\n\"Naya Khata\" daba kar pehla khata banayein."
    )
    val noResults get() = t("Nothing found", "Kuch nahi mila")
    val today get() = t("Today", "Aaj")
    val yesterday get() = t("Yesterday", "Kal")
    fun entriesCount(n: Int) = t("$n entries", "$n entries")

    // Khata detail
    val gave get() = t("Gave", "Diya")
    val got get() = t("Got", "Liya")
    val colEntries get() = t("ENTRIES", "ENTRIES")
    val colGave get() = t("GAVE", "DIYA")
    val colGot get() = t("GOT", "LIYA")
    val noEntries get() = t(
        "No entries yet.\nUse Gave / Got below.",
        "Abhi koi entry nahi.\nNeeche Diya / Liya dabayein."
    )
    val reminder get() = t("Reminder", "Reminder")
    val pdfStatement get() = t("PDF Statement", "PDF Statement")
    val call get() = t("Call", "Call karein")
    val edit get() = t("Edit", "Badlein")
    val more get() = t("More options", "Mazeed options")
    val back get() = t("Back", "Wapas")
    val openingBalance get() = t("Opening balance", "Opening balance")
    fun noEntry(gave: Boolean) = if (gave) t("Gave", "Diya") else t("Got", "Liya")
    val deleteKhataTitle get() = t("Delete this ledger?", "Yeh khata delete karein?")
    val deleteKhataBody get() = t(
        "All entries of this ledger will be deleted. This cannot be undone.",
        "Is khate ki saari entries bhi mit jayengi. Yeh wapas nahi hoga."
    )
    val noPhone get() = t("No phone number saved", "Koi number save nahi")

    fun reminderMessage(name: String, amount: String, business: String): String =
        if (romanUrdu) {
            val who = if (business.isBlank()) "" else " $business ke"
            "Assalam o Alaikum $name,\nAap ki taraf$who $amount baqi hain. Meherbani kar ke jald ada kar dein.\nShukriya!"
        } else {
            val who = if (business.isBlank()) "" else " to $business"
            "Hello $name,\nA balance of $amount is pending$who. Kindly clear it at your earliest.\nThank you!"
        }

    // Entry form
    fun gaveTo(name: String) = t("Gave to $name", "$name ko diya")
    fun gotFrom(name: String) = t("Got from $name", "$name se liya")
    val amount get() = t("Amount", "Raqam")
    val date get() = t("Date", "Tareekh")
    val noteOptional get() = t("Note (optional)", "Note (optional)")
    val noteHint get() = t("e.g. mobile repair", "Jaise: mobile repair ka udhaar")
    val balanceAfter get() = t("Balance after this", "Is ke baad baqi")
    val save get() = t("Save", "Mehfooz Karein")
    val saved get() = t("Saved!", "Mehfooz ho gaya!")
    val delete get() = t("Delete", "Delete")
    val cancel get() = t("Cancel", "Cancel")
    val ok get() = t("OK", "Theek hai")
    val close get() = t("Close", "Band karein")
    val amountError get() = t("Enter an amount", "Raqam likhein")
    val deleteEntryTitle get() = t("Delete this entry?", "Yeh entry delete karein?")
    fun willGet(amount: String) = t("$amount to get", "$amount lene hain")
    fun willGive(amount: String) = t("$amount to give", "$amount dene hain")

    // Khata form
    val createKhata get() = t("Create Ledger", "Naya Khata Banayein")
    val editKhata get() = t("Edit Ledger", "Khata Badlein")
    val name get() = t("Name *", "Naam *")
    val nameError get() = t("Name is required", "Naam zaroori hai")
    val mobile get() = t("Mobile number", "Mobile number")
    val contacts get() = t("Contacts", "Contacts")
    val khataType get() = t("Ledger type", "Khate ki qism")
    val openingOptional get() = t("Opening balance (optional)", "Opening balance (optional)")
    val iWillGet get() = t("I will get", "Maine lene hain")
    val iWillGive get() = t("I will give", "Maine dene hain")
    val address get() = t("Address (optional)", "Address (optional)")
    val createBtn get() = t("Create Ledger", "Khata Banayein")

    fun typeLabel(type: String) = when (type) {
        Khata.TYPE_SUPPLIER -> t("Supplier", "Supplier")
        Khata.TYPE_FRIEND -> t("Friend / Family", "Dost / Rishtedar")
        Khata.TYPE_PERSONAL -> t("Personal", "Personal")
        else -> t("Customer", "Customer")
    }

    // Reports
    val periodDay get() = t("Day", "Roz")
    val periodWeek get() = t("Week", "Hafta")
    val periodMonth get() = t("Month", "Mahina")
    val cameIn get() = t("Received (Got)", "Aaya (Liya)")
    val wentOut get() = t("Paid (Gave)", "Gaya (Diya)")
    val periodNet get() = t("Net for this period", "Is dauraan ka farq")
    val lastSixMonths get() = t("Last 6 months", "Pichle 6 mahine")
    val legendIn get() = t("In", "Aaya")
    val legendOut get() = t("Out", "Gaya")
    val periodEntries get() = t("Entries in this period", "Is dauraan ki entries")
    val noPeriodEntries get() = t("No entries in this period", "Is dauraan koi entry nahi")
    val previous get() = t("Previous", "Pichla")
    val next get() = t("Next", "Agla")
    val exportExcel get() = t("Export (Excel/CSV)", "Excel / CSV Export")

    // Settings
    val backupTitle get() = t("Google Drive Backup", "Google Drive Backup")
    val backupBody get() = t(
        "Sign in with Google to back up to your own Drive. Coming in the next version.",
        "Google se login kar ke apni Drive mein backup. Agle version mein aa raha hai."
    )
    val comingSoon get() = t("Coming soon", "Jald aa raha hai")
    val sectionData get() = t("DATA", "DATA")
    val sectionApp get() = t("APP", "APP")
    val sectionAbout get() = t("ABOUT", "HAMARE BAARE MEIN")
    val language get() = t("Language", "Zubaan")
    val darkMode get() = t("Dark mode", "Dark mode")
    val pinLock get() = t("PIN lock", "PIN lock")
    val currency get() = t("Currency", "Currency")
    val businessName get() = t("Business name", "Business ka naam")
    val businessHint get() = t("Shown on PDF statements", "PDF statement pe upar aayega")
    val notSet get() = t("Not set", "Nahi rakha")
    val version get() = t("Version", "Version")
    val developer get() = t("Developer", "Developer")
    val supportTitle get() = t("Support the developer", "Developer ko support karein")
    val supportBody get() = t(
        "Like Hisaabi? You can support its development by sending any amount to:",
        "Hisaabi pasand aayi? Koi bhi raqam bhej kar developer ki madad karein:"
    )
    val copy get() = t("Copy", "Copy")
    val copied get() = t("Account number copied", "Account number copy ho gaya")
    val setPin get() = t("Set a 4-digit PIN", "4 hindson ka PIN rakhein")
    val newPin get() = t("New PIN", "Naya PIN")
    val confirmPin get() = t("Confirm PIN", "PIN dobara likhein")
    val pinMismatch get() = t("PINs must be 4 digits and match", "PIN 4 hindson ka aur dono ek jaise hon")
    val nothingToExport get() = t("Nothing to export yet", "Abhi export karne ko kuch nahi")

    // Google backup
    val signInGoogle get() = t("Sign in with Google", "Google se Login karein")
    val startWithoutLogin get() = t("Start without signing in", "Bina login ke shuru karein")
    val welcomePrivacy get() = t(
        "Signing in backs up your records to your own Google Drive. We have no server — your data is only yours.",
        "Login karne se aap ka hisaab aap ki apni Google Drive mein backup hota hai. Hamara koi server nahi — data sirf aap ka."
    )
    val backupSignedOutBody get() = t(
        "Sign in with Google to back up to your own Drive. On a new phone, sign in and your records come back.",
        "Google se login kar ke apni Drive mein backup rakhein. Naye phone pe login karein aur sara hisaab wapas."
    )
    val connected get() = t("Connected to Google Drive", "Google Drive se juda hua")
    val lastBackup get() = t("Last backup", "Aakhri backup")
    val never get() = t("Not yet", "Abhi tak nahi")
    val backupNow get() = t("Back up now", "Abhi Backup")
    val restoreRow get() = t("Restore from backup", "Data wapas laayein (Restore)")
    val signOut get() = t("Sign out", "Logout")
    val autoBackupNote get() = t("Backs up automatically once a day when you open the app.", "Din mein ek dafa app kholne par khud backup ho jata hai.")
    val backupDone get() = t("Backup saved to Google Drive", "Google Drive mein backup ho gaya")
    val restoreDone get() = t("Your records are back", "Aap ka hisaab wapas aa gaya")
    val noBackup get() = t("No backup found in this Google account", "Is Google account mein koi backup nahi mila")
    /** Error text for a failed backup/restore, using Google's reason when there is one. */
    fun cloudErrorFor(reason: String?): String = when (reason) {
        null -> cloudError
        "storageQuotaExceeded", "quotaExceeded" -> t(
            "Your Google storage is full, so the backup could not be saved. Free up space in Google Drive / Gmail / Photos and try again.",
            "Aap ki Google storage bhar gayi hai, is liye backup save nahi hua. Google Drive / Gmail / Photos mein jagah khaali kar ke dobara koshish karein."
        )
        "insufficientPermissions", "insufficientScopes", "ACCESS_TOKEN_SCOPE_INSUFFICIENT", "PERMISSION_DENIED" -> t(
            "Google did not give permission for Drive backup. Sign out, sign in again and tick the Google Drive permission.",
            "Google ne Drive backup ki ijazat nahi di. Sign out kar ke dobara sign in karein aur Google Drive wali ijazat par tick karein."
        )
        "authError", "UNAUTHENTICATED" -> t("Google sign-in expired. Please try again.", "Google login ki muddat khatam ho gayi. Dobara koshish karein.")
        "userRateLimitExceeded", "rateLimitExceeded", "RESOURCE_EXHAUSTED" -> t("Google is busy. Try again in a few minutes.", "Google abhi masroof hai. Kuch minute baad koshish karein.")
        else -> "$cloudError ($reason)"
    }
    val cloudError get() = t("Could not reach Google. Check internet and try again.", "Google se rabta nahi hua. Internet check kar ke dobara koshish karein.")
    val signInFailed get() = t("Google sign-in was cancelled", "Google login nahi hua")
    val backupFound get() = t("Backup found!", "Backup mil gaya!")
    fun backupFoundBody(date: String) = t("A Hisaabi backup from $date is in your Google Drive.", "Aap ki Google Drive mein $date ka Hisaabi backup mojood hai.")
    val restoreWarning get() = t(
        "Restoring replaces the records on this phone with the backup.",
        "Restore karne se is phone ka maujooda hisaab backup se badal jayega."
    )
    val restoreNow get() = t("Restore", "Wapas laayein")
    val notNow get() = t("Not now", "Abhi nahi")

    // Ads
    val adsOffTitle get() = t("Remove ads for 1 day", "1 din ke liye ads band karein")
    fun adsOffBody(done: Int, total: Int) =
        t("Watch $total video ads ($done/$total watched)", "$total video ads dekhein ($done/$total dekh liye)")
    fun adsOffUntil(time: String) = t("Ads off until $time", "Ads band hain: $time tak")
    val adsOffDone get() = t("Thanks! No ads for 1 day", "Shukriya! 1 din tak koi ad nahi")
    fun adsOffProgress(done: Int, left: Int) =
        t("$done watched. $left more for a day without ads", "$done dekh li. $left aur dekhein, phir 1 din ads band")
    val adNotReady get() = t("Video not available right now, try later", "Abhi video nahi mili, thori der baad koshish karein")

    // Lock
    val enterPin get() = t("Enter your PIN", "Apna PIN darj karein")
    val wrongPin get() = t("Wrong PIN, try again", "Ghalat PIN, dobara koshish karein")
    val deleteDigit get() = t("Delete digit", "Aakhri hindsa mitayein")

    // Tabs (1.2)
    val tabCashbook get() = t("Cashbook", "Cashbook")

    // Customer / supplier tabs on home
    val typeAll get() = t("All", "Sab")
    val typeCustomers get() = t("Customers", "Customers")
    val typeSuppliers get() = t("Suppliers", "Suppliers")
    val typeOthers get() = t("Others", "Doosre")

    // Businesses (books)
    val defaultBook get() = t("My Business", "Mera Business")
    fun bookLabel(name: String) = name.ifBlank { defaultBook }
    val switchBusiness get() = t("Switch business", "Business badlein")
    val businesses get() = t("Your businesses", "Aap ke business")
    val addBusiness get() = t("Add new business", "Naya business banayein")
    val newBusinessName get() = t("New business name", "Naye business ka naam")
    val deleteBusiness get() = t("Delete this business", "Yeh business delete karein")
    fun deleteBusinessTitle(name: String) = t("Delete \"$name\"?", "\"$name\" delete karein?")
    val deleteBusinessBody get() = t(
        "All ledgers, entries and cashbook of this business will be deleted. This cannot be undone.",
        "Is business ke saare khatay, entries aur cashbook mit jayenge. Yeh wapas nahi hoga."
    )

    // Due dates and reminders
    val dueDate get() = t("Reminder date (optional)", "Yaad-dehani ki tareekh (optional)")
    val setDueDate get() = t("Set due date", "Wapsi ki tareekh rakhein")
    fun dueOn(date: String) = t("Due: $date", "Wapsi: $date")
    val dueToday get() = t("Due today", "Aaj wapsi")
    fun overdue(date: String) = t("Overdue: $date", "Tareekh guzar gayi: $date")
    val removeDate get() = t("Remove", "Hatayein")
    val noDate get() = t("Not set", "Nahi rakhi")
    val dueChannel get() = t("Payment reminders", "Wapsi ki yaad-dehani")
    val dueTodayTitle get() = t("Payment due today", "Aaj wapsi ka din hai")
    val dueOverdueTitle get() = t("Payment overdue", "Wapsi ki tareekh guzar gayi")
    fun dueGetText(name: String, amount: String) = t("You will get $amount from $name", "$name se $amount lene hain")
    fun dueGiveText(name: String, amount: String) = t("You have to give $amount to $name", "$name ko $amount dene hain")

    // Fingerprint
    val fingerprint get() = t("Fingerprint / face unlock", "Fingerprint / face se kholein")
    val bioSubtitle get() = t("Unlock Hisaabi", "Hisaabi kholein")
    val usePin get() = t("Use PIN", "PIN use karein")
    val unlockFingerprint get() = t("Unlock with fingerprint", "Fingerprint se kholein")

    // Calculator
    fun calcResult(v: String) = "= $v"
    val calcError get() = t("Check the sum", "Hisaab theek karein")
    val clear get() = t("Clear", "Saaf karein")

    // Bill photo
    val billPhoto get() = t("Bill photo (optional)", "Bill ki photo (optional)")
    val camera get() = t("Camera", "Camera")
    val gallery get() = t("Gallery", "Gallery")
    val removePhoto get() = t("Remove photo", "Photo hatayein")
    val photoFailed get() = t("Could not add the photo", "Photo nahi lag saki")
    val hasPhoto get() = t("Has bill photo", "Bill ki photo hai")

    // Statement with dates
    val statementRange get() = t("Statement for", "Statement kis dauraan ki?")
    val rangeAll get() = t("Full ledger", "Poora khata")
    val rangeThisMonth get() = t("This month", "Is mahine")
    val rangeLastMonth get() = t("Last month", "Pichle mahine")
    val rangeCustom get() = t("Choose dates", "Apni tareekhein chunein")
    val broughtForward get() = t("Previous balance", "Pichla baqi")
    val makePdf get() = t("Make PDF", "PDF banayein")

    // Cashbook
    val cashIn get() = t("Cash In", "Cash Aaya")
    val cashOut get() = t("Cash Out", "Cash Gaya")
    val cashInHand get() = t("Cash in hand", "Galle mein")
    val todayIn get() = t("In", "Aaya")
    val todayOut get() = t("Out", "Gaya")
    val noCashEntries get() = t(
        "No cash entries on this day.\nUse Cash In / Cash Out below.",
        "Is din koi cash entry nahi.\nNeeche Cash Aaya / Cash Gaya dabayein."
    )
    val category get() = t("Category", "Qism")
    val cashNoteHint get() = t("e.g. shop rent for December", "Jaise: December ka kiraya")
    val deleteCashTitle get() = t("Delete this cash entry?", "Yeh cash entry delete karein?")
    fun catLabel(key: String) = when (key) {
        "SALE" -> t("Sale", "Sale (Bikri)")
        "PAYMENT" -> t("Payment received", "Payment aayi")
        "OTHER_IN" -> t("Other", "Doosra")
        "STOCK" -> t("Stock / goods", "Maal / Saman")
        "RENT" -> t("Rent", "Kiraya")
        "BILLS" -> t("Electricity / bills", "Bijli / Bill")
        "SALARY" -> t("Salary", "Tankhwah")
        "TRANSPORT" -> t("Transport", "Transport / Gaari")
        "FOOD" -> t("Food / tea", "Khana / Chai")
        else -> t("Other", "Doosra")
    }

    // Expenses in reports
    val expensesTitle get() = t("Cashbook & expenses", "Cashbook aur kharcha")
    val expenses get() = t("Expenses (cash out)", "Kharcha (cash gaya)")
    val cashInPeriod get() = t("Cash in", "Cash aaya")
    val noExpenses get() = t("No cashbook entries in this period", "Is dauraan cashbook mein koi entry nahi")

    // Notifications permission
    val allowNotifications get() = t("Allow notifications to get due-date reminders", "Yaad-dehani ke liye notifications allow karein")

    // Misc
    val noApp get() = t("No app found for this", "Is kaam ke liye koi app nahi mili")
    val tagline get() = t("Your money, clearly counted.", "Aap ka lena dena, saaf aur mehfooz.")
}

val LocalStr = staticCompositionLocalOf { Str(true) }
