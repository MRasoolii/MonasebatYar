package ir.monasebatyar.app

import android.app.*
import android.widget.Toast
import android.content.*
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibm.icu.util.PersianCalendar
import com.ibm.icu.util.IslamicCalendar
import com.ibm.icu.util.GregorianCalendar
import com.ibm.icu.util.Calendar as IcuCalendar
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay

private val Teal = Color(0xFF007C7C)
private val Deep = Color(0xFF005B60)
private val Ice = Color(0xFFE9FAF8)
private val Pink = Color(0xFFFF6B86)
private val Gold = Color(0xFFE7B85B)
private val Ink = Color(0xFF183B3B)

private val BNazanin = FontFamily(Font(R.font.b_nazanin))

private fun appTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = BNazanin),
        displayMedium = base.displayMedium.copy(fontFamily = BNazanin),
        displaySmall = base.displaySmall.copy(fontFamily = BNazanin),
        headlineLarge = base.headlineLarge.copy(fontFamily = BNazanin),
        headlineMedium = base.headlineMedium.copy(fontFamily = BNazanin),
        headlineSmall = base.headlineSmall.copy(fontFamily = BNazanin),
        titleLarge = base.titleLarge.copy(fontFamily = BNazanin),
        titleMedium = base.titleMedium.copy(fontFamily = BNazanin),
        titleSmall = base.titleSmall.copy(fontFamily = BNazanin),
        bodyLarge = base.bodyLarge.copy(fontFamily = BNazanin),
        bodyMedium = base.bodyMedium.copy(fontFamily = BNazanin),
        bodySmall = base.bodySmall.copy(fontFamily = BNazanin),
        labelLarge = base.labelLarge.copy(fontFamily = BNazanin),
        labelMedium = base.labelMedium.copy(fontFamily = BNazanin),
        labelSmall = base.labelSmall.copy(fontFamily = BNazanin)
    )
}

data class Event(val id: Long = 0, val title: String, val date: Long, val person: String = "", val category: String = "عمومی", val note: String = "", val remind: Boolean = true)

class EventDb(c: Context) : SQLiteOpenHelper(c, "monasebat.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE events(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,date INTEGER NOT NULL,person TEXT NOT NULL,category TEXT NOT NULL,note TEXT NOT NULL,remind INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE people(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun events(): List<Event> {
        val result = mutableListOf<Event>()
        readableDatabase.rawQuery("SELECT id,title,date,person,category,note,remind FROM events ORDER BY date", null).use { c ->
            while (c.moveToNext()) result += Event(c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5), c.getInt(6) == 1)
        }
        return result
    }
    fun save(e: Event) {
        val v = android.content.ContentValues().apply {
            put("title", e.title); put("date", e.date); put("person", e.person); put("category", e.category); put("note", e.note); put("remind", if (e.remind) 1 else 0)
        }
        if (e.id == 0L) writableDatabase.insert("events", null, v) else writableDatabase.update("events", v, "id=?", arrayOf(e.id.toString()))
    }
    fun delete(id: Long) { writableDatabase.delete("events", "id=?", arrayOf(id.toString())) }
    fun people(): List<String> {
        val result = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT name FROM people ORDER BY name", null).use { c -> while (c.moveToNext()) result += c.getString(0) }
        return result
    }
    fun addPerson(name: String) {
        if (name.isNotBlank()) {
            val v = android.content.ContentValues().apply { put("name", name.trim()) }
            writableDatabase.insertWithOnConflict("people", null, v, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var db: EventDb
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = EventDb(this)
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("events", "یادآوری مناسبت‌ها", NotificationManager.IMPORTANCE_HIGH)
        )
        setContent {
            var darkMode by remember {
                mutableStateOf(getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("dark_mode", false))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val colors = if (darkMode) darkColorScheme(
                    primary = Color(0xFF55D6C8), secondary = Pink,
                    background = Color(0xFF101B1B), surface = Color(0xFF1D2B2B),
                    onBackground = Color(0xFFE8F4F2), onSurface = Color(0xFFE8F4F2)
                ) else lightColorScheme(
                    primary = Teal, secondary = Pink, background = Ice, surface = Color.White,
                    onBackground = Ink, onSurface = Ink
                )
                MaterialTheme(colorScheme = colors, typography = appTypography()) {
                    MainUi(db, darkMode) { enabled ->
                        darkMode = enabled
                        getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putBoolean("dark_mode", enabled).apply()
                    }
                }
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "یادآوری مناسبت"
        val n = androidx.core.app.NotificationCompat.Builder(context, "events")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("مناسبت‌یار").setContentText(title)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).build()
        try { androidx.core.app.NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 100000).toInt(), n) } catch (_: SecurityException) {}
    }
}

@Composable
private fun MainUi(db: EventDb, darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(0) }
    var editor by remember { mutableStateOf<Event?>(null) }
    var adding by remember { mutableStateOf(false) }
    var lastBackPress by remember { mutableLongStateOf(0L) }
    BackHandler {
        when {
            adding || editor != null -> { adding = false; editor = null }
            page != 0 -> page = 0
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPress < 2000L) (context as? Activity)?.finish()
                else { Toast.makeText(context, "برای خروج دوباره دکمه بازگشت را بزنید", Toast.LENGTH_SHORT).show(); lastBackPress = now }
            }
        }
    }
    var calendarType by remember { mutableStateOf(context.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("calendar_type", "persian") ?: "persian") }
    val events = remember(revision) { db.events() }
    val people = remember(revision) { db.people() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
    if (adding || editor != null) {
        EventForm(editor, people, calendarType, onCancel = { adding = false; editor = null }, onSave = { event ->
            if (event.person.isNotBlank()) db.addPerson(event.person)
            db.save(event)
            if (event.remind) setReminder(context, event)
            revision++; adding = false; editor = null
        })
    } else {
        Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val labels = listOf("خانه", "تقویم", "افزودن", "اشخاص", "تنظیمات")
                val icons = listOf(Icons.Default.Home, Icons.Default.CalendarMonth, Icons.Default.AddCircle, Icons.Default.People, Icons.Default.Settings)
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = page == index, onClick = { if (index == 2) adding = true else page = index },
                        icon = { Icon(icons[index], null) }, label = { Text(label, fontSize = 12.sp) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("مناسبت‌یار", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text("لحظه‌های مهم را فراموش نکن", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
                    }
                    Box(Modifier.size(46.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { Text("♥", fontSize = 25.sp, color = Pink) }
                }
                when (page) {
                    0 -> Home(events, calendarType, onAdd = { adding = true }, onEdit = { editor = it }, onDelete = { db.delete(it.id); revision++ })
                    1 -> MonthCalendar(events, calendarType)
                    3 -> PeoplePage(people, onAdd = { db.addPerson(it); revision++ })
                    4 -> SettingsPage(calendarType, darkMode, onDarkModeChange) { selected -> calendarType = selected; context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putString("calendar_type", selected).apply() }
                }
            }
        }
    }
}

@Composable
private fun Home(events: List<Event>, calendarType: String, onAdd: () -> Unit, onEdit: (Event) -> Unit, onDelete: (Event) -> Unit) {
    var clockTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(60_000L); clockTick++ } }
    val start = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val upcoming = events.filter { it.date >= start }.sortedBy { it.date }
    Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Deep), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp)) {
            Text("امروز، یک فرصت تازه", color = Color.White.copy(alpha = .8f), fontSize = 15.sp)
            Text(dateLabels(System.currentTimeMillis(), calendarType), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("${upcoming.size}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White); Text("مناسبت پیشِ رو", color = Color.White.copy(alpha = .8f)) }
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Deep)) { Icon(Icons.Default.Add, null); Text("ثبت مناسبت") }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("مناسبت‌های آینده", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1f)); Text("${events.size} مورد", color = Teal, fontSize = 14.sp)
    }
    if (upcoming.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(top = 38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.EventAvailable, null, tint = Teal, modifier = Modifier.size(42.dp))
            Text("هنوز مناسبتی ثبت نکرده‌ای", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(12.dp))
            Text("با افزودن یک مناسبت، یادآوری آن را دریافت کن.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f), fontSize = 14.sp)
            OutlinedButton(onClick = onAdd, modifier = Modifier.padding(12.dp)) { Text("افزودن مناسبت") }
        }
    } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        items(upcoming) { e ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp)
                        Text("${e.person.ifBlank { "بدون نام شخص" }} • ${e.category}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .75f))
                        Text(dateLabels(e.date, calendarType), fontSize = 13.sp, color = Teal)
                        Text(countdownLabel(e.date, clockTick), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Gold, modifier = Modifier.padding(top = 5.dp))
                    }
                    IconButton(onClick = { onEdit(e) }) { Icon(Icons.Default.Edit, null, tint = Teal) }
                    IconButton(onClick = { onDelete(e) }) { Icon(Icons.Default.DeleteOutline, null, tint = Pink) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventForm(initial: Event?, people: List<String>, calendarType: String, onCancel: () -> Unit, onSave: (Event) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: System.currentTimeMillis()) }
    var person by remember { mutableStateOf(initial?.person ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "عمومی") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var remind by remember { mutableStateOf(initial?.remind ?: true) }
    var showDate by remember { mutableStateOf(false) }
    var timeEnabled by remember { mutableStateOf(initial != null) }
    var selectedHour by remember { mutableIntStateOf(Calendar.getInstance().apply { timeInMillis = initial?.date ?: System.currentTimeMillis() }.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(Calendar.getInstance().apply { timeInMillis = initial?.date ?: System.currentTimeMillis() }.get(Calendar.MINUTE)) }
    var showTime by remember { mutableStateOf(false) }
    var timeChosen by remember { mutableStateOf(initial != null) }
    var error by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var personExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) { Icon(Icons.Default.ArrowBack, null) }
            Text(if (initial == null) "ثبت مناسبت جدید" else "ویرایش مناسبت", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان مناسبت *") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = dateLabels(date, calendarType), onValueChange = {}, modifier = Modifier.fillMaxWidth(), readOnly = true,
            label = { Text("تاریخ") }, trailingIcon = { IconButton(onClick = { showDate = true }) { Icon(Icons.Default.CalendarMonth, null) } })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = timeEnabled,
                onCheckedChange = { timeEnabled = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = Teal,
                    uncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    checkmarkColor = Color.White
                )
            )
            Text(
                "تعیین ساعت (اختیاری)",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (timeEnabled) {
            TextButton(
                onClick = { showTime = true },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(Icons.Default.AccessTime, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (timeChosen)
                        "ساعت: " + String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
                    else "افزودن ساعت",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        ExposedDropdownMenuBox(
            expanded = personExpanded,
            onExpandedChange = { personExpanded = it }
        ) {
            OutlinedTextField(
                value = person,
                onValueChange = { person = it },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                label = { Text("نام شخص (اختیاری)") },
                singleLine = true,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(personExpanded)
                }
            )
            ExposedDropdownMenu(
                expanded = personExpanded && people.isNotEmpty(),
                onDismissRequest = { personExpanded = false }
            ) {
                people.forEach { savedPerson ->
                    DropdownMenuItem(
                        text = { Text(savedPerson) },
                        onClick = {
                            person = savedPerson
                            personExpanded = false
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = it }
        ) {
            OutlinedTextField(
                category,
                {},
                Modifier.menuAnchor().fillMaxWidth(),
                readOnly = true,
                label = { Text("دسته‌بندی") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) }
            )
            ExposedDropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false }
            ) {
                listOf("عمومی", "عاشقانه", "خانوادگی", "دوستانه", "رسمی / کاری", "شخصی").forEach {
                    DropdownMenuItem(
                        text = { Text(it) },
                        onClick = { category = it; categoryExpanded = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت") }, minLines = 2)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = remind,
                onCheckedChange = { remind = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = Teal,
                    uncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    checkmarkColor = Color.White
                )
            )
            Text(
                "برای این مناسبت یادآوری تنظیم شود",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (error) Text("عنوان مناسبت را وارد کن.", color = Pink)
        Spacer(Modifier.weight(1f))
        Button(onClick = { if (title.isBlank()) error = true else {
                val fallback = Calendar.getInstance()
                val eventDate = Calendar.getInstance().apply {
                    timeInMillis = date
                    set(Calendar.HOUR_OF_DAY, if (timeEnabled) selectedHour else fallback.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, if (timeEnabled) selectedMinute else fallback.get(Calendar.MINUTE))
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                onSave(Event(initial?.id ?: 0, title.trim(), eventDate, person.trim(), category, note.trim(), remind))
            } },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("ذخیره مناسبت", Modifier.padding(6.dp)) }
    }
    if (showDate) {
        InternalCalendarPicker(calendarType = calendarType, initialDate = date, onDismiss = { showDate = false }, onSelect = { date = it; showDate = false })
    }
    LaunchedEffect(showTime) {
        if (showTime) {
            TimePickerDialog(context, { _, hour, minute -> selectedHour = hour; selectedMinute = minute; timeChosen = true; showTime = false }, selectedHour, selectedMinute, false)
                .apply { setOnDismissListener { showTime = false } }.show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InternalCalendarPicker(calendarType: String, initialDate: Long, onDismiss: () -> Unit, onSelect: (Long) -> Unit) {
    var selectedDate by remember(calendarType, initialDate) { mutableLongStateOf(initialDate) }
    var visibleMonthMillis by remember(calendarType, initialDate) {
        mutableLongStateOf(selectedCalendar(calendarType).apply {
            timeInMillis = initialDate
            set(IcuCalendar.DAY_OF_MONTH, 1)
        }.timeInMillis)
    }
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }
    var yearSearch by remember { mutableStateOf("") }

    val monthCalendar = remember(calendarType, visibleMonthMillis) {
        selectedCalendar(calendarType).apply {
            timeInMillis = visibleMonthMillis
            set(IcuCalendar.DAY_OF_MONTH, 1)
        }
    }
    val visibleYear = monthCalendar.get(IcuCalendar.YEAR)
    val visibleMonth = monthCalendar.get(IcuCalendar.MONTH)
    val monthNames = (0 until monthCalendar.getActualMaximum(IcuCalendar.MONTH) + 1).map { index ->
        calendarMonthName(selectedCalendar(calendarType).apply {
            timeInMillis = visibleMonthMillis
            set(IcuCalendar.MONTH, index)
        }, calendarType)
    }
    val yearOptions = (maxOf(1, visibleYear - 150)..(visibleYear + 150)).toList()
        .filter { yearSearch.isBlank() || it.toString().contains(yearSearch.trim()) }

    fun showYearMonth(year: Int, month: Int) {
        visibleMonthMillis = selectedCalendar(calendarType).apply {
            clear()
            set(IcuCalendar.YEAR, year)
            set(IcuCalendar.MONTH, month)
            set(IcuCalendar.DAY_OF_MONTH, 1)
        }.timeInMillis
    }

    val daysInMonth = monthCalendar.getActualMaximum(IcuCalendar.DAY_OF_MONTH)
    val firstDayOffset = monthCalendar.get(IcuCalendar.DAY_OF_WEEK) % 7
    val selectedCal = remember(calendarType, selectedDate) {
        selectedCalendar(calendarType).apply { timeInMillis = selectedDate }
    }
    val selectedDay = selectedCal.get(IcuCalendar.DAY_OF_MONTH)
    val selectedYear = selectedCal.get(IcuCalendar.YEAR)
    val selectedMonth = selectedCal.get(IcuCalendar.MONTH)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Year selector on the left
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { yearMenuExpanded = true; yearSearch = "" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("سال: $visibleYear", maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = yearMenuExpanded,
                            onDismissRequest = { yearMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            OutlinedTextField(
                                value = yearSearch,
                                onValueChange = { yearSearch = it },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                singleLine = true,
                                label = { Text("جست‌وجوی سال") },
                                placeholder = { Text("مثلاً ۱۴۰۱") }
                            )
                            if (yearOptions.isEmpty()) {
                                DropdownMenuItem(text = { Text("سالی پیدا نشد") }, onClick = {})
                            } else {
                                yearOptions.forEach { year ->
                                    DropdownMenuItem(
                                        text = { Text(year.toString()) },
                                        onClick = {
                                            showYearMonth(year, visibleMonth)
                                            yearMenuExpanded = false
                                            yearSearch = ""
                                        }
                                    )
                                }
                            }
                        }
                    }
                    // Month selector on the right
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { monthMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(monthNames.getOrNull(visibleMonth) ?: "ماه", maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = monthMenuExpanded,
                            onDismissRequest = { monthMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            monthNames.forEachIndexed { index, name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        showYearMonth(visibleYear, index)
                                        monthMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach {
                        Text(
                            it,
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                (List(firstDayOffset) { 0 } + (1..daysInMonth).toList()).chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        (week + List(7 - week.size) { 0 }).forEach { day ->
                            val isSelected = day == selectedDay &&
                                visibleYear == selectedYear && visibleMonth == selectedMonth
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable(enabled = day > 0) {
                                        selectedDate = selectedCalendar(calendarType).apply {
                                            clear()
                                            set(visibleYear, visibleMonth, day)
                                        }.timeInMillis
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (day > 0) Text(
                                    day.toString(),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
                Text(
                    dateLabels(selectedDate, calendarType),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(selectedDate) }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun MonthCalendar(events: List<Event>, calendarType: String) {
    var visibleMonthMillis by remember(calendarType) { mutableLongStateOf(selectedCalendar(calendarType).apply { timeInMillis = System.currentTimeMillis(); set(IcuCalendar.DAY_OF_MONTH, 1) }.timeInMillis) }
    val monthCalendar = remember(calendarType, visibleMonthMillis) { selectedCalendar(calendarType).apply { timeInMillis = visibleMonthMillis; set(IcuCalendar.DAY_OF_MONTH, 1) } }
    val year = monthCalendar.get(IcuCalendar.YEAR)
    val month = monthCalendar.get(IcuCalendar.MONTH)
    val monthName = calendarMonthName(monthCalendar, calendarType)
    fun shiftVisibleMonth(amount: Int) {
        visibleMonthMillis = selectedCalendar(calendarType).apply {
            timeInMillis = visibleMonthMillis
            add(IcuCalendar.MONTH, amount)
            set(IcuCalendar.DAY_OF_MONTH, 1)
        }.timeInMillis
    }
    val first = monthCalendar.get(IcuCalendar.DAY_OF_WEEK) % 7
    val days = monthCalendar.getActualMaximum(IcuCalendar.DAY_OF_MONTH)
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { shiftVisibleMonth(-1) }) { Icon(Icons.Default.ChevronRight, null) }
            Text("$monthName $year", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            IconButton(onClick = { shiftVisibleMonth(1) }) { Icon(Icons.Default.ChevronLeft, null) }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Teal, fontWeight = FontWeight.Bold) }
        }
        (0 until first).map { 0 }.plus((1..days).toList()).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                (week + List(7 - week.size) { 0 }).forEach { day ->
                    val marked = day > 0 && events.any { event ->
                        selectedCalendar(calendarType).apply { timeInMillis = event.date }.let {
                            it.get(IcuCalendar.YEAR) == year && it.get(IcuCalendar.MONTH) == month && it.get(IcuCalendar.DAY_OF_MONTH) == day
                        }
                    }
                    Box(Modifier.weight(1f).padding(3.dp).aspectRatio(1f).background(if (marked) (if (MaterialTheme.colorScheme.background == Color(0xFF101B1B)) Color(0xFF57452A) else Color(0xFFFFF1D9)) else MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        if (day > 0) Text(day.toString(), color = if (marked) (if (MaterialTheme.colorScheme.background == Color(0xFF101B1B)) Gold else Teal) else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("مناسبت‌های این ماه", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp)
        val inMonth = events.filter { selectedCalendar(calendarType).apply { timeInMillis = it.date }.let { cal ->
            cal.get(IcuCalendar.YEAR) == year && cal.get(IcuCalendar.MONTH) == month
        } }
        if (inMonth.isEmpty()) Text("برای این ماه مناسبتی ثبت نشده است.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f))
        else inMonth.forEach { event -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp)) { Text(event.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface); Text(dateLabels(event.date, calendarType), fontSize = 11.sp, color = Teal) }
        } }
    }
}
@Composable
private fun PeoplePage(people: List<String>, onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    Column {
        Text("اشخاص مهم زندگی", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name, { name = it }, Modifier.weight(1f), label = { Text("نام شخص") }, singleLine = true)
            IconButton(onClick = { if (name.isNotBlank()) { onAdd(name); name = "" } }) { Icon(Icons.Default.AddCircle, null, tint = Teal, modifier = Modifier.size(32.dp)) }
        }
        if (people.isEmpty()) Text("هنوز شخصی اضافه نشده است.", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f))
        else people.forEach { p -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Person, null, tint = Teal); Text(p, Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurface) }
        } }
    }
}

@Composable
private fun SettingsPage(calendarType: String, darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit, onCalendarChange: (String) -> Unit) {
    Column {
        Text("تنظیمات", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("مناسبت‌یار نسخه ۱.۰.۰", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("کاملاً آفلاین • ذخیره‌سازی روی دستگاه", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text("نمایش برنامه", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("حالت تاریک", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                Text("نوع تقویم", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                listOf("persian" to "شمسی", "gregorian" to "میلادی", "islamic" to "قمری").forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = calendarType == value, onClick = { onCalendarChange(value) })
                        Text(label, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text("یادآوری‌ها با اعلان محلی اندروید", color = MaterialTheme.colorScheme.onSurface)
                Text("اطلاعات فقط روی همین دستگاه نگهداری می‌شود.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
            }
        }
    }
}

private fun countdownLabel(targetMillis: Long, refreshKey: Long = 0L): String {
    refreshKey.hashCode()
    val remaining = targetMillis - System.currentTimeMillis()
    if (remaining <= 0L) return "زمان این مناسبت رسیده است"
    val hourMillis = 60L * 60L * 1000L
    val dayMillis = 24L * hourMillis
    return if (remaining >= dayMillis) {
        val days = (remaining + dayMillis - 1L) / dayMillis
        "$days روز مانده"
    } else {
        val hours = (remaining + hourMillis - 1L) / hourMillis
        "$hours ساعت مانده"
    }
}

private fun calendarMonthName(calendar: IcuCalendar, type: String): String {
    val month = calendar.get(IcuCalendar.MONTH)
    val names = when (type) {
        "gregorian" -> listOf("ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن", "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر")
        "islamic" -> listOf("محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه")
        else -> listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    }
    return names.getOrNull(month) ?: (month + 1).toString()
}

private fun selectedCalendar(type: String): IcuCalendar = when (type) {
    "gregorian" -> GregorianCalendar()
    "islamic" -> IslamicCalendar()
    else -> PersianCalendar()
}

private fun dateLabels(millis: Long, type: String): String {
    val cal = selectedCalendar(type).apply { timeInMillis = millis }
    val year = cal.get(IcuCalendar.YEAR)
    val month = cal.get(IcuCalendar.MONTH) + 1
    val day = cal.get(IcuCalendar.DAY_OF_MONTH)
    val label = when (type) { "gregorian" -> "میلادی"; "islamic" -> "قمری"; else -> "شمسی" }
    return "$year/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')} $label"
}

private fun pickerDateToLocalNoon(millis: Long): Long {
    val day = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
    return Calendar.getInstance().apply { set(day.year, day.monthValue - 1, day.dayOfMonth, 9, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
}

private fun setReminder(context: Context, event: Event) {
    val trigger = event.date
    if (trigger < System.currentTimeMillis()) return
    val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, ReminderReceiver::class.java).putExtra("title", event.title)
    val pending = PendingIntent.getBroadcast(context, event.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    try {
        if (Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    } catch (_: SecurityException) { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending) }
}
