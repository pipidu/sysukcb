package cn.sysu.kcb.ui.timetable

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import cn.sysu.kcb.ui.theme.KcbFilterChip
import cn.sysu.kcb.ui.theme.KcbTopBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.sysu.kcb.KcbApp
import cn.sysu.kcb.data.TimetableBackground
import cn.sysu.kcb.data.local.CourseEntity
import cn.sysu.kcb.data.local.PeriodEntity
import cn.sysu.kcb.data.local.SemesterEntity
import cn.sysu.kcb.data.local.StickyNoteEntity
import cn.sysu.kcb.data.local.WeekEntity
import cn.sysu.kcb.data.prefs.SettingsRepository
import cn.sysu.kcb.data.prefs.UserSettings
import cn.sysu.kcb.data.repo.TimetableSnapshot
import cn.sysu.kcb.domain.CourseCardText
import cn.sysu.kcb.domain.CourseColors
import cn.sysu.kcb.domain.CourseField
import cn.sysu.kcb.domain.PlacedCourse
import cn.sysu.kcb.domain.ScheduleAdjustments
import cn.sysu.kcb.domain.placedCourses
import cn.sysu.kcb.domain.weekdayLabel
import cn.sysu.kcb.domain.SemesterRange
import cn.sysu.kcb.domain.TeachingWeek
import cn.sysu.kcb.domain.WeekMask
import cn.sysu.kcb.notify.ClassAlarmScheduler
import cn.sysu.kcb.ui.AppViewModel
import cn.sysu.kcb.ui.course.CourseDetailSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.math.max
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val dayNames = listOf("一", "二", "三", "四", "五", "六", "日")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: AppViewModel,
    onEdit: (Long) -> Unit,
    onAdd: (Int, Int, String) -> Unit,
    onLogin: () -> Unit,
) {
    val settings by remember {
        viewModel.settings
            .map { it.copy(webdavLastSyncAt = 0L, webdavLastMessage = "") }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(viewModel.settings.value)
    val repo = KcbApp.instance.container.timetable
    val loadedSnapshot by viewModel.timetableSnapshot.collectAsStateWithLifecycle()
    val snapshot = loadedSnapshot ?: TimetableSnapshot(null, emptyList(), emptyList(), emptyList())
    val semesters by repo.semesters.collectAsStateWithLifecycle(emptyList())
    val semesterAnchor = remember(settings.selectedSemester, semesters) {
        semesters.firstOrNull { it.isCurrent }?.acadYearSemester
            ?: settings.selectedSemester.takeIf { it.isNotBlank() }
            ?: SemesterRange.guessCurrent()
    }
    val populatedIds by repo.populatedCourseSemesters.collectAsStateWithLifecycle(emptyList())
    val populatedSemesters = remember(populatedIds) {
        populatedIds.distinct().sortedByDescending { SemesterRange.ordinal(it) ?: Int.MIN_VALUE }
    }
    val addableSemesters = remember(semesterAnchor, populatedSemesters) {
        SemesterRange.span(semesterAnchor, before = 8, after = 8)
            .filterNot { it in populatedSemesters }
    }
    val semester = remember(settings.selectedSemester, semesters, populatedSemesters, loadedSnapshot) {
        pickSemester(settings, semesters, populatedSemesters)
            .ifBlank { loadedSnapshot?.semester?.acadYearSemester.orEmpty() }
    }
    LaunchedEffect(semester, settings.selectedSemester, semesters) {
        if (semester.isBlank()) return@LaunchedEffect
        if (settings.selectedSemester.isBlank() &&
            semesters.any { it.acadYearSemester == semester }
        ) {
            viewModel.setSemester(semester)
        }
    }
    var selectedWeek by rememberSaveable { mutableIntStateOf(0) }
    var userPickedWeek by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(semester) { userPickedWeek = false }
    LaunchedEffect(semester, snapshot.weeks, snapshot.semester?.startMillis, userPickedWeek) {
        if (!userPickedWeek) {
            selectedWeek = ClassAlarmScheduler.resolveWeek(
                date = LocalDate.now(),
                weeks = snapshot.weeks,
                semesterStartMillis = snapshot.semester?.startMillis ?: 0L,
            ) ?: snapshot.weeks.firstOrNull { it.weekly > 0 }?.weekly ?: 1
        }
    }
    var semesterMenu by remember { mutableStateOf(false) }
    var addSemesterOpen by remember { mutableStateOf(false) }
    var weekPicker by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var suspendOpen by remember { mutableStateOf(false) }
    var adjustOpen by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var termOverview by rememberSaveable { mutableStateOf(false) }
    var viewingCourses by remember { mutableStateOf<List<CourseEntity>?>(null) }
    var viewingPlaced by remember { mutableStateOf<List<PlacedCourse>?>(null) }
    var editingNote by remember { mutableStateOf<StickyNoteEntity?>(null) }
    val maxWeek = snapshot.weeks.maxOfOrNull { it.weekly } ?: 30
    val academicWeek = remember(snapshot.weeks, snapshot.semester?.startMillis) {
        ClassAlarmScheduler.resolveWeek(
            date = LocalDate.now(),
            weeks = snapshot.weeks,
            semesterStartMillis = snapshot.semester?.startMillis ?: 0L,
        )
    }
    val pageCount = maxWeek.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = (selectedWeek - 1).coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    var syncingPager by remember { mutableStateOf(false) }
    var pagerSynced by remember(semester) { mutableStateOf(false) }
    LaunchedEffect(selectedWeek, pageCount) {
        if (selectedWeek <= 0) return@LaunchedEffect
        val target = (selectedWeek - 1).coerceIn(0, pageCount - 1)
        if (pagerState.currentPage == target) {
            syncingPager = false
            pagerSynced = true
            return@LaunchedEffect
        }
        syncingPager = true
        try {
            if (userPickedWeek) pagerState.animateScrollToPage(target) else pagerState.scrollToPage(target)
        } finally {
            syncingPager = false
            pagerSynced = true
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (!pagerSynced || syncingPager || selectedWeek <= 0) return@collect
                val week = page + 1
                if (week != selectedWeek) {
                    userPickedWeek = true
                    selectedWeek = week
                }
            }
    }
    val sheetBottomInset = WindowInsets.safeDrawing
        .union(WindowInsets.systemBars)
        .asPaddingValues()
        .calculateBottomPadding()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importJsonFromUri(uri)
    }

    Scaffold(
        topBar = {
            KcbTopBar(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { weekPicker = true }
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f, fill = false)) {
                        if (termOverview) {
                            Text(
                                "学期课表",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 22.sp,
                            )
                            Text(
                                "全部周次",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        } else {
                            WeekTitleText(
                                pagerState = pagerState,
                                weeks = snapshot.weeks,
                                selectedWeek = selectedWeek,
                                syncingPager = syncingPager,
                            )
                            Text(
                                weekRangeLabel(
                                    weekNo = displayedWeekNo(pagerState, selectedWeek, syncingPager),
                                    weeks = snapshot.weeks,
                                    semesterStartMillis = snapshot.semester?.startMillis ?: 0L,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Icon(
                        Icons.Filled.ArrowDropDown,
                        contentDescription = "选择周次",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Box {
                    TextButton(onClick = { semesterMenu = true }) {
                        Text(semester.ifBlank { "学年" }, color = MaterialTheme.colorScheme.onPrimary)
                    }
                    DropdownMenu(expanded = semesterMenu, onDismissRequest = { semesterMenu = false }) {
                        populatedSemesters.forEach { option ->
                            val entity = semesters.firstOrNull { it.acadYearSemester == option }
                            DropdownMenuItem(
                                text = { Text(buildString {
                                    append(option)
                                    if (entity?.isCurrent == true) append("（当前）")
                                }) },
                                onClick = {
                                    userPickedWeek = false
                                    viewModel.setSemester(option)
                                    semesterMenu = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("添加学年") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = {
                                semesterMenu = false
                                addSemesterOpen = true
                            },
                        )
                    }
                }
                Box {
                    IconButton(onClick = { moreMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (termOverview) "查看周课表" else "学期总课表") },
                                leadingIcon = {
                                    Icon(
                                        if (termOverview) Icons.Outlined.ViewWeek else Icons.Outlined.CalendarViewMonth,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    termOverview = !termOverview
                                    moreMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("添加课程") },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                onClick = {
                                    moreMenu = false
                                    editing = true
                                    onAdd(LocalDate.now().dayOfWeek.value, 1, semester)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("一键停课") },
                                leadingIcon = { Icon(Icons.Outlined.EventBusy, contentDescription = null) },
                                onClick = {
                                    moreMenu = false
                                    suspendOpen = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("一键调课") },
                                leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                                onClick = {
                                    moreMenu = false
                                    adjustOpen = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("添加便签") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.StickyNote2, contentDescription = null) },
                                onClick = {
                                    moreMenu = false
                                    val weekForNote = if (termOverview) {
                                        academicWeek ?: selectedWeek.coerceAtLeast(1)
                                    } else {
                                        displayedWeekNo(pagerState, selectedWeek, syncingPager)
                                    }
                                    viewModel.addStickyNote(semester, snapshot.notes.size, weekForNote)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("固定所有便签") },
                                leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                                trailingIcon = if (settings.stickyNotesLocked) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else {
                                    null
                                },
                                onClick = {
                                    viewModel.setStickyNotesLocked(!settings.stickyNotesLocked)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (editing) "退出编辑模式" else "进入编辑模式") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    editing = !editing
                                    moreMenu = false
                                },
                            )
                        }
                    }
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            Column(Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = editing,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "编辑模式：点击课程修改，点击空白格子添加",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        TextButton(onClick = { editing = false }) { Text("完成") }
                    }
                }
                Box(Modifier.weight(1f)) {
                    val empty = loadedSnapshot != null &&
                        snapshot.courses.isEmpty() &&
                        snapshot.notes.isEmpty() &&
                        !editing
                    if (termOverview) {
                        TimetableGrid(
                            periods = snapshot.periods,
                            courses = snapshot.courses,
                            weekStart = resolveWeekStart(
                                academicWeek ?: selectedWeek,
                                snapshot.weeks.firstOrNull { it.weekly == (academicWeek ?: selectedWeek) },
                                snapshot.weeks,
                                snapshot.semester?.startMillis ?: 0L,
                            ),
                            onCourses = { group ->
                                if (editing && group.size == 1) onEdit(group.first().id)
                                else viewingCourses = group
                            },
                            onEmpty = if (editing) {
                                { day, period -> onAdd(day, period, semester) }
                            } else {
                                null
                            },
                            themeColor = settings.themeColor,
                            notes = snapshot.notes,
                            noteEditable = !settings.stickyNotesLocked,
                            onNoteChange = { viewModel.saveStickyNote(it) },
                            onNoteEdit = { editingNote = it },
                            periodHeightDp = settings.periodHeightDp,
                            todayHighlightEnabled = settings.todayHighlightEnabled,
                            todayHighlightColor = settings.todayHighlightColor,
                            todayHighlightAlpha = settings.todayHighlightAlpha,
                            todayHighlightBarDp = settings.todayHighlightBarDp,
                            periodHighlightEnabled = settings.periodHighlightEnabled,
                            periodHighlightColor = settings.periodHighlightColor,
                            periodHighlightAlpha = settings.periodHighlightAlpha,
                            periodHighlightBarDp = settings.periodHighlightBarDp,
                            gapDividerEnabled = settings.gapDividerEnabled,
                            gapDividerMinutes = settings.gapDividerMinutes,
                            timetableBgColor = settings.timetableBgColor,
                            timetableBgImageRev = settings.timetableBgImageRev,
                            timetableBgDim = settings.timetableBgDim,
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            beyondViewportPageCount = 1,
                        ) { page ->
                            val weekNo = page + 1
                            val weekEntity = snapshot.weeks.firstOrNull { it.weekly == weekNo }
                            TimetableGrid(
                                periods = snapshot.periods,
                                courses = snapshot.courses.filter { WeekMask.has(it.weeksMask, weekNo) },
                                weekStart = resolveWeekStart(weekNo, weekEntity, snapshot.weeks, snapshot.semester?.startMillis ?: 0L),
                                onCourses = { group ->
                                    if (editing && group.size == 1) onEdit(group.first().id)
                                    else viewingCourses = group
                                },
                                onPlacedCourses = { group ->
                                    val items = group.map { it.course }
                                    if (editing && items.size == 1) onEdit(items.first().id)
                                    else viewingPlaced = group
                                },
                                onEmpty = if (editing) {
                                    { day, period -> onAdd(day, period, semester) }
                                } else {
                                    null
                                },
                                themeColor = settings.themeColor,
                                notes = stickyNotesOnWeek(snapshot.notes, weekNo),
                                placed = placedCourses(
                                    snapshot.courses,
                                    weekNo,
                                    ScheduleAdjustments(snapshot.suspensions, snapshot.moves, snapshot.patches),
                                ),
                                noteEditable = !settings.stickyNotesLocked,
                                onNoteChange = { viewModel.saveStickyNote(it) },
                                onNoteEdit = { editingNote = it },
                                periodHeightDp = settings.periodHeightDp,
                                todayHighlightEnabled = settings.todayHighlightEnabled,
                                todayHighlightColor = settings.todayHighlightColor,
                                todayHighlightAlpha = settings.todayHighlightAlpha,
                                todayHighlightBarDp = settings.todayHighlightBarDp,
                                periodHighlightEnabled = settings.periodHighlightEnabled,
                                periodHighlightColor = settings.periodHighlightColor,
                                periodHighlightAlpha = settings.periodHighlightAlpha,
                                periodHighlightBarDp = settings.periodHighlightBarDp,
                                gapDividerEnabled = settings.gapDividerEnabled,
                                gapDividerMinutes = settings.gapDividerMinutes,
                                timetableBgColor = settings.timetableBgColor,
                                timetableBgImageRev = settings.timetableBgImageRev,
                                timetableBgDim = settings.timetableBgDim,
                            )
                        }
                    }
                    if (empty) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Text("还没有课表", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onLogin) { Text("去登录") }
                                TextButton(onClick = { filePicker.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                                    Text("从文件导入")
                                }
                            }
                        }
                    }
                }
            }
            viewingPlaced?.let { group ->
                CourseDetailSheet(
                    courses = group.map { it.course },
                    periods = snapshot.periods,
                    themeColor = settings.themeColor,
                    suspendedIds = group.filter { it.muted }.map { it.course.id }.toSet(),
                    onDismiss = { viewingPlaced = null },
                    onEdit = { course ->
                        viewingPlaced = null
                        onEdit(course.id)
                    },
                    bottomInset = sheetBottomInset,
                )
            }
            viewingCourses?.let { courses ->
                CourseDetailSheet(
                    courses = courses,
                    periods = snapshot.periods,
                    themeColor = settings.themeColor,
                    onDismiss = { viewingCourses = null },
                    onEdit = { course ->
                        viewingCourses = null
                        onEdit(course.id)
                    },
                    bottomInset = sheetBottomInset,
                )
            }
            editingNote?.let { draft ->
                val note = snapshot.notes.firstOrNull { it.id == draft.id } ?: draft
                StickyNoteEditorDialog(
                    note = note,
                    themeColor = settings.themeColor,
                    maxWeek = maxWeek,
                    currentWeek = if (termOverview) {
                        academicWeek ?: selectedWeek.coerceAtLeast(1)
                    } else {
                        displayedWeekNo(pagerState, selectedWeek, syncingPager)
                    },
                    onSave = {
                        viewModel.saveStickyNote(it)
                        editingNote = null
                    },
                    onDelete = {
                        viewModel.deleteStickyNote(note)
                        editingNote = null
                    },
                    onDismiss = { editingNote = null },
                )
            }
            val adjustWeek = if (termOverview) {
                academicWeek ?: selectedWeek.coerceAtLeast(1)
            } else {
                displayedWeekNo(pagerState, selectedWeek, syncingPager)
            }
            if (suspendOpen) {
                SuspendClassesDialog(
                    initialWeek = adjustWeek,
                    maxWeek = maxWeek,
                    weeks = snapshot.weeks,
                    semesterStartMillis = snapshot.semester?.startMillis ?: 0L,
                    courses = snapshot.courses,
                    suspensions = snapshot.suspensions,
                    onSaveDays = { week, days ->
                        viewModel.setSuspendedDays(semester, week, days)
                        suspendOpen = false
                    },
                    onSaveCourses = { week, items ->
                        viewModel.setSuspendedCourses(semester, week, items)
                        suspendOpen = false
                    },
                    onDismiss = { suspendOpen = false },
                )
            }
            if (adjustOpen) {
                AdjustClassesDialog(
                    semester = semester,
                    initialWeek = adjustWeek,
                    maxWeek = maxWeek,
                    weeks = snapshot.weeks,
                    semesterStartMillis = snapshot.semester?.startMillis ?: 0L,
                    courses = snapshot.courses,
                    moves = snapshot.moves,
                    patches = snapshot.patches,
                    onMove = { fromWeek, fromDay, toWeek, toDay, copy ->
                        viewModel.moveClassDay(semester, fromWeek, fromDay, toWeek, toDay, copy)
                        adjustOpen = false
                    },
                    onClearMove = { fromWeek, fromDay ->
                        viewModel.clearClassMove(semester, fromWeek, fromDay)
                    },
                    onSavePatch = { patch ->
                        viewModel.saveCoursePatch(patch)
                        adjustOpen = false
                    },
                    onClearPatch = { key, week ->
                        viewModel.clearCoursePatch(semester, key, week)
                    },
                    onDismiss = { adjustOpen = false },
                )
            }
        }
    }
    if (weekPicker) {
        WeekPickerDialog(
            weeks = snapshot.weeks,
            selectedWeek = selectedWeek,
            currentWeek = academicWeek,
            maxWeek = maxWeek,
            termOverview = termOverview,
            onPick = { weekNo ->
                termOverview = false
                userPickedWeek = true
                syncingPager = true
                selectedWeek = weekNo
                weekPicker = false
            },
            onPickAll = {
                termOverview = true
                weekPicker = false
            },
            onDismiss = { weekPicker = false },
        )
    }
    if (addSemesterOpen) {
        AddSemesterDialog(
            candidates = addableSemesters,
            onPick = { picked ->
                userPickedWeek = false
                viewModel.addSemester(picked)
                addSemesterOpen = false
            },
            onDismiss = { addSemesterOpen = false },
        )
    }
}

@Composable
internal fun WeekTitleText(
    pagerState: PagerState,
    weeks: List<WeekEntity>,
    selectedWeek: Int,
    syncingPager: Boolean,
) {
    val displayWeek = displayedWeekNo(pagerState, selectedWeek, syncingPager)
    val label = weeks.firstOrNull { it.weekly == displayWeek }?.weeklyName?.ifBlank { null }
        ?: "第${displayWeek}周"
    Text(
        label,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 22.sp,
    )
}

internal fun displayedWeekNo(
    pagerState: PagerState,
    selectedWeek: Int,
    syncingPager: Boolean,
): Int {
    val currentPage = pagerState.currentPage
    val offset = pagerState.currentPageOffsetFraction
    val settled = pagerState.settledPage
    return if (syncingPager) {
        selectedWeek.coerceAtLeast(1)
    } else {
        val pos = currentPage + offset
        val page = when {
            pos > settled + 0.01f -> settled + 1
            pos < settled - 0.01f -> settled - 1
            else -> settled
        }
        (page + 1).coerceIn(1, pagerState.pageCount.coerceAtLeast(1))
    }
}

internal fun weekRangeLabel(
    weekNo: Int,
    weeks: List<WeekEntity>,
    semesterStartMillis: Long,
): String {
    val start = resolveWeekStart(
        weekNo,
        weeks.firstOrNull { it.weekly == weekNo },
        weeks,
        semesterStartMillis,
    ) ?: return ""
    val end = start.plusDays(6)
    return "${start.monthValue}/${start.dayOfMonth}–${end.monthValue}/${end.dayOfMonth}"
}

internal fun pickSemester(
    settings: UserSettings,
    semesters: List<SemesterEntity>,
    populated: List<String>,
): String {
    val saved = settings.selectedSemester
    if (saved.isNotBlank()) return saved
    return semesters.firstOrNull { it.isCurrent && it.acadYearSemester in populated }?.acadYearSemester
        ?: populated.firstOrNull().orEmpty()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSemesterDialog(
    candidates: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加学年") },
        text = {
            if (candidates.isEmpty()) {
                Text("前后各 8 个学期都已在列表里。")
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    candidates.forEach { option ->
                        KcbFilterChip(
                            selected = false,
                            onClick = { onPick(option) },
                            label = { Text(option, fontSize = 13.sp, lineHeight = 16.sp) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeekPickerDialog(
    weeks: List<WeekEntity>,
    selectedWeek: Int,
    currentWeek: Int?,
    maxWeek: Int,
    termOverview: Boolean,
    onPick: (Int) -> Unit,
    onPickAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val last = maxOf(maxWeek, weeks.maxOfOrNull { it.weekly } ?: 0, selectedWeek).coerceAtLeast(1)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择周次") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KcbFilterChip(
                        selected = termOverview,
                        onClick = onPickAll,
                        label = {
                            Text("全部", fontSize = 13.sp, lineHeight = 16.sp)
                        },
                    )
                    for (weekNo in 1..last) {
                        val isCurrent = weekNo == currentWeek
                        KcbFilterChip(
                            selected = !termOverview && weekNo == selectedWeek,
                            onClick = { onPick(weekNo) },
                            label = {
                                Text(
                                    if (isCurrent) "${weekNo} 本周" else "$weekNo",
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                )
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

internal fun resolveWeekStart(
    selectedWeek: Int,
    week: WeekEntity?,
    weeks: List<WeekEntity>,
    semesterStartMillis: Long,
): LocalDate? = TeachingWeek.resolveWeekStart(selectedWeek, week, weeks, semesterStartMillis)

private val compactName = TextStyle(
    fontSize = 10.sp,
    lineHeight = 12.sp,
    fontWeight = FontWeight.SemiBold,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)
private val compactMeta = TextStyle(
    fontSize = 8.sp,
    lineHeight = 10.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)
private val compactPeriod = TextStyle(
    fontSize = 11.sp,
    lineHeight = 12.sp,
    fontWeight = FontWeight.Medium,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)
private val compactTime = TextStyle(
    fontSize = 8.sp,
    lineHeight = 9.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

@Composable
internal fun TimetableGrid(
    periods: List<PeriodEntity>,
    courses: List<CourseEntity>,
    placed: List<PlacedCourse>? = null,
    weekStart: LocalDate?,
    onCourses: (List<CourseEntity>) -> Unit,
    onPlacedCourses: ((List<PlacedCourse>) -> Unit)? = null,
    onEmpty: ((Int, Int) -> Unit)?,
    themeColor: Long,
    notes: List<StickyNoteEntity> = emptyList(),
    noteEditable: Boolean = false,
    onNoteChange: ((StickyNoteEntity) -> Unit)? = null,
    onNoteEdit: ((StickyNoteEntity) -> Unit)? = null,
    periodHeightDp: Int = SettingsRepository.DEFAULT_PERIOD_HEIGHT_DP,
    todayHighlightEnabled: Boolean = true,
    todayHighlightColor: Long = 0L,
    todayHighlightAlpha: Int = SettingsRepository.DEFAULT_TODAY_HIGHLIGHT_ALPHA,
    todayHighlightBarDp: Int = SettingsRepository.DEFAULT_TODAY_HIGHLIGHT_BAR_DP,
    periodHighlightEnabled: Boolean = true,
    periodHighlightColor: Long = 0L,
    periodHighlightAlpha: Int = SettingsRepository.DEFAULT_TODAY_HIGHLIGHT_ALPHA,
    periodHighlightBarDp: Int = SettingsRepository.DEFAULT_TODAY_HIGHLIGHT_BAR_DP,
    gapDividerEnabled: Boolean = false,
    gapDividerMinutes: Int = SettingsRepository.DEFAULT_GAP_DIVIDER_MINUTES,
    timetableBgColor: Long = 0L,
    timetableBgImageRev: Long = 0L,
    timetableBgDim: Int = SettingsRepository.DEFAULT_TIMETABLE_BG_DIM,
) {
    val periodH = periodHeightDp.coerceIn(
        SettingsRepository.MIN_PERIOD_HEIGHT_DP,
        SettingsRepository.MAX_PERIOD_HEIGHT_DP,
    ).dp
    val headerH = 40.dp
    val timeW = 40.dp
    val today = LocalDate.now()
    val rows = periods.ifEmpty {
        (1..11).map {
            PeriodEntity(
                sectionNumber = it,
                acadYearSemester = "",
                minorName = "第${it}节",
                startTime = "",
                endTime = "",
                bigSection = "",
                bigSectionName = "",
            )
        }
    }
    var now by remember { mutableStateOf(LocalTime.now()) }
    val showPeriodHighlight = todayHighlightEnabled && periodHighlightEnabled
    LaunchedEffect(showPeriodHighlight, rows.size) {
        if (!showPeriodHighlight) return@LaunchedEffect
        while (true) {
            now = LocalTime.now()
            delay(nextHighlightDelayMs(rows, now))
        }
    }
    val cards = placed ?: courses.map { PlacedCourse(it) }
    val groups = remember(cards) { overlapGroups(cards) }
    val vScroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(vScroll)) {
        val colW = (maxWidth - timeW) / 7
        val gridW = maxWidth
        val gridH = headerH + periodH * rows.size
        val dayDates = (0..6).map { weekStart?.plusDays(it.toLong()) }
        val todayCol = dayDates.indexOfFirst { it == today }
        val periodHighlightTarget = if (showPeriodHighlight && todayCol >= 0) {
            resolvePeriodHighlight(rows, now)
        } else {
            null
        }
        val context = LocalContext.current
        val density = LocalDensity.current
        val maxPx = with(density) { max(maxWidth.toPx(), gridH.toPx()).toInt().coerceIn(240, 1440) }
        var bgImage by remember(timetableBgImageRev, maxPx) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(timetableBgImageRev, maxPx) {
            bgImage = if (timetableBgImageRev == 0L) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    TimetableBackground.decode(context, maxPx)?.asImageBitmap()
                }
            }
        }
        val gridLine = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        val gapLine = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        val surfaceFallback = MaterialTheme.colorScheme.surface
        val gapLines = remember(rows, gapDividerEnabled, gapDividerMinutes) {
            if (gapDividerEnabled) gapDividerLineIndices(rows, gapDividerMinutes) else emptySet()
        }
        Box(
            Modifier
                .height(gridH)
                .fillMaxWidth()
                .drawBehind {
                    val custom = if (timetableBgColor != 0L) Color(timetableBgColor) else null
                    val image = bgImage
                    if (image != null) {
                        val bw = image.width.toFloat().coerceAtLeast(1f)
                        val bh = image.height.toFloat().coerceAtLeast(1f)
                        val scale = max(size.width / bw, size.height / bh)
                        val dw = bw * scale
                        val dh = bh * scale
                        val left = (size.width - dw) / 2f
                        val top = (size.height - dh) / 2f
                        drawImage(
                            image = image,
                            dstOffset = IntOffset(left.toInt(), top.toInt()),
                            dstSize = IntSize(dw.toInt().coerceAtLeast(1), dh.toInt().coerceAtLeast(1)),
                        )
                        val dim = timetableBgDim.coerceIn(0, 60) / 100f
                        if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
                    } else {
                        drawRect(custom ?: surfaceFallback)
                    }
                    val stroke = 0.4.dp.toPx()
                    val thickStroke = 2.dp.toPx()
                    val timePx = timeW.toPx()
                    val headerPx = headerH.toPx()
                    val periodPx = periodH.toPx()
                    val colPx = colW.toPx()
                    for (i in 0..rows.size) {
                        val y = headerPx + periodPx * i
                        val bold = i in gapLines
                        drawLine(
                            color = if (bold) gapLine else gridLine,
                            start = Offset(if (bold) 0f else timePx, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (bold) thickStroke else stroke,
                        )
                    }
                    drawLine(gridLine, Offset(timePx, 0f), Offset(size.width, 0f), stroke)
                    for (d in 0..7) {
                        val x = timePx + colPx * d
                        drawLine(gridLine, Offset(x, 0f), Offset(x, size.height), stroke)
                    }
                }
                .pointerInput(onEmpty != null, rows.size, colW, periodH) {
                    if (onEmpty == null) return@pointerInput
                    val timePx = with(density) { timeW.toPx() }
                    val headerPx = with(density) { headerH.toPx() }
                    val periodPx = with(density) { periodH.toPx() }
                    val colPx = with(density) { colW.toPx() }
                    detectTapGestures { offset ->
                        val x = offset.x - timePx
                        val y = offset.y - headerPx
                        if (x < 0f || y < 0f) return@detectTapGestures
                        val day = (x / colPx).toInt() + 1
                        val row = (y / periodPx).toInt()
                        if (day in 1..7 && row in rows.indices) {
                            onEmpty(day, rows[row].sectionNumber)
                        }
                    }
                },
        ) {
            if (todayCol >= 0 && todayHighlightEnabled) {
                val fill = highlightFill(todayHighlightColor)
                Box(
                    Modifier
                        .padding(start = timeW + colW * todayCol)
                        .width(colW)
                        .height(gridH)
                        .background(fill.copy(alpha = todayHighlightAlpha.coerceIn(8, 50) / 100f)),
                )
                if (todayHighlightBarDp > 0) {
                    Box(
                        Modifier
                            .padding(start = timeW + colW * todayCol)
                            .width(colW)
                            .height(todayHighlightBarDp.dp)
                            .background(fill),
                    )
                }
            }
            if (periodHighlightTarget != null) {
                val fill = highlightFill(periodHighlightColor)
                val y = periodHighlightTop(periodHighlightTarget, headerH, periodH)
                Box(
                    Modifier
                        .padding(top = y)
                        .fillMaxWidth()
                        .height(periodH)
                        .background(fill.copy(alpha = periodHighlightAlpha.coerceIn(8, 50) / 100f)),
                )
                if (periodHighlightBarDp > 0) {
                    Box(
                        Modifier
                            .padding(top = y)
                            .width(periodHighlightBarDp.dp)
                            .height(periodH)
                            .background(fill),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().height(headerH), verticalAlignment = Alignment.CenterVertically) {
                val months = dayDates.mapNotNull { it?.monthValue }.distinct()
                val cornerMonth = when {
                    months.size >= 2 -> "${months.first()}/${months.last()}月"
                    months.size == 1 -> "${months.first()}月"
                    else -> "${(weekStart ?: today).monthValue}月"
                }
                Column(
                    Modifier.width(timeW).height(headerH),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        cornerMonth,
                        style = compactPeriod,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
                dayNames.forEachIndexed { index, name ->
                    val date = dayDates[index]
                    val isToday = date == today
                    val dateLabel = when {
                        date == null -> ""
                        weekStart != null && date.monthValue != weekStart.monthValue ->
                            "${date.monthValue}/${date.dayOfMonth}"
                        else -> date.dayOfMonth.toString()
                    }
                    Column(
                        Modifier.width(colW).height(headerH),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            name,
                            textAlign = TextAlign.Center,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            dateLabel,
                            textAlign = TextAlign.Center,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        )
                    }
                }
            }
            rows.forEachIndexed { index, period ->
                val y = headerH + periodH * index
                val isCurrentPeriod = (periodHighlightTarget as? PeriodHighlightTarget.Row)?.index == index
                Row(
                    Modifier
                        .padding(top = y)
                        .height(periodH)
                        .fillMaxWidth(),
                ) {
                    Column(
                        Modifier.width(timeW).height(periodH),
                        verticalArrangement = Arrangement.spacedBy(0.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "${period.sectionNumber}",
                            style = compactPeriod,
                            fontWeight = if (isCurrentPeriod) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrentPeriod) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        if (period.startTime.isNotBlank()) {
                            Text(
                                period.startTime,
                                style = compactTime,
                                fontWeight = if (isCurrentPeriod) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrentPeriod) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                },
                            )
                        }
                        if (period.endTime.isNotBlank()) {
                            Text(
                                period.endTime,
                                style = compactTime,
                                color = if (isCurrentPeriod) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                },
                            )
                        }
                    }
                }
            }
            groups.forEach { group ->
                val placedCard = group.firstOrNull { !it.muted } ?: group.first()
                val course = placedCard.course
                val muted = placedCard.muted
                val highlights = placedCard.highlights
                val cardColor = if (muted) {
                    0xFFBDBDBD
                } else {
                    CourseColors.display(course.color, course.courseName, themeColor)
                }
                val ink = if (muted) Color(0xFF424242) else Color.White
                val startPeriod = group.minOf { it.course.startPeriod }
                val endPeriod = group.maxOf { it.course.endPeriod }
                val startIndex = rows.indexOfFirst { it.sectionNumber == startPeriod }.takeIf { it >= 0 }
                    ?: (startPeriod - 1)
                val span = (endPeriod - startPeriod + 1).coerceAtLeast(1)
                Box(
                    Modifier
                        .padding(
                            start = timeW + colW * (course.dayOfWeek - 1) + 1.dp,
                            top = headerH + periodH * startIndex + 1.dp,
                        )
                        .size(width = colW - 2.dp, height = periodH * span - 2.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(cardColor))
                        .clickable {
                            if (onPlacedCourses != null) onPlacedCourses(group)
                            else onCourses(group.map { it.course })
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                ) {
                    CourseCardBody(
                        course = course,
                        highlights = highlights,
                        ink = ink,
                    )
                    if (group.size > 1) {
                        Text(
                            "${group.size}",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                            color = Color.White,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold,
                            style = compactMeta,
                        )
                    }
                }
            }
            if (notes.isNotEmpty() && onNoteEdit != null) {
                StickyNoteLayer(
                    notes = notes,
                    gridW = gridW,
                    gridH = gridH,
                    editable = noteEditable && onNoteChange != null,
                    onChange = { onNoteChange?.invoke(it) },
                    onEdit = onNoteEdit,
                )
            }
        }
    }
}

private fun overlapGroups(courses: List<PlacedCourse>): List<List<PlacedCourse>> {
    val result = mutableListOf<List<PlacedCourse>>()
    for ((_, dayCourses) in courses.groupBy { it.course.dayOfWeek }) {
        val remaining = dayCourses
            .sortedWith(compareBy({ it.course.startPeriod }, { it.course.endPeriod }, { it.course.courseName }, { it.course.id }))
            .toMutableList()
        while (remaining.isNotEmpty()) {
            val group = mutableListOf(remaining.removeAt(0))
            var changed = true
            while (changed) {
                changed = false
                val start = group.minOf { it.course.startPeriod }
                val end = group.maxOf { it.course.endPeriod }
                val hit = remaining.filter { it.course.startPeriod <= end && it.course.endPeriod >= start }
                if (hit.isNotEmpty()) {
                    remaining.removeAll(hit.toSet())
                    group += hit
                    changed = true
                }
            }
            result += group.sortedBy { if (it.muted) 1 else 0 }
        }
    }
    return result
}

@Composable
private fun CourseCardBody(
    course: CourseEntity,
    highlights: Set<CourseField>,
    ink: Color,
) {
    val showTime = CourseField.TIME in highlights
    val showTeacher = course.teacher.isNotBlank() || CourseField.TEACHER in highlights
    val showPlace = course.place.isNotBlank() || CourseField.PLACE in highlights
    val showNotes = course.notes.isNotBlank() || CourseField.NOTES in highlights
    val placeText = if (showPlace) displayPlace(course.place).ifBlank { "地点已清空" } else ""
    SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        fun measure(slot: String, content: @Composable () -> Unit) =
            subcompose(slot, content).first().measure(loose.copy(maxWidth = width))
        val time = if (showTime) {
            measure("time") {
                CourseLine(
                    "${weekdayLabel(course.dayOfWeek)} ${course.startPeriod}-${course.endPeriod}节",
                    compactMeta,
                    ink,
                    highlight = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            null
        }
        val teacher = if (showTeacher) {
            measure("teacher") {
                CourseLine(
                    course.teacher.ifBlank { "教师已清空" },
                    compactMeta,
                    ink,
                    CourseField.TEACHER in highlights,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            null
        }
        val place = if (showPlace) {
            measure("place") {
                CourseLine(
                    placeText,
                    compactMeta,
                    ink,
                    CourseField.PLACE in highlights,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            null
        }
        val notes = if (showNotes) {
            measure("notes") {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(10.dp))
                    CourseLine(
                        course.notes.ifBlank { "备注已清空" },
                        compactMeta,
                        ink,
                        CourseField.NOTES in highlights,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            null
        }
        val shownNotes = notes?.takeIf { (time?.height ?: 0) + (teacher?.height ?: 0) + (place?.height ?: 0) + it.height <= height }
        val reserved = (time?.height ?: 0) + (teacher?.height ?: 0) + (place?.height ?: 0) + (shownNotes?.height ?: 0)
        val nameLinePx = compactName.lineHeight.roundToPx().coerceAtLeast(1)
        val nameBudget = (height - reserved).coerceAtLeast(0)
        val nameMaxLines = if (nameBudget < nameLinePx) {
            0
        } else {
            CourseCardText.nameMaxLines(nameBudget, nameLinePx, reservedPx = 0)
        }
        val name = if (nameMaxLines > 0) {
            subcompose("name") {
                CourseLine(
                    course.courseName,
                    compactName,
                    ink,
                    CourseField.NAME in highlights,
                    maxLines = nameMaxLines,
                    modifier = Modifier.fillMaxWidth(),
                )
            }.first().measure(loose.copy(maxWidth = width, maxHeight = nameBudget))
        } else {
            null
        }
        layout(width, height) {
            var y = 0
            fun placeAt(item: Placeable?) {
                if (item == null) return
                item.placeRelative(0, y)
                y += item.height
            }
            placeAt(time)
            placeAt(name)
            placeAt(teacher)
            placeAt(place)
            placeAt(shownNotes)
        }
    }
}

@Composable
private fun CourseLine(
    text: String,
    style: TextStyle,
    ink: Color,
    highlight: Boolean,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        color = if (highlight) Color(0xFF3E2723) else ink,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.then(
            if (highlight) {
                Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFFFF59D))
                    .padding(horizontal = 1.dp)
            } else {
                Modifier
            },
        ),
    )
}

private fun displayPlace(place: String): String =
    place.replace(Regex("（\\d+座）|\\(\\d+座\\)"), "").replace("/", "\n").trim()

@Composable
private fun highlightFill(color: Long): Color {
    return if (color == 0L) MaterialTheme.colorScheme.primary else Color(color)
}

private val periodClockFormat = DateTimeFormatter.ofPattern("H:mm")

private fun parsePeriodClock(raw: String): LocalTime? {
    val value = raw.trim()
    if (value.isBlank()) return null
    return runCatching { LocalTime.parse(value) }.getOrNull()
        ?: runCatching { LocalTime.parse(value, periodClockFormat) }.getOrNull()
}

private fun gapDividerLineIndices(periods: List<PeriodEntity>, thresholdMinutes: Int): Set<Int> {
    if (thresholdMinutes <= 0 || periods.size < 4) return emptySet()
    val result = mutableSetOf<Int>()
    // 跳过第一节、最后一节：只看中间相邻两行。线画在 index+1（两行交界）。
    for (index in 1 until periods.size - 2) {
        val end = parsePeriodClock(periods[index].endTime) ?: continue
        val start = parsePeriodClock(periods[index + 1].startTime) ?: continue
        if (!start.isAfter(end)) continue
        val minutes = java.time.Duration.between(end, start).toMinutes()
        if (minutes >= thresholdMinutes) result += index + 1
    }
    return result
}

private sealed class PeriodHighlightTarget {
    data class Row(val index: Int) : PeriodHighlightTarget()
    data class Gap(val afterIndex: Int, val beforeIndex: Int) : PeriodHighlightTarget()
}

private fun periodHighlightTop(
    target: PeriodHighlightTarget,
    headerH: Dp,
    periodH: Dp,
): Dp = when (target) {
    is PeriodHighlightTarget.Row -> headerH + periodH * target.index
    is PeriodHighlightTarget.Gap -> headerH + periodH * (target.afterIndex + target.beforeIndex) / 2f
}

private fun resolvePeriodHighlight(periods: List<PeriodEntity>, now: LocalTime): PeriodHighlightTarget? {
    val timed = periods.mapIndexedNotNull { index, period ->
        val start = parsePeriodClock(period.startTime) ?: return@mapIndexedNotNull null
        val end = parsePeriodClock(period.endTime) ?: return@mapIndexedNotNull null
        if (!end.isAfter(start)) return@mapIndexedNotNull null
        Triple(index, start, end)
    }.sortedBy { it.second }
    if (timed.isEmpty()) return null
    val firstStart = timed.minOf { it.second }
    val lastEnd = timed.maxOf { it.third }
    if (now.isBefore(firstStart) || !now.isBefore(lastEnd)) return null
    timed.firstOrNull { (_, start, end) -> !now.isBefore(start) && now.isBefore(end) }
        ?.let { return PeriodHighlightTarget.Row(it.first) }
    val prev = timed.lastOrNull { (_, _, end) -> !now.isBefore(end) } ?: return null
    val next = timed.firstOrNull { (_, start, _) -> now.isBefore(start) } ?: return null
    val lo = minOf(prev.first, next.first)
    val hi = maxOf(prev.first, next.first)
    if (lo == hi) return null
    return PeriodHighlightTarget.Gap(afterIndex = lo, beforeIndex = hi)
}

private fun nextHighlightDelayMs(periods: List<PeriodEntity>, now: LocalTime): Long {
    val millis = periods.asSequence()
        .flatMap { sequenceOf(it.startTime, it.endTime) }
        .mapNotNull { parsePeriodClock(it) }
        .map { target ->
            var gap = java.time.Duration.between(now, target).toMillis()
            if (gap <= 0L) gap += 24L * 60L * 60L * 1000L
            gap
        }
        .minOrNull() ?: 30_000L
    return millis.coerceIn(5_000L, 60_000L)
}
