package com.example.scheduleorganizer

import android.os.Bundle
import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import com.example.scheduleorganizer.data.AppDatabase
import com.example.scheduleorganizer.data.AppRepository
import com.example.scheduleorganizer.ui.MainViewModel
import com.example.scheduleorganizer.ui.MainViewModelFactory
import kotlinx.coroutines.launch
import com.example.scheduleorganizer.ui.screen.*
import com.example.scheduleorganizer.ui.theme.ScheduleOrganizerTheme
import com.example.scheduleorganizer.ui.theme.TempoIndigo
import com.example.scheduleorganizer.ui.theme.TempoPurple
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import com.example.scheduleorganizer.util.BackupManager
import com.example.scheduleorganizer.util.ConsistencyManager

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

    if (showOnboardingDialog) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Selamat datang!", fontWeight = FontWeight.Bold) },
            text = {
                Column {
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
        Screen.Profil
    )

    val drawerScreens = listOf(
        Screen.Home,
        Screen.Jadwal,
        Screen.Tugas,
        Screen.Stats,
        Screen.Notes,
        Screen.Tour,
        Screen.Profil,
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
                ModalDrawerSheet {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Schedule Organizer",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    drawerScreens.forEach { screen ->
                        NavigationDrawerItem(
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(screen.icon, contentDescription = null) },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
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
                        tonalElevation = 8.dp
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
                                .background(Brush.linearGradient(listOf(TempoIndigo, TempoPurple)), CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(24.dp))
                        }
                    }
                }
            ) { innerPadding ->
                if (showAddMenuDialog) {
                    AlertDialog(
                        onDismissRequest = { showAddMenuDialog = false },
                        title = { Text("Tambah Baru", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        AddDialogType.Task -> com.example.scheduleorganizer.ui.component.AddTaskDialog(viewModel, onDismiss = { showAddDialog = false }, snackbarHostState = globalSnackbarHostState)
                        AddDialogType.Schedule -> com.example.scheduleorganizer.ui.component.AddScheduleDialog(viewModel, onDismiss = { showAddDialog = false }, snackbarHostState = globalSnackbarHostState)
                    }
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
                        composable(Screen.Profil.route) { ProfilScreen(viewModel) }
                        composable(Screen.Notes.route) {
                            NotesScreen(
                                viewModel,
                                onOpenProfile = { navController.navigate(Screen.Profil.route) },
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
