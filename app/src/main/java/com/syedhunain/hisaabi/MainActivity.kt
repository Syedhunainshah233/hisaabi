package com.syedhunain.hisaabi

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.syedhunain.hisaabi.ui.BottomNav
import com.syedhunain.hisaabi.ui.CashFormScreen
import com.syedhunain.hisaabi.ui.CashbookScreen
import com.syedhunain.hisaabi.ui.EntryScreen
import com.syedhunain.hisaabi.ui.HisaabiTheme
import com.syedhunain.hisaabi.ui.HomeScreen
import com.syedhunain.hisaabi.ui.KhataFormScreen
import com.syedhunain.hisaabi.ui.KhataScreen
import com.syedhunain.hisaabi.ui.LocalStr
import com.syedhunain.hisaabi.ui.LockScreen
import com.syedhunain.hisaabi.ui.ReportsScreen
import com.syedhunain.hisaabi.ui.RestoreDialog
import com.syedhunain.hisaabi.ui.SettingsScreen
import com.syedhunain.hisaabi.ui.Str
import com.syedhunain.hisaabi.ui.Tab
import com.syedhunain.hisaabi.ui.WelcomeScreen
import com.syedhunain.hisaabi.ui.findActivity
import com.syedhunain.hisaabi.util.Ads
import com.syedhunain.hisaabi.util.Bio
import com.syedhunain.hisaabi.util.GoogleDrive
import com.syedhunain.hisaabi.util.Reminders
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Cashbook : Screen
    data object Reports : Screen
    data object Settings : Screen
    data class KhataDetail(val id: Long) : Screen
    data class KhataForm(val id: Long?, val type: String? = null) : Screen
    data class CashForm(val isIn: Boolean, val id: Long?) : Screen
    data class EntryForm(val khataId: Long, val gave: Boolean, val txnId: Long?) : Screen
}

// FragmentActivity (not ComponentActivity) so the fingerprint prompt can be shown.
class MainActivity : FragmentActivity() {
    internal val vm: AppViewModel by viewModels()
    private var coldStart = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        coldStart = savedInstanceState == null
        enableEdgeToEdge()
        setContent {
            HisaabiTheme(dark = vm.prefs.dark) {
                CompositionLocalProvider(LocalStr provides Str(vm.prefs.romanUrdu)) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        App(vm)
                    }
                }
            }
        }
        Ads.start(this, vm.prefs)
        if (!Ads.isRobolectric) Reminders.schedule(this)
        readOpenRequest(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readOpenRequest(intent)
    }

    /** A due-date notification asks to open one khata. */
    private fun readOpenRequest(intent: Intent?) {
        val id = intent?.getLongExtra(Reminders.EXTRA_KHATA, -1L) ?: -1L
        if (id > 0) {
            vm.openKhataRequest = id
            intent?.removeExtra(Reminders.EXTRA_KHATA)
        }
    }

    override fun onStart() {
        super.onStart()
        // Ask for the PIN again if the app was in the background for more than 30 seconds.
        if (vm.lastStoppedAt > 0 && System.currentTimeMillis() - vm.lastStoppedAt > 30_000) {
            vm.unlocked = false
        }
        autoBackup()
        Ads.onAppStart(this, coldStart)
        coldStart = false
    }

    override fun onStop() {
        super.onStop()
        vm.lastStoppedAt = System.currentTimeMillis()
    }

    /** Once a day, back up quietly if the user is signed in and already gave permission. */
    private fun autoBackup() {
        if (Ads.isRobolectric) return
        val prefs = vm.prefs
        if (prefs.googleEmail.isEmpty()) return
        if (System.currentTimeMillis() - prefs.lastBackupAt < 24 * 60 * 60 * 1000L) return
        if (vm.khatas.value.isEmpty() && vm.txns.value.isEmpty()) return
        lifecycleScope.launch {
            runCatching {
                val result = GoogleDrive.authorize(this@MainActivity)
                val token = result.accessToken
                if (!result.hasResolution() && token != null) vm.backupSilently(token)
            }
        }
    }
}

@Composable
fun App(vm: AppViewModel) {
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val current = stack.last()
    val depth = stack.size

    val locked = vm.prefs.pinHash.isNotEmpty() && !vm.unlocked
    val welcome = !vm.prefs.seenWelcome

    // Status bar icons: dark on light screens, light on dark mode and on the green headers.
    val lightIcons = vm.prefs.dark || locked || welcome || current is Screen.KhataDetail
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { w ->
                WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = !lightIcons
                    isAppearanceLightNavigationBars = !vm.prefs.dark
                }
            }
        }
    }

    val ctx = LocalContext.current
    if (welcome) {
        WelcomeScreen(vm)
        return
    }

    val activity = ctx.findActivity()

    fun push(s: Screen) {
        stack.add(s)
    }

    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun replaceTop(s: Screen) {
        stack[stack.lastIndex] = s
    }

    fun tab(t: Tab) {
        val target = when (t) {
            Tab.KHATAY -> Screen.Home
            Tab.CASHBOOK -> Screen.Cashbook
            Tab.REPORTS -> Screen.Reports
            Tab.SETTINGS -> Screen.Settings
        }
        stack.clear()
        stack.add(target)
    }

    BackHandler(enabled = depth > 1 || current != Screen.Home) {
        if (depth > 1) pop() else tab(Tab.KHATAY)
    }

    RestoreDialog(vm)

    // Opened from a due-date notification: show that khata (switching business if needed).
    val openRequest = vm.openKhataRequest
    LaunchedEffect(openRequest) {
        if (openRequest != null) {
            vm.openKhataRequest = null
            val book = vm.bookOfKhata(openRequest)
            if (book != null) {
                if (book != vm.currentBookId) vm.selectBook(book)
                stack.clear()
                stack.add(Screen.Home)
                stack.add(Screen.KhataDetail(openRequest))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = current to depth,
        // While locked, hide the screen underneath from TalkBack too.
        modifier = if (locked) Modifier.clearAndSetSemantics { } else Modifier,
        transitionSpec = {
            val from = initialState.second
            val to = targetState.second
            when {
                to > from -> (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it / 8 } + fadeOut(tween(200)))
                to < from -> (slideInHorizontally(tween(300)) { -it / 8 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(200)))
                else -> fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            }
        },
        label = "nav",
    ) { (screen, _) ->
        when (screen) {
            Screen.Home -> HomeScreen(
                vm = vm,
                onOpen = { push(Screen.KhataDetail(it)) },
                onNew = { type -> push(Screen.KhataForm(null, type)) },
                bottomBar = { BottomNav(Tab.KHATAY) { tab(it) } },
            )
            Screen.Cashbook -> CashbookScreen(
                vm = vm,
                onAdd = { isIn -> push(Screen.CashForm(isIn, null)) },
                onOpen = { e -> push(Screen.CashForm(e.isIn, e.id)) },
                bottomBar = { BottomNav(Tab.CASHBOOK) { tab(it) } },
            )
            is Screen.CashForm -> CashFormScreen(
                vm = vm,
                initialIn = screen.isIn,
                entryId = screen.id,
                onBack = { pop() },
                onSaved = {
                    pop()
                    Ads.onBreak(activity, vm.prefs, "entry", every = 15)
                },
            )
            Screen.Reports -> ReportsScreen(
                vm = vm,
                onOpenKhata = { push(Screen.KhataDetail(it)) },
                bottomBar = { BottomNav(Tab.REPORTS) { tab(it) } },
            )
            Screen.Settings -> SettingsScreen(
                vm = vm,
                bottomBar = { BottomNav(Tab.SETTINGS) { tab(it) } },
            )
            is Screen.KhataDetail -> KhataScreen(
                vm = vm,
                khataId = screen.id,
                onBack = { pop() },
                onEdit = { push(Screen.KhataForm(screen.id)) },
                onEntry = { gave, txnId -> push(Screen.EntryForm(screen.id, gave, txnId)) },
            )
            is Screen.KhataForm -> KhataFormScreen(
                vm = vm,
                khataId = screen.id,
                initialType = screen.type,
                onBack = { pop() },
                onSaved = { id, isNew ->
                    if (isNew) {
                        replaceTop(Screen.KhataDetail(id))
                        Ads.onBreak(activity, vm.prefs, "new_khata", every = 5)
                    } else {
                        pop()
                    }
                },
            )
            is Screen.EntryForm -> EntryScreen(
                vm = vm,
                khataId = screen.khataId,
                initialGave = screen.gave,
                txnId = screen.txnId,
                onBack = { pop() },
                onSavedAndClosed = {
                    pop()
                    Ads.onBreak(activity, vm.prefs, "entry", every = 15)
                },
            )
        }
    }

    // PIN lock drawn on top of the open screen (not instead of it), so a half-filled entry or a
    // photo being taken is still there after unlocking.
    if (locked) {
        val act = ctx.findActivity() as? FragmentActivity
        val str = LocalStr.current
        val bio: (() -> Unit)? =
            if (vm.prefs.biometric && act != null && Bio.available(ctx)) {
                { Bio.prompt(act, str) { vm.unlocked = true } }
            } else null
        // Back on the lock screen leaves the app instead of moving the screens underneath.
        BackHandler { act?.moveTaskToBack(true) }
        LockScreen(check = { vm.prefs.checkPin(it) }, onUnlocked = { vm.unlocked = true }, onBio = bio)
    }
    }
}
