package com.wannn120.scheduleorganizer

import android.os.Bundle
import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.media.RingtoneManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wannn120.scheduleorganizer.data.AppDatabase
import com.wannn120.scheduleorganizer.data.AppRepository
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.ui.MainViewModelFactory
import kotlinx.coroutines.launch
import com.wannn120.scheduleorganizer.ui.screen.*
import com.wannn120.scheduleorganizer.ui.theme.ScheduleOrganizerTheme
import com.wannn120.scheduleorganizer.ui.theme.TempoIndigo
import com.wannn120.scheduleorganizer.ui.theme.TempoPurple
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.wannn120.scheduleorganizer.util.BackupManager
import com.wannn120.scheduleorganizer.util.ConsistencyManager
import com.wannn120.scheduleorganizer.util.AISettings
import com.wannn120.scheduleorganizer.util.AlarmPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.filled.Category
import androidx.compose.foundation.clickable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ConsistencyManager.onAppOpened(this)

        requestStartupPermissions()

        val database = AppDatabase.getDatabase(this)
        val repository = AppRepository(database.appDao())
        val backupManager = BackupManager(this)
        val factory = MainViewModelFactory(repository, backupManager)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            
            LaunchedEffect(Unit) {
                viewModel.checkConsistency()
            }

            ScheduleOrganizerApp(viewModel)
        }
    }

    private fun requestStartupPermissions() {
        val prefs = getSharedPreferences("app_setup_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("requested_permissions", false)) return
        prefs.edit().putBoolean("requested_permissions", true).apply()

        val requiredPermissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requiredPermissions += Manifest.permission.POST_NOTIFICATIONS
            requiredPermissions += Manifest.permission.READ_MEDIA_AUDIO
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requiredPermissions += Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (requiredPermissions.isNotEmpty()) {
            val permissionsToRequest = requiredPermissions.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (permissionsToRequest.isNotEmpty()) {
                val requestLauncher = registerForActivityResult(RequestMultiplePermissions()) { _ ->
                    // no-op; update handling is not required immediately
                }
                val shouldExplain = permissionsToRequest.any { shouldShowRequestPermissionRationale(it) }
                if (shouldExplain) {
                    AlertDialog.Builder(this)
                        .setTitle("Izin Akses Penting")
                        .setMessage("Agar pengingat dan suara alarm bekerja maksimal, aplikasi perlu izin notifikasi dan audio.")
                        .setPositiveButton("Izinkan") { _, _ -> requestLauncher.launch(permissionsToRequest.toTypedArray()) }
                        .setNegativeButton("Nanti", null)
                        .show()
                } else {
                    requestLauncher.launch(permissionsToRequest.toTypedArray())
                }
            }
        }

        try {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                AlertDialog.Builder(this)
                    .setTitle("Izin Alarm Tepat Waktu")
                    .setMessage("Agar semua pengingat muncul tepat waktu, izinkan aplikasi menjadwalkan alarm persis.")
                    .setPositiveButton("Buka Pengaturan") { _, _ ->
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        startActivity(intent)
                    }
                    .setNegativeButton("Nanti", null)
                    .show()
            }
        } catch (e: Exception) {
            // ignore
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val pm = getSystemService(POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    AlertDialog.Builder(this)
                        .setTitle("Pengaturan Baterai")
                        .setMessage("Agar pengingat terus muncul meski perangkat menghemat baterai, izinkan pengabaian optimisasi baterai.")
                        .setPositiveButton("Buka Pengaturan") { _, _ ->
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
                            startActivity(intent)
                        }
                        .setNegativeButton("Nanti", null)
                        .show()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Jadwal : Screen("jadwal", "Jadwal", Icons.Default.CalendarToday)
    object Tugas : Screen("tugas", "Tugas", Icons.Default.CheckCircle)
    object Stats : Screen("stats", "Stats", Icons.Default.BarChart)
    object Notes : Screen("notes", "Notes", Icons.Default.NoteAlt)
    object Tour : Screen("tour", "Panduan", Icons.Default.Info)
    object Profil : Screen("profil", "Preferensi", Icons.Default.Person)
    object Chat : Screen("chat", "Chat", Icons.Default.ChatBubble)
}

private enum class AddDialogType {
    Task,
    Schedule
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleOrganizerApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("app_setup_prefs", 0)
    val userProfile by viewModel.userProfile.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedAddDialogType by remember { mutableStateOf(AddDialogType.Schedule) }
    var showAddMenuDialog by remember { mutableStateOf(false) }
    var showManageCourses by remember { mutableStateOf(false) }
    var showTourGuide by remember { mutableStateOf(false) }
    var showOnboardingDialog by remember { mutableStateOf(prefs.getBoolean("first_launch", true)) }
    var nameInput by remember { mutableStateOf("") }
    val globalSnackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val onboardingScrollState = rememberScrollState()

    // Settings States from ProfilScreen
    var showNameDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showFocusDurationDialogSettings by remember { mutableStateOf(false) }
    var showAIConfigDialog by remember { mutableStateOf(false) }
    val alarmSounds = remember { mutableStateListOf<Pair<String, Uri>>() }
    var currentSoundLabel by remember { mutableStateOf(AlarmPreferences.getAlarmSoundTitle(context)) }

    LaunchedEffect(Unit) {
        val ringtoneManager = RingtoneManager(context).apply {
            setType(RingtoneManager.TYPE_ALARM)
        }
        val cursor = ringtoneManager.cursor
        while (cursor.moveToNext()) {
            val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: "Suara Alarm"
            val uri = ringtoneManager.getRingtoneUri(cursor.position)
            if (uri != null) {
                alarmSounds.add(title to uri)
            }
        }
        cursor.close()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportData(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importData(it) }
    }

    val exportChatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportChatHistory(context, it) }
    }

    val importChatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importChatHistory(context, it) }
    }

    if (showNameDialog) {
        var newName by remember { mutableStateOf(userProfile?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Ubah Nama") },
            text = {
                TextField(value = newName, onValueChange = { newName = it }, label = { Text("Nama Baru") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.insertUserProfile(newName)
                    showNameDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Kembali") }
            }
        )
    }

    if (showSoundDialog) {
        AlertDialog(
            onDismissRequest = { showSoundDialog = false },
            title = { Text("Pilih Suara Alarm") },
            text = {
                val soundScrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(soundScrollState)) {
                    alarmSounds.forEach { (title, uri) ->
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AlarmPreferences.setAlarmSoundUri(context, uri)
                                    currentSoundLabel = title
                                    showSoundDialog = false
                                },
                            headlineContent = { Text(title) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSoundDialog = false }) {
                    Text("Kembali")
                }
            }
        )
    }

    if (showFocusDurationDialogSettings) {
        var durationInput by remember { mutableStateOf(viewModel.focusDuration.value.toString()) }
        AlertDialog(
            onDismissRequest = { showFocusDurationDialogSettings = false },
            title = { Text("Durasi Fokus") },
            text = {
                Column {
                    Text("Atur durasi fokus dalam menit (1-120):")
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = durationInput,
                        onValueChange = { durationInput = it },
                        label = { Text("Menit") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val duration = durationInput.toIntOrNull() ?: 25
                    viewModel.setFocusDuration(duration)
                    showFocusDurationDialogSettings = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showFocusDurationDialogSettings = false }) { Text("Kembali") }
            }
        )
    }

    if (showAIConfigDialog) {
        var selectedProvider by remember { mutableStateOf(AISettings.getProvider(context)) }
        var apiKeyInput by remember { mutableStateOf(AISettings.getApiKey(context)) }
        var modelInput by remember { mutableStateOf(AISettings.getModel(context)) }

        AlertDialog(
            onDismissRequest = { showAIConfigDialog = false },
            title = { Text("Konfigurasi AI Assistant") },
            text = {
                Column {
                    Text("Pilih provider:" )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        if (selectedProvider == AISettings.Provider.LOCAL) {
                            Button(onClick = { selectedProvider = AISettings.Provider.LOCAL }) { Text("Local") }
                        } else {
                            OutlinedButton(onClick = { selectedProvider = AISettings.Provider.LOCAL }) { Text("Local") }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (selectedProvider == AISettings.Provider.OPENAI) {
                            Button(onClick = { selectedProvider = AISettings.Provider.OPENAI }) { Text("OpenAI") }
                        } else {
                            OutlinedButton(onClick = { selectedProvider = AISettings.Provider.OPENAI }) { Text("OpenAI") }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (selectedProvider == AISettings.Provider.OPENAI) {
                        Text("API Key:" )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(value = apiKeyInput, onValueChange = { apiKeyInput = it }, label = { Text("OpenAI API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Model (opsional):")
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(value = modelInput, onValueChange = { modelInput = it }, label = { Text("Model e.g. gpt-3.5-turbo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    } else {
                        Text("Local fallback akan digunakan (offline, respons terbatas).", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    AISettings.setProvider(context, selectedProvider)
                    if (selectedProvider == AISettings.Provider.OPENAI) {
                        AISettings.setApiKey(context, apiKeyInput)
                        AISettings.setModel(context, modelInput.ifBlank { "gpt-3.5-turbo" })
                    }
                    showAIConfigDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAIConfigDialog = false }) { Text("Kembali") }
            }
        )
    }

    if (showOnboardingDialog) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Selamat datang!", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(onboardingScrollState)) {
                    Text("Masukkan nama Anda untuk memulai. Nama ini akan digunakan di halaman profil dan sapaan.", fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Anda") },
                        placeholder = { Text("Contoh: Rizky") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        viewModel.insertUserProfile(nameInput.trim())
                        prefs.edit().putBoolean("first_launch", false).apply()
                        showOnboardingDialog = false
                    }
                ) {
                    Text("Mulai Sekarang")
                }
            }
        )
    }
    
    val items = listOf(
        Screen.Home,
        Screen.Jadwal,
        Screen.Tugas,
        Screen.Stats,
        Screen.Chat
    )

    ScheduleOrganizerTheme(darkTheme = when(viewModel.themeMode.value) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }) {
        LaunchedEffect(Unit) { viewModel.appContext = context }
        
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                val drawerScrollState = rememberScrollState()
                ModalDrawerSheet {
                    Column(modifier = Modifier.verticalScroll(drawerScrollState)) {
                        // Profile Header Section
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(TempoIndigo, TempoPurple)))
                                .padding(24.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                        .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🎓", fontSize = 32.sp)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = userProfile?.name ?: "Pengguna",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Atur Harimu Lebih Baik",
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        // Settings Items (Migrated from ProfilScreen)
                        DrawerMenuItem(icon = "👤", label = "Ubah Nama") { 
                            showNameDialog = true
                        }
                        DrawerMenuItem(icon = "📚", label = "Kelola Kategori") { 
                            showManageCourses = true
                        }
                        DrawerMenuItem(
                            icon = if (viewModel.themeMode.value == 2) "☀️" else "🌙", 
                            label = "Dark Mode",
                            trailingText = if (viewModel.themeMode.value == 2) "On" else "Off"
                        ) { 
                            viewModel.themeMode.value = if (viewModel.themeMode.value == 2) 1 else 2
                        }
                        DrawerMenuItem(icon = "📦", label = "Backup Data") {
                            exportLauncher.launch("schedule_organizer_backup.json")
                        }
                        DrawerMenuItem(icon = "📥", label = "Import Data") {
                            importLauncher.launch(arrayOf("application/json"))
                        }
                        DrawerMenuItem(icon = "📤", label = "Export Chat History") {
                            exportChatLauncher.launch("chat_history.json")
                        }
                        DrawerMenuItem(icon = "📥", label = "Import Chat History") {
                            importChatLauncher.launch(arrayOf("application/json"))
                        }
                        DrawerMenuItem(icon = "🔔", label = "Suara Alarm", trailingText = currentSoundLabel) {
                            showSoundDialog = true
                        }
                        DrawerMenuItem(icon = "⏱", label = "Durasi Fokus", trailingText = "${viewModel.focusDuration.value}m") {
                            showFocusDurationDialogSettings = true
                        }
                        DrawerMenuItem(icon = "🤖", label = "AI Assistant", trailingText = AISettings.getProvider(context).name) {
                            showAIConfigDialog = true
                        }
                        DrawerMenuItem(icon = "🔄", label = "Reset Data") {
                            viewModel.resetData()
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                "Schedule Organizer",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }) {
                                Icon(Icons.Default.Notifications, contentDescription = "Izin Notifikasi")
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier.height(72.dp)
                    ) {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        items.forEach { screen ->
                            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            NavigationBarItem(
                                icon = { 
                                    Icon(
                                        imageVector = screen.icon, 
                                        contentDescription = null,
                                        tint = if (selected) TempoIndigo else MaterialTheme.colorScheme.outlineVariant
                                    ) 
                                },
                                label = { 
                                    Text(
                                        text = screen.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) TempoIndigo else MaterialTheme.colorScheme.outlineVariant
                                    ) 
                                },
                                selected = selected,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute in listOf(Screen.Home.route, Screen.Jadwal.route, Screen.Tugas.route)) {
                        FloatingActionButton(
                            onClick = { showAddMenuDialog = true },
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .padding(bottom = 10.dp)
                                .size(56.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(listOf(TempoIndigo, TempoPurple)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                if (showAddMenuDialog) {
                    val addMenuScrollState = rememberScrollState()
                    AlertDialog(
                        onDismissRequest = { showAddMenuDialog = false },
                        title = { Text("Tambah Baru", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(addMenuScrollState),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        selectedAddDialogType = AddDialogType.Schedule
                                        showAddMenuDialog = false
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = TempoIndigo)
                                ) { Text("⏰ Aktivitas / Alarm") }
                                
                                Button(
                                    onClick = {
                                        selectedAddDialogType = AddDialogType.Task
                                        showAddMenuDialog = false
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = TempoIndigo.copy(alpha = 0.8f))
                                ) { Text("✅ Tugas / Deadline") }

                                Button(
                                    onClick = {
                                        showAddMenuDialog = false
                                        showManageCourses = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) { Text("📚 Kelola Kategori") }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { showAddMenuDialog = false }) { Text("Batal") }
                        }
                    )
                }
                if (showAddDialog) {
                    when (selectedAddDialogType) {
                        AddDialogType.Task -> com.wannn120.scheduleorganizer.ui.component.AddTaskDialog(viewModel, onDismiss = { showAddDialog = false }, snackbarHostState = globalSnackbarHostState)
                        AddDialogType.Schedule -> com.wannn120.scheduleorganizer.ui.component.AddScheduleDialog(viewModel, onDismiss = { showAddDialog = false }, snackbarHostState = globalSnackbarHostState)
                    }
                }
                if (showManageCourses) {
                    com.wannn120.scheduleorganizer.ui.component.ManageCoursesDialog(viewModel, onDismiss = { showManageCourses = false })
                }

                Box(Modifier.padding(innerPadding)) {
                    NavHost(
                        navController,
                        startDestination = Screen.Home.route,
                        Modifier.fillMaxSize()
                    ) {
                        composable(Screen.Home.route) {
                            HomeScreen(
                                viewModel,
                                onOpenNotes = { navController.navigate(Screen.Notes.route) }
                            )
                        }
                        composable(Screen.Jadwal.route) { JadwalScreen(viewModel) }
                        composable(Screen.Tugas.route) { TugasScreen(viewModel) }
                        composable(Screen.Stats.route) { StatsScreen(viewModel) }
                        composable(Screen.Notes.route) {
                            NotesScreen(
                                viewModel,
                                onOpenProfile = { scope.launch { drawerState.open() } },
                                onOpenChat = { navController.navigate(Screen.Chat.route) }
                            )
                        }
                        composable(Screen.Chat.route) { ChatScreen(viewModel) }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        SnackbarHost(hostState = globalSnackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerMenuItem(icon: String, label: String, trailingText: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (trailingText != null) {
            Text(text = trailingText, fontSize = 12.sp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(end = 4.dp))
        }
        Text(text = "›", fontSize = 16.sp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}
