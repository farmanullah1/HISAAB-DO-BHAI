package com.example.ui.screens

import android.content.Intent
import com.example.ui.components.GlassSnackbar
import com.example.ui.util.showDatePickerSafely
import com.example.ui.util.startActivitySafelyCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.dues.DueItem
import com.example.core.dues.DueKind
import com.example.core.dues.DueStatus
import com.example.core.money.PkrFormatter
import kotlinx.coroutines.flow.Flow
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonStyle
import com.example.ui.components.ClayCard
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DUES_MONTH_YEAR_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val DUES_CELL_A11Y_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.US)
private val DUES_AGENDA_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesCalendarScreen(
    observeDuesRange: (fromDay: Long, toDay: Long) -> Flow<List<DueItem>>,
    onNavigateBack: () -> Unit,
    onOpenSource: (DueItem) -> Unit,
    onConfirmRecurring: ((Long) -> Unit)? = null,
    onAddReminder: ((title: String, dateEpochDay: Long) -> Unit)? = null,
    onToggleReminderDone: ((Long) -> Unit)? = null,
    onDeleteReminder: ((Long) -> Unit)? = null,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val windowClass = rememberWindowClass()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    var selectedDate by remember { mutableStateOf(today) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    val startDay = currentMonth.atDay(1).toEpochDay()
    val endDay = currentMonth.atEndOfMonth().toEpochDay()

    val duesFlow = remember(currentMonth, today) {
        val queryFrom = minOf(startDay - 7, today.minusDays(365).toEpochDay())
        observeDuesRange(queryFrom, endDay + 7)
    }
    val dues by duesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val overdueItems = remember(dues) {
        dues.filter { it.status == DueStatus.OVERDUE }.sortedBy { it.dateEpochDay }
    }

    val jumpToEarliestOverdue: () -> Unit = {
        overdueItems.firstOrNull()?.let { earliest ->
            runCatching { LocalDate.ofEpochDay(earliest.dateEpochDay) }.onSuccess { overdueDate ->
                currentMonth = YearMonth.from(overdueDate)
                selectedDate = overdueDate
            }
        }
    }

    val selectedDayItems = remember(dues, selectedDate) {
        dues.filter { it.dateEpochDay == selectedDate.toEpochDay() }
    }

    val shareReminder: (DueItem) -> Unit = { item ->
        val text = "Assalam-o-Alaikum, gentle reminder regarding ${item.title} of ${PkrFormatter.formatPaisa(item.amountPaisa ?: 0L)}."
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        startActivitySafelyCompat(
            context = context,
            intent = sendIntent,
            chooserTitle = "Share Reminder",
            onFailure = { onError("No sharing app found on this device.") }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        topBar = {
            HisaabTopBar(
                title = "Dues Calendar",
                subtitle = if (overdueItems.isNotEmpty()) "${overdueItems.size} overdue" else "Upcoming bills & loans",
                onBack = onNavigateBack
            )
        },
        floatingActionButton = {
            if (onAddReminder != null) {
                FloatingActionButton(
                    onClick = { showAddReminderDialog = true },
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier.testTag("dues_add_reminder_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Reminder")
                }
            }
        },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        if (windowClass == WindowClass.Expanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Space.l)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
                    CalendarGridSection(
                        currentMonth = currentMonth,
                        selectedDate = selectedDate,
                        today = today,
                        dues = dues,
                        overdueCount = overdueItems.size,
                        onMonthChange = { currentMonth = it },
                        onSelectDate = { selectedDate = it },
                        onJumpToOverdue = jumpToEarliestOverdue
                    )
                }

                Spacer(Modifier.width(Space.l))

                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 96.dp)
                ) {
                    AgendaSection(
                        date = selectedDate,
                        items = selectedDayItems,
                        overdueItems = overdueItems,
                        onOpenSource = onOpenSource,
                        onShareWhatsApp = shareReminder,
                        onJumpToOverdue = jumpToEarliestOverdue,
                        onConfirmRecurring = onConfirmRecurring?.let { confirmFn ->
                            { item ->
                                confirmFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Confirmed \"${item.title}\"")
                                }
                            }
                        },
                        onToggleReminderDone = onToggleReminderDone?.let { toggleFn ->
                            { item ->
                                toggleFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Completed \"${item.title}\"")
                                }
                            }
                        },
                        onDeleteReminder = onDeleteReminder?.let { deleteFn ->
                            { item ->
                                deleteFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Removed \"${item.title}\"")
                                }
                            }
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = Space.l),
                contentPadding = PaddingValues(top = Space.s, bottom = 96.dp)
            ) {
                item {
                    CalendarGridSection(
                        currentMonth = currentMonth,
                        selectedDate = selectedDate,
                        today = today,
                        dues = dues,
                        overdueCount = overdueItems.size,
                        onMonthChange = { currentMonth = it },
                        onSelectDate = { selectedDate = it },
                        onJumpToOverdue = jumpToEarliestOverdue
                    )
                }

                item {
                    Spacer(Modifier.height(Space.l))
                    AgendaSection(
                        date = selectedDate,
                        items = selectedDayItems,
                        overdueItems = overdueItems,
                        onOpenSource = onOpenSource,
                        onShareWhatsApp = shareReminder,
                        onJumpToOverdue = jumpToEarliestOverdue,
                        onConfirmRecurring = onConfirmRecurring?.let { confirmFn ->
                            { item ->
                                confirmFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Confirmed \"${item.title}\"")
                                }
                            }
                        },
                        onToggleReminderDone = onToggleReminderDone?.let { toggleFn ->
                            { item ->
                                toggleFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Completed \"${item.title}\"")
                                }
                            }
                        },
                        onDeleteReminder = onDeleteReminder?.let { deleteFn ->
                            { item ->
                                deleteFn(item.sourceId)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Removed \"${item.title}\"")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddReminderDialog && onAddReminder != null) {
        AddUserReminderDialog(
            initialDate = selectedDate,
            onDismiss = { showAddReminderDialog = false },
            onConfirm = { title, date ->
                onAddReminder(title, date.toEpochDay())
                currentMonth = YearMonth.from(date)
                selectedDate = date
                showAddReminderDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Reminder \"$title\" scheduled")
                }
            }
        )
    }
}

@Composable
private fun CalendarGridSection(
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    dues: List<DueItem>,
    overdueCount: Int,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToOverdue: () -> Unit = {}
) {
    val colors = HisaabTheme.colors

    ClayCard(modifier = Modifier.fillMaxWidth()) {
        // Month Selector Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMonthChange(currentMonth.minusMonths(1)) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month", tint = colors.ink)
            }

            Text(
                text = currentMonth.format(DUES_MONTH_YEAR_FMT),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            IconButton(onClick = { onMonthChange(currentMonth.plusMonths(1)) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = colors.ink)
            }
        }

        if (overdueCount > 0) {
            Spacer(Modifier.height(Space.s))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(colors.error.copy(alpha = 0.12f))
                    .clickable(onClick = onJumpToOverdue)
                    .padding(horizontal = Space.m, vertical = Space.s)
                    .testTag("dues_jump_overdue_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$overdueCount overdue ${if (overdueCount == 1) "item" else "items"} require attention",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "View",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.error
                )
            }
        }

        Spacer(Modifier.height(Space.m))

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(Space.s))

        // Calendar Day Cells
        val firstDayOfMonth = currentMonth.atDay(1)
        val dayOfWeekOffset = (firstDayOfMonth.dayOfWeek.value - 1) // 0 for Mon, 6 for Sun
        val daysInMonth = currentMonth.lengthOfMonth()
        val totalCells = ((dayOfWeekOffset + daysInMonth + 6) / 7) * 7

        val duesByDay = remember(dues) {
            dues.groupBy { it.dateEpochDay }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            for (row in 0 until (totalCells / 7)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0..6) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - dayOfWeekOffset + 1

                        if (dayNumber in 1..daysInMonth) {
                            val cellDate = currentMonth.atDay(dayNumber)
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today
                            val dayDues = duesByDay[cellDate.toEpochDay()] ?: emptyList()

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(Radius.s))
                                    .background(
                                        when {
                                            isSelected -> colors.primary.copy(alpha = 0.18f)
                                            isToday -> colors.surfaceRaised
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isToday) Modifier.border(1.dp, colors.primary, RoundedCornerShape(Radius.s))
                                        else Modifier
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .semantics {
                                        contentDescription = "${cellDate.format(DUES_CELL_A11Y_FMT)}, ${dayDues.size} due items"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) colors.primary else colors.ink
                                    )

                                    if (dayDues.isNotEmpty()) {
                                        Spacer(Modifier.height(2.dp))
                                        DuesShapesCanvas(
                                            kinds = dayDues.take(3).map { it.kind },
                                            modifier = Modifier.size(18.dp, 6.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuesShapesCanvas(
    kinds: List<DueKind>,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    Canvas(modifier = modifier) {
        if (kinds.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val count = kinds.size
        val cellWidth = size.width / count
        val shapeSize = 4.dp.toPx()

        kinds.forEachIndexed { i, kind ->
            val cx = cellWidth * i + cellWidth / 2f
            val cy = size.height / 2f

            when (kind) {
                DueKind.KARZ_YOU_OWE -> {
                    // ▲ Up triangle
                    val path = Path().apply {
                        moveTo(cx, cy - shapeSize / 2f)
                        lineTo(cx - shapeSize / 2f, cy + shapeSize / 2f)
                        lineTo(cx + shapeSize / 2f, cy + shapeSize / 2f)
                        close()
                    }
                    drawPath(path, color = colors.error)
                }
                DueKind.KARZ_OWES_YOU -> {
                    // ▼ Down triangle
                    val path = Path().apply {
                        moveTo(cx, cy + shapeSize / 2f)
                        lineTo(cx - shapeSize / 2f, cy - shapeSize / 2f)
                        lineTo(cx + shapeSize / 2f, cy - shapeSize / 2f)
                        close()
                    }
                    drawPath(path, color = colors.income)
                }
                DueKind.BILL -> {
                    // ■ Square
                    drawRect(
                        color = colors.expense,
                        topLeft = Offset(cx - shapeSize / 2f, cy - shapeSize / 2f),
                        size = Size(shapeSize, shapeSize)
                    )
                }
                DueKind.KAMETI_CONTRIBUTION, DueKind.KAMETI_PAYOUT -> {
                    // ◆ Diamond
                    val path = Path().apply {
                        moveTo(cx, cy - shapeSize / 2f)
                        lineTo(cx + shapeSize / 2f, cy)
                        lineTo(cx, cy + shapeSize / 2f)
                        lineTo(cx - shapeSize / 2f, cy)
                        close()
                    }
                    drawPath(path, color = colors.accent)
                }
                DueKind.REMINDER -> {
                    // ● Circle
                    drawCircle(
                        color = colors.primary,
                        radius = shapeSize / 2f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

@Composable
private fun AgendaSection(
    date: LocalDate,
    items: List<DueItem>,
    overdueItems: List<DueItem>,
    onOpenSource: (DueItem) -> Unit,
    onShareWhatsApp: (DueItem) -> Unit,
    onJumpToOverdue: () -> Unit = {},
    onConfirmRecurring: ((DueItem) -> Unit)? = null,
    onToggleReminderDone: ((DueItem) -> Unit)? = null,
    onDeleteReminder: ((DueItem) -> Unit)? = null
) {
    val colors = HisaabTheme.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = date.format(DUES_AGENDA_DATE_FMT),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )

        Spacer(Modifier.height(Space.m))

        if (items.isEmpty()) {
            EmptyState(
                icon = HisaabIcons.Calendar,
                title = "Nothing due on this date",
                body = if (overdueItems.isNotEmpty()) {
                    "You have ${overdueItems.size} overdue ${if (overdueItems.size == 1) "item" else "items"} from earlier dates."
                } else {
                    "Tap + to add a reminder or select another day."
                },
                actionLabel = if (overdueItems.isNotEmpty()) "Jump to Overdue" else null,
                illustrationRes = if (overdueItems.isEmpty()) R.drawable.img_empty_ledger_1797418231367 else null,
                actionTestTag = "dues_jump_overdue_empty_action",
                onAction = if (overdueItems.isNotEmpty()) onJumpToOverdue else null
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                items.forEach { item ->
                    val isReminder = item.sourceType == "USER_REMINDER"
                    DueAgendaCard(
                        item = item,
                        onOpen = if (isReminder) null else ({ onOpenSource(item) }),
                        onShare = { onShareWhatsApp(item) },
                        onConfirmRecurring = if (item.sourceType == "RECURRING_OCCURRENCE" && onConfirmRecurring != null) {
                            { onConfirmRecurring(item) }
                        } else {
                            null
                        },
                        onCompleteReminder = if (isReminder && onToggleReminderDone != null) {
                            { onToggleReminderDone(item) }
                        } else null,
                        onDeleteReminder = if (isReminder && onDeleteReminder != null) {
                            { onDeleteReminder(item) }
                        } else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DueAgendaCard(
    item: DueItem,
    onOpen: (() -> Unit)?,
    onShare: () -> Unit,
    onConfirmRecurring: (() -> Unit)? = null,
    onCompleteReminder: (() -> Unit)? = null,
    onDeleteReminder: (() -> Unit)? = null
) {
    val colors = HisaabTheme.colors

    ClayCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    val badgeColor = when (item.kind) {
                        DueKind.KARZ_YOU_OWE -> colors.error
                        DueKind.KARZ_OWES_YOU -> colors.income
                        DueKind.BILL -> colors.expense
                        DueKind.KAMETI_CONTRIBUTION, DueKind.KAMETI_PAYOUT -> colors.accent
                        DueKind.REMINDER -> colors.primary
                    }

                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!item.subtitle.isNullOrBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                } else if (item.kind == DueKind.REMINDER) {
                    Text(
                        text = if (item.status == DueStatus.OVERDUE) "Overdue personal reminder" else "Personal reminder",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == DueStatus.OVERDUE) colors.error else colors.inkSecondary
                    )
                }
            }

            if (item.amountPaisa != null) {
                Text(
                    text = PkrFormatter.formatPaisa(item.amountPaisa),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            }
        }

        Spacer(Modifier.height(Space.s))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            if (item.kind == DueKind.KARZ_OWES_YOU) {
                IconButton(onClick = onShare, modifier = Modifier.size(Sizes.minTouch)) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share WhatsApp reminder",
                        tint = colors.primary
                    )
                }
            }

            if (onConfirmRecurring != null) {
                ClayButton(
                    onClick = onConfirmRecurring,
                    style = ClayButtonStyle.Primary,
                    modifier = Modifier.testTag("dues_confirm_recurring_${item.sourceId}")
                ) {
                    Text(text = "Confirm Paid")
                }
            }

            if (onDeleteReminder != null) {
                IconButton(
                    onClick = onDeleteReminder,
                    modifier = Modifier
                        .size(Sizes.minTouch)
                        .testTag("dues_delete_reminder_${item.sourceId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete reminder",
                        tint = colors.error
                    )
                }
            }

            if (onCompleteReminder != null) {
                ClayButton(
                    onClick = onCompleteReminder,
                    style = ClayButtonStyle.Primary,
                    modifier = Modifier.testTag("dues_complete_reminder_${item.sourceId}")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(text = "Mark Done")
                }
            }

            if (onOpen != null) {
                ClayButton(
                    onClick = onOpen,
                    style = ClayButtonStyle.Tonal
                ) {
                    Text(text = "View details")
                }
            }
        }
    }
}

@Composable
private fun AddUserReminderDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (title: String, date: LocalDate) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var title by remember { mutableStateOf("") }
    var titleTouched by remember { mutableStateOf(false) }
    var reminderDate by remember(initialDate) { mutableStateOf(initialDate) }
    val titleError = if (titleTouched && title.isBlank()) "Enter a reminder note." else null
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.US) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Add Custom Reminder",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { onConfirm(title.trim(), reminderDate) },
                enabled = title.isNotBlank(),
                variant = GlassButtonVariant.Primary,
                testTag = "dues_save_reminder_button"
            ) {
                Text("Save Reminder")
            }
        }
    ) {
        Column {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    titleTouched = true
                    if (it.length <= 80) title = it
                },
                label = { Text("Reminder (e.g. Renew bike insurance)") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                singleLine = true,
                isError = titleError != null,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dues_reminder_title_input")
            )
            InlineErrorText(titleError)
        }

        OutlinedButton(
            onClick = {
                context.showDatePickerSafely(
                    year = reminderDate.year,
                    monthZeroIndexed = reminderDate.monthValue - 1,
                    dayOfMonth = reminderDate.dayOfMonth,
                    onDateSet = { y, m, d ->
                        runCatching { LocalDate.of(y, m + 1, d) }
                            .onSuccess { reminderDate = it }
                    }
                )
            },
            shape = RoundedCornerShape(Radius.m),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .testTag("dues_reminder_date_button")
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Date: ${reminderDate.format(dateFmt)}")
        }
    }
}
