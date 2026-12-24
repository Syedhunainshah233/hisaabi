package com.syedhunain.hisaabi.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syedhunain.hisaabi.AppViewModel
import com.syedhunain.hisaabi.data.CashCat
import com.syedhunain.hisaabi.data.CashEntry
import com.syedhunain.hisaabi.util.BannerAd
import com.syedhunain.hisaabi.util.Calc
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Daily cash box: what came in, what went out, and how much is in the galla. */
@Composable
fun CashbookScreen(
    vm: AppViewModel,
    onAdd: (isIn: Boolean) -> Unit,
    onOpen: (CashEntry) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val s = LocalStr.current
    val ext = LocalExt.current
    val cur = vm.prefs.currency
    val all by vm.cash.collectAsState()
    val book by vm.currentBook.collectAsState()

    var offset by rememberSaveable { mutableIntStateOf(0) }
    val day = LocalDate.now().plusDays(offset.toLong())
    val start = Fmt.dayStart(day)
    val end = Fmt.dayStart(day.plusDays(1))
    val dayEntries = all.filter { it.date >= start && it.date < end }
    val dayIn = dayEntries.filter { it.isIn }.sumOf { it.amount }
    val dayOut = dayEntries.filter { !it.isIn }.sumOf { it.amount }
    val inHand = all.filter { it.date < end }.sumOf { if (it.isIn) it.amount else -it.amount }
    val label = when (offset) {
        0 -> s.today
        -1 -> s.yesterday
        else -> day.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                Row(
                    Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BigActionButton(s.cashOut, ext.redButton, up = false, modifier = Modifier.weight(1f)) { onAdd(false) }
                    BigActionButton(s.cashIn, ext.greenButton, up = true, modifier = Modifier.weight(1f)) { onAdd(true) }
                }
                BannerAd(vm.prefs)
                bottomBar()
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 16.dp, bottom = pad.calculateBottomPadding() + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(s.tabCashbook, style = MaterialTheme.typography.headlineSmall)
                    Text(s.bookLabel(book?.name ?: ""), fontSize = 13.sp, color = ext.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            item(key = "day") {
                Row(
                    Modifier
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { offset -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = s.previous)
                    }
                    AnimatedContent(
                        targetState = label,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        modifier = Modifier.weight(1f),
                        label = "cashDay",
                    ) { l ->
                        Text(l, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                    }
                    IconButton(onClick = { offset += 1 }, enabled = offset < 0) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = s.next)
                    }
                }
            }
            item(key = "summary") {
                Column(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ext.header)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.cashInHand, fontSize = 13.sp, color = Brand.Mint)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val color = if (inHand >= 0) Brand.GoldLight else Color(0xFFFFB4B6)
                            if (inHand < 0) {
                                Text("– ", style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp), color = color)
                            }
                            AnimatedMoney(inHand, cur, MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp), color)
                        }
                    }
                    HorizontalDivider(color = Brand.Ivory.copy(alpha = 0.2f))
                    Row {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("$label · ${s.todayIn}", fontSize = 12.sp, color = Brand.Mint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("+ " + Fmt.money(dayIn, cur), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Brand.Ivory)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("$label · ${s.todayOut}", fontSize = 12.sp, color = Brand.Mint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("− " + Fmt.money(dayOut, cur), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Brand.Ivory)
                        }
                    }
                }
            }
            if (dayEntries.isEmpty()) {
                item(key = "empty") {
                    Text(
                        s.noCashEntries, color = ext.muted, textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                    )
                }
            }
            if (dayEntries.isNotEmpty()) item(key = "entries") {
                // One block so the rows join into a single card (LazyColumn spacing would split them).
                Column(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    dayEntries.forEachIndexed { index, e ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .bounceClick { onOpen(e) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    s.catLabel(e.category), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    (if (e.note.isNotBlank()) e.note + " · " else "") + Fmt.dateTimeShort(e.date),
                                    fontSize = 12.sp, color = ext.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                (if (e.isIn) "+ " else "− ") + Fmt.money(e.amount, cur),
                                color = if (e.isIn) ext.green else ext.red,
                                fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                            )
                        }
                        if (index != dayEntries.lastIndex) HorizontalDivider(color = ext.divider)
                    }
                }
            }
        }
    }
}

/** Add or edit one cashbook entry (cash in or out, with a category). */
@Composable
fun CashFormScreen(
    vm: AppViewModel,
    initialIn: Boolean,
    entryId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val s = LocalStr.current
    val ext = LocalExt.current
    val cur = vm.prefs.currency
    val all by vm.cash.collectAsState()
    val existing = entryId?.let { id -> all.firstOrNull { it.id == id } }

    var isIn by rememberSaveable { mutableStateOf(initialIn) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(if (initialIn) CashCat.IN.first() else CashCat.OUT.first()) }
    var note by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var loaded by rememberSaveable { mutableStateOf(entryId == null) }
    var showError by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            isIn = existing.isIn
            amountText = existing.amount.toString()
            category = existing.category
            note = existing.note
            date = existing.date
            loaded = true
        }
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (entryId == null) {
            delay(300)
            runCatching { focus.requestFocus() }
        }
    }

    val amount = Calc.eval(amountText) ?: 0L
    val isSum = Calc.hasOp(amountText)
    val accent = if (isIn) ext.green else ext.red
    val categories = if (isIn) CashCat.IN else CashCat.OUT

    if (showPicker) {
        DatePickDialog(
            initial = date,
            onPick = { day ->
                val time = Fmt.zdt(date).toLocalTime()
                date = day.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            },
            onDismiss = { showPicker = false },
        )
    }
    if (askDelete && existing != null) {
        ConfirmDialog(
            title = s.deleteCashTitle, body = null, confirm = s.delete,
            onConfirm = { vm.deleteCash(existing); onBack() },
            onDismiss = { askDelete = false },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.Close, contentDescription = s.close) }
            Text(if (isIn) s.cashIn else s.cashOut, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (existing != null) {
                IconButton(onClick = { askDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = ext.red)
                }
            }
        }

        BannerAd(vm.prefs, Modifier.padding(top = 4.dp))


        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CashToggle(s.cashOut, !isIn, ext.red, ext.redSoft, Modifier.weight(1f)) {
                    if (isIn) { isIn = false; category = CashCat.OUT.first() }
                }
                CashToggle(s.cashIn, isIn, ext.green, ext.greenSoft, Modifier.weight(1f)) {
                    if (!isIn) { isIn = true; category = CashCat.IN.first() }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(s.amount, fontSize = 13.sp, color = ext.muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(cur, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = ext.muted)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        // Cursor always at the end, so a + − × ÷ key never splits a number.
                        value = TextFieldValue(amountText, TextRange(amountText.length)),
                        onValueChange = { v ->
                            val c = Calc.clean(v.text)
                            amountText = if (Calc.hasOp(c)) c else c.take(11)
                            showError = false
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = if (amountText.length > 9) 30.sp else 46.sp, fontWeight = FontWeight.Bold, color = accent),
                        cursorBrush = SolidColor(accent),
                        visualTransformation = if (isSum) VisualTransformation.None else ThousandsTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .width(220.dp)
                            .focusRequester(focus),
                        decorationBox = { inner ->
                            Box {
                                if (amountText.isEmpty()) {
                                    Text("0", fontSize = 46.sp, fontWeight = FontWeight.Bold, color = accent.copy(alpha = 0.3f))
                                }
                                inner()
                            }
                        },
                    )
                }
                Box(
                    Modifier
                        .width(240.dp)
                        .height(2.dp)
                        .background(accent)
                )
                if (isSum) {
                    val v = Calc.eval(amountText)
                    Text(
                        if (v != null) s.calcResult(Fmt.money(v, cur)) else s.calcError,
                        fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        color = if (v != null) accent else ext.muted,
                    )
                }
                if (showError) Text(s.amountError, fontSize = 13.sp, color = ext.red)
                CalcKeys(
                    onKey = { k -> amountText = Calc.press(amountText, k); showError = false },
                    onEquals = { Calc.eval(amountText)?.let { amountText = it.toString() } },
                    onClear = { amountText = "" },
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth(),
                )
            }

            SectionLabel(s.category, Modifier.padding(start = 4.dp, bottom = 8.dp))
            categories.chunked(2).forEach { row ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { c ->
                        CashToggle(
                            s.catLabel(c), category == c, MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f),
                        ) { category = c }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Column(
                Modifier
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showPicker = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(s.date, fontSize = 12.sp, color = ext.muted)
                        Text(Fmt.dateTime(date), fontSize = 15.sp)
                    }
                }
                HorizontalDivider(color = ext.divider)
                Row(
                    Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(80) },
                        label = { Text(s.noteOptional) },
                        placeholder = { Text(s.cashNoteHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        Row(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brand.Emerald)
                .bounceClick {
                    if (amount <= 0) {
                        showError = true
                    } else if (!saving) {
                        saving = true
                        vm.saveCash(existing, amount, isIn, category, note, date)
                        onSaved()
                    }
                }
                .height(56.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Brand.GoldLight)
            Spacer(Modifier.width(10.dp))
            Text(s.save, color = Brand.Ivory, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CashToggle(label: String, selected: Boolean, color: Color, soft: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) soft else MaterialTheme.colorScheme.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) color else MaterialTheme.colorScheme.outline, shape)
            .bounceClick(onClick = onClick)
            .height(46.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            textAlign = TextAlign.Center,
            color = if (selected) color else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}
