package com.syedhunain.hisaabi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.syedhunain.hisaabi.util.Calc
import com.syedhunain.hisaabi.util.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syedhunain.hisaabi.R

/** Click with a small spring "press" bounce. */
fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounce",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = ripple(), enabled = enabled, onClick = onClick)
}

/** Money that counts up from 0 to its value. */
@Composable
fun AnimatedMoney(
    value: Long,
    currency: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) {
        anim.animateTo(value.toFloat(), tween(durationMillis = 750, easing = FastOutSlowInEasing))
    }
    val shown = if (anim.isRunning) anim.value.toLong() else value
    // Size is picked from the final value so the text does not jump while counting.
    val len = Fmt.money(value, currency).length
    val base = style.fontSize
    val size = when {
        !base.isSp -> base
        len >= 14 -> base * 0.72f
        len >= 12 -> base * 0.84f
        else -> base
    }
    Text(
        Fmt.money(shown, currency),
        style = style.copy(fontSize = size),
        color = color,
        modifier = modifier,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Fade + slide in when first shown; small stagger by index. */
@Composable
fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false) }
    LaunchedEffect(Unit) { state.targetState = true }
    val delay = index.coerceAtMost(8) * 35
    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(tween(280, delayMillis = delay)) +
            slideInVertically(tween(320, delayMillis = delay)) { it / 3 },
    ) {
        content()
    }
}

@Composable
fun Avatar(name: String, size: Dp = 44.dp, bg: Color = LocalExt.current.avatarBg, fg: Color = LocalExt.current.avatarFg) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            Fmt.initials(name),
            color = fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.36f).sp,
        )
    }
}

@Composable
fun Logo(size: Dp, corner: Dp) {
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = null,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner)),
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.6.sp,
        modifier = modifier,
    )
}

/** Simple two/three-option pill switch. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = if (options.size > 3) 12.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

enum class Tab { KHATAY, CASHBOOK, REPORTS, SETTINGS }

@Composable
fun BottomNav(current: Tab, onSelect: (Tab) -> Unit) {
    val s = LocalStr.current
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        NavigationBarItem(
            selected = current == Tab.KHATAY, onClick = { onSelect(Tab.KHATAY) },
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text(s.tabKhatay) }, colors = colors,
        )
        NavigationBarItem(
            selected = current == Tab.CASHBOOK, onClick = { onSelect(Tab.CASHBOOK) },
            icon = { Icon(painterResource(R.drawable.ic_wallet), contentDescription = null) },
            label = { Text(s.tabCashbook, maxLines = 1) }, colors = colors,
        )
        NavigationBarItem(
            selected = current == Tab.REPORTS, onClick = { onSelect(Tab.REPORTS) },
            icon = { Icon(painterResource(R.drawable.ic_chart), contentDescription = null) },
            label = { Text(s.tabReports) }, colors = colors,
        )
        NavigationBarItem(
            selected = current == Tab.SETTINGS, onClick = { onSelect(Tab.SETTINGS) },
            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
            label = { Text(s.tabSettings) }, colors = colors,
        )
    }
}

@Composable
fun ConfirmDialog(title: String, body: String?, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalStr.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = if (body != null) {
            { Text(body) }
        } else null,
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStr.current
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(40) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (hint != null) {
                    Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value); onDismiss() }) { Text(s.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Logo(size = 72.dp, corner = 18.dp)
        Text(
            text,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** Date picker dialog. [onClear] adds a "Remove" button (for optional dates). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(
    initial: Long?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val s = LocalStr.current
    val state = rememberDatePickerState(initialSelectedDateMillis = initial?.let { Fmt.toPicker(it) })
    // The Material date picker is a fixed 360dp wide. On narrower phones it touched the
    // screen edges, so shrink it to keep at least 20dp of space on each side.
    val screenW = LocalConfiguration.current.screenWidthDp
    val pickerScale = ((screenW - 40f) / 360f).coerceAtMost(1f)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.graphicsLayer { scaleX = pickerScale; scaleY = pickerScale },
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Fmt.fromPicker(it)) }
                onDismiss()
            }) { Text(s.ok) }
        },
        dismissButton = {
            Row {
                if (onClear != null) {
                    TextButton(onClick = { onClear(); onDismiss() }) {
                        Text(s.removeDate, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        },
    ) {
        DatePicker(state = state)
    }
}

/** + − × ÷ = C keys under an amount field. */
@Composable
fun CalcKeys(onKey: (Char) -> Unit, onEquals: () -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalStr.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Calc.PLUS to "+", Calc.MINUS to "−", Calc.TIMES to "×", Calc.DIVIDE to "÷").forEach { (k, label) ->
            CalcKey(label, label, Modifier.weight(1f)) { onKey(k) }
        }
        CalcKey("=", "=", Modifier.weight(1f), onClick = onEquals)
        CalcKey("C", s.clear, Modifier.weight(1f), onClick = onClear)
    }
}

@Composable
private fun CalcKey(label: String, description: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .bounceClick(onClick = onClick)
            .height(40.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}

/** Small photo preview loaded from the app's photos folder. */
@Composable
fun PhotoThumb(name: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var img by remember(name) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(name) { img = withContext(Dispatchers.IO) { Photos.load(ctx, name, 300) } }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        img?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Full screen photo. Tap anywhere to close. */
@Composable
fun PhotoViewer(name: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val s = LocalStr.current
    var img by remember(name) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(name) { img = withContext(Dispatchers.IO) { Photos.load(ctx, name, 2000) } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            img?.let {
                Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp),
            ) {
                Icon(Icons.Filled.Close, contentDescription = s.close, tint = Color.White)
            }
        }
    }
}
