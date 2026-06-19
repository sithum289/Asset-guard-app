package com.assetguard.app

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.assetguard.app.data.AssetEntity
import com.assetguard.app.data.AssetHistoryEntity
import com.assetguard.app.data.AssetRepository
import com.assetguard.app.data.DashboardReport
import com.assetguard.app.data.RemotePost
import com.assetguard.app.data.ReminderEntity
import com.assetguard.app.data.UserEntity
import com.assetguard.app.ui.theme.AssetGuardTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AssetGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: AssetGuardViewModel = viewModel()
                    val user by viewModel.currentUser.collectAsStateWithLifecycle()
                    val snackbar = remember { SnackbarHostState() }
                    val message by viewModel.message.collectAsStateWithLifecycle()

                    LaunchedEffect(message) {
                        message?.let {
                            snackbar.showSnackbar(it)
                            viewModel.clearMessage()
                        }
                    }

                    AssetGuardApp(viewModel, snackbar)
                }
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AssetGuardViewModel(application: android.app.Application) : AndroidViewModel(application) {
    private val repository: AssetRepository = (application as AssetGuardApplication).repository

    val currentUser = MutableStateFlow<UserEntity?>(null)
    val query = MutableStateFlow("")
    val message = MutableStateFlow<String?>(null)
    val remoteUpdates = MutableStateFlow<List<RemotePost>>(emptyList())

    val assets: StateFlow<List<AssetEntity>> = query
        .flatMapLatest(repository::searchAssets)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val report: StateFlow<DashboardReport> = repository.report()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardReport())

    val histories: StateFlow<List<AssetHistoryEntity>> = repository.histories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val users: StateFlow<List<UserEntity>> = repository.users()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.restoreFromFirebase()
        }
    }

    fun register(name: String, email: String, password: String, role: String) = viewModelScope.launch {
        repository.register(name, email, password, role)
            .onSuccess { message.value = "$role account created" }
            .onFailure { message.value = it.message }
    }

    fun login(email: String, password: String) = viewModelScope.launch {
        repository.login(email, password)
            .onSuccess { currentUser.value = it; message.value = "Welcome ${it.name}" }
            .onFailure { message.value = it.message }
    }

    fun adminLogin(email: String, password: String) {
        if (email.trim() == "admin" && password == "admin123") {
            currentUser.value = UserEntity(
                id = -1,
                name = "Admin",
                email = "admin@assetguard.local",
                passwordHash = "",
                role = "Admin"
            )
            message.value = "Welcome Admin"
        } else {
            message.value = "Invalid admin login"
        }
    }

    fun loginForRole(email: String, password: String, requiredRole: String) = viewModelScope.launch {
        repository.login(email, password)
            .onSuccess {
                if (it.role == requiredRole || it.role == "Admin") {
                    currentUser.value = it
                    message.value = "Welcome ${it.name}"
                } else {
                    message.value = "This action needs $requiredRole access. This account is ${it.role}."
                }
            }
            .onFailure { message.value = it.message }
    }

    fun deleteUser(user: UserEntity) = viewModelScope.launch {
        repository.deleteUser(user)
        message.value = "Account deleted"
    }

    fun logout() {
        currentUser.value = null
    }

    fun saveAsset(asset: AssetEntity) = viewModelScope.launch {
        repository.saveAsset(asset, currentUser.value?.name ?: "Unknown")
        message.value = "Asset saved"
    }

    fun deleteAsset(asset: AssetEntity) = viewModelScope.launch {
        repository.deleteAsset(asset)
        message.value = "Asset deleted"
    }

    fun assign(barcode: String, target: String, project: String, assignType: String) = viewModelScope.launch {
        repository.assignAsset(barcode, target, project, assignType, currentUser.value?.name ?: "Unknown")
            .onSuccess { message.value = "Asset assigned" }
            .onFailure { message.value = it.message }
    }

    fun updateRepair(
        barcode: String,
        status: String,
        repairDetails: String,
        brokenReason: String,
        repairDate: String,
        deadlineDate: String
    ) = viewModelScope.launch {
        repository.updateRepair(
            barcode = barcode,
            status = status,
            repairDetails = repairDetails,
            brokenReason = brokenReason,
            repairDate = repairDate,
            deadlineDate = deadlineDate,
            actor = currentUser.value?.name ?: "Unknown"
        ).onSuccess { message.value = "Repair details saved" }
            .onFailure { message.value = it.message }
    }

    fun addReminder(barcode: String, title: String, deadlineDate: String, repairDate: String, note: String) =
        viewModelScope.launch {
            repository.addReminder(
                barcode = barcode,
                title = title,
                deadlineDate = deadlineDate,
                repairDate = repairDate,
                note = note,
                actor = currentUser.value?.name ?: "Unknown"
            ).onSuccess { message.value = "Reminder added" }
                .onFailure { message.value = it.message }
        }

    fun audit(
        barcode: String,
        latitude: Double?,
        longitude: Double?,
        status: String,
        note: String,
        photoUri: String?
    ) = viewModelScope.launch {
        val verifier = currentUser.value?.name ?: "Unknown"
        repository.auditAsset(barcode, verifier, latitude, longitude, status, note, photoUri)
            .onSuccess { message.value = "Asset verified" }
            .onFailure { message.value = it.message }
    }

    fun loadRemoteUpdates() = viewModelScope.launch {
        runCatching { repository.managementUpdates() }
            .onSuccess { remoteUpdates.value = it }
            .onFailure { message.value = "Remote API unavailable: ${it.message}" }
    }

    fun clearMessage() {
        message.value = null
    }
}

private enum class Screen { Home, Directory, Add, Assign, AssignEmployee, Audit, Repair, Reminders, Reports, History, Accounts }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetGuardApp(viewModel: AssetGuardViewModel, snackbar: SnackbarHostState) {
    var screen by remember { mutableStateOf(Screen.Home) }
    var editingAsset by remember { mutableStateOf<AssetEntity?>(null) }
    var requiredLoginRole by remember { mutableStateOf<String?>(null) }
    var pendingScreen by remember { mutableStateOf<Screen?>(null) }
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val visibleScreens = user.menuScreens()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = requiredLoginRole != null) {
        requiredLoginRole = null
        pendingScreen = null
    }
    BackHandler(enabled = requiredLoginRole == null && screen != Screen.Home) {
        editingAsset = null
        screen = Screen.Home
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFFD9F8FF), Color(0xFFF0E2FF))))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Asset Guard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF07094D))
                    Text(user?.name ?: "Guest", style = MaterialTheme.typography.titleMedium)
                    Text(user?.role ?: "Open dashboard", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                visibleScreens.forEach { item ->
                    NavigationDrawerItem(
                        selected = screen == item,
                        onClick = {
                            if (item == Screen.Add) editingAsset = null
                            screen = item
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(item.icon(), contentDescription = item.title()) },
                        label = { Text(item.title()) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                NavigationDrawerItem(
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        if (user == null) {
                            requiredLoginRole = "Admin"
                            pendingScreen = Screen.Accounts
                            screen = Screen.Home
                        } else {
                            viewModel.logout()
                            screen = Screen.Home
                        }
                    },
                    icon = { Icon(if (user == null) Icons.Default.PersonAdd else Icons.Default.Logout, contentDescription = null) },
                    label = { Text(if (user == null) "Admin Login" else "Logout") },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(screen.title()) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        if (user != null) {
                            IconButton(onClick = {
                                viewModel.logout()
                                screen = Screen.Home
                                requiredLoginRole = null
                                pendingScreen = null
                                editingAsset = null
                            }) {
                                Icon(Icons.Default.Logout, contentDescription = "Logout")
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (screen == Screen.Directory && visibleScreens.contains(Screen.Add)) {
                    FloatingActionButton(onClick = {
                        editingAsset = null
                        screen = Screen.Add
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add asset")
                    }
                }
            }
        ) { padding ->
            if (requiredLoginRole != null) {
                AccessLoginScreen(
                    viewModel = viewModel,
                    padding = padding,
                    requiredRole = requiredLoginRole!!,
                    onCancel = {
                        requiredLoginRole = null
                        pendingScreen = null
                    },
                    onLoggedIn = {
                        requiredLoginRole = null
                        screen = pendingScreen ?: Screen.Home
                        pendingScreen = null
                    }
                )
            } else when (screen) {
                Screen.Home -> HomeScreen(
                    viewModel = viewModel,
                    padding = padding,
                    onOpen = { target ->
                        val requiredRole = target.requiredRole()
                        if (user.canOpen(target)) {
                            screen = target
                        } else if (requiredRole != null) {
                            pendingScreen = target
                            requiredLoginRole = requiredRole
                        } else {
                            screen = target
                        }
                    }
                )
                Screen.Directory -> DirectoryScreen(
                    viewModel = viewModel,
                    padding = padding,
                    onEdit = {
                        if (user.canOpen(Screen.Add)) {
                            editingAsset = it
                            screen = Screen.Add
                        } else {
                            pendingScreen = Screen.Add
                            requiredLoginRole = Screen.Add.requiredRole()
                        }
                    }
                )
                Screen.Add -> AssetFormScreen(
                    viewModel = viewModel,
                    padding = padding,
                    existing = editingAsset,
                    onSaved = {
                        editingAsset = null
                        screen = Screen.Directory
                    }
                )
                Screen.Assign -> AssignmentScreen(viewModel, padding, forcedAssignType = "Branch to Site Manager")
                Screen.AssignEmployee -> AssignmentScreen(viewModel, padding, forcedAssignType = "Site Manager to Employee")
                Screen.Audit -> AuditScreen(viewModel, padding)
                Screen.Repair -> RepairScreen(viewModel, padding)
                Screen.Reminders -> RemindersScreen(viewModel, padding)
                Screen.Reports -> ReportsScreen(viewModel, padding)
                Screen.History -> HistoryScreen(viewModel, padding)
                Screen.Accounts -> AccountsScreen(viewModel, padding)
            }
        }
    }
}

private fun UserEntity?.menuScreens(): List<Screen> =
    when (this?.role) {
        "Admin" -> listOf(Screen.Home, Screen.Directory, Screen.Add, Screen.Assign, Screen.AssignEmployee, Screen.Audit, Screen.Repair, Screen.Reminders, Screen.Reports, Screen.History, Screen.Accounts)
        "Assign Officer" -> listOf(Screen.Home, Screen.Directory, Screen.Add, Screen.Assign, Screen.Reports)
        "Site Manager" -> listOf(Screen.Home, Screen.Directory, Screen.AssignEmployee, Screen.Repair, Screen.Reminders)
        "Audit Officer" -> listOf(Screen.Home, Screen.Directory, Screen.Audit, Screen.History)
        else -> listOf(Screen.Home, Screen.Directory)
    }

private fun UserEntity?.canOpen(screen: Screen): Boolean =
    screen in menuScreens()

private fun Screen.requiredRole(): String? = when (this) {
    Screen.Add, Screen.Assign -> "Assign Officer"
    Screen.AssignEmployee -> "Site Manager"
    Screen.Audit -> "Audit Officer"
    Screen.Repair, Screen.Reminders -> "Site Manager"
    Screen.Reports, Screen.History -> "Admin"
    Screen.Accounts -> "Admin"
    Screen.Home, Screen.Directory -> null
}

@Composable
private fun HomeScreen(viewModel: AssetGuardViewModel, padding: PaddingValues, onOpen: (Screen) -> Unit) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val report by viewModel.report.collectAsStateWithLifecycle()
    val actions = if (user == null) {
        listOf(Screen.Directory, Screen.Add, Screen.Assign, Screen.AssignEmployee, Screen.Audit, Screen.Repair, Screen.Reminders, Screen.Reports, Screen.History)
    } else {
        user.menuScreens().filter { it != Screen.Home }.sortedBy { if (it == Screen.Accounts) 0 else 1 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(user?.name?.let { "Hi $it!" } ?: "Hi!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${user?.role ?: "Asset Guard"} dashboard", style = MaterialTheme.typography.bodyLarge)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatBubble("Assets", report.totalAssets.toString(), Modifier.weight(1f))
                StatBubble("Assigned", report.assignedAssets.toString(), Modifier.weight(1f))
                StatBubble("Audit", report.auditedAssets.toString(), Modifier.weight(1f))
            }
        }
        items(actions, key = { it.name }) { action ->
            FeatureCard(
                title = action.title(),
                subtitle = action.subtitle(),
                colors = action.cardColors(),
                onClick = { onOpen(action) }
            )
        }
    }
}

@Composable
private fun StatBubble(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFFF4F5FA))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.Bold, color = Color(0xFF07094D))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, colors: List<Color>, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(colors))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF07094D))
            Text(subtitle, color = Color(0xFF17153D))
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("Open")
            }
        }
    }
}

@Composable
private fun AccessLoginScreen(
    viewModel: AssetGuardViewModel,
    padding: PaddingValues,
    requiredRole: String,
    onCancel: () -> Unit,
    onLoggedIn: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    var email by remember(requiredRole) { mutableStateOf(if (requiredRole == "Admin") "admin" else "") }
    var password by remember(requiredRole) { mutableStateOf(if (requiredRole == "Admin") "admin123" else "") }

    LaunchedEffect(user, requiredRole) {
        val loggedInUser = user
        if (loggedInUser != null && (loggedInUser.role == requiredRole || loggedInUser.role == "Admin")) {
            onLoggedIn()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("$requiredRole Access", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (requiredRole == "Admin") "Use the default admin login to manage accounts." else "Login with an account created by Admin.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(email, { email = it }, label = { Text(if (requiredRole == "Admin") "Admin username" else "Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            password,
            { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (requiredRole == "Admin") {
                    viewModel.adminLogin(email, password)
                } else {
                    viewModel.loginForRole(email, password, requiredRole)
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("Login")
        }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Back to app")
        }
    }
}

private fun Screen.title(): String = when (this) {
    Screen.Directory -> "Asset Directory"
    Screen.Add -> "Add Asset"
    Screen.Assign -> "Assign To Site Manager"
    Screen.AssignEmployee -> "Assign To Employee"
    Screen.Audit -> "Audit Asset"
    Screen.Repair -> "Repair Status"
    Screen.Reminders -> "Reminders"
    Screen.Reports -> "Reports"
    Screen.History -> "Asset History"
    Screen.Accounts -> "Create Accounts"
    Screen.Home -> "Home"
}

private fun Screen.icon(): ImageVector = when (this) {
    Screen.Home -> Icons.Default.Inventory
    Screen.Directory -> Icons.Default.Search
    Screen.Add -> Icons.Default.Add
    Screen.Assign -> Icons.Default.QrCodeScanner
    Screen.AssignEmployee -> Icons.Default.QrCodeScanner
    Screen.Audit -> Icons.Default.AssignmentTurnedIn
    Screen.Repair -> Icons.Default.Build
    Screen.Reminders -> Icons.Default.Notifications
    Screen.Reports -> Icons.Default.Summarize
    Screen.History -> Icons.Default.History
    Screen.Accounts -> Icons.Default.PersonAdd
}

private fun Screen.subtitle(): String = when (this) {
    Screen.Directory -> "Search by text or scan QR to find equipment quickly."
    Screen.Add -> "Register tools with serial numbers, QR codes, and photos."
    Screen.Assign -> "Assign assets from branch to selected site managers."
    Screen.AssignEmployee -> "Site managers assign received assets to employees."
    Screen.Audit -> "Verify assets with status, photo, GPS, and notes."
    Screen.Repair -> "Track broken reasons, repair details, and deadlines."
    Screen.Reminders -> "Add easy repair and deadline reminders."
    Screen.Reports -> "View site details and management summaries."
    Screen.History -> "Follow every asset action from one timeline."
    Screen.Accounts -> "Admin creates role accounts for the team."
    Screen.Home -> "Dashboard"
}

private fun Screen.cardColors(): List<Color> = when (this) {
    Screen.Directory -> listOf(Color(0xFFC8F5FF), Color(0xFFE9FBFF))
    Screen.Add -> listOf(Color(0xFFEBCBFF), Color(0xFFFFE5F6))
    Screen.Assign -> listOf(Color(0xFFC6F8DF), Color(0xFFE8FFF2))
    Screen.AssignEmployee -> listOf(Color(0xFFD5F3C7), Color(0xFFF0FFE8))
    Screen.Audit -> listOf(Color(0xFFFFE1A8), Color(0xFFFFF4D4))
    Screen.Repair -> listOf(Color(0xFFFFC7C2), Color(0xFFFFEBE8))
    Screen.Reminders -> listOf(Color(0xFFD7D0FF), Color(0xFFF0EDFF))
    Screen.Reports -> listOf(Color(0xFFC9F0FF), Color(0xFFE9FAFF))
    Screen.History -> listOf(Color(0xFFE6E8EF), Color(0xFFFFFFFF))
    Screen.Accounts -> listOf(Color(0xFFDFFFD0), Color(0xFFF3FFE9))
    Screen.Home -> listOf(Color(0xFFFFFFFF), Color(0xFFF6F6FF))
}

@Composable
private fun AuthScreen(viewModel: AssetGuardViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Asset Guard", style = MaterialTheme.typography.headlineLarge)
        Text("Login with an account created by Admin", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            password,
            { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { viewModel.login(email, password) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Login")
        }
    }
}

@Composable
private fun AccountsScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    val users by viewModel.users.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Site Manager") }
    var editingAccountId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Create Role Accounts", style = MaterialTheme.typography.headlineSmall) }
        item { Text("Use the same email to reset password or change role.", style = MaterialTheme.typography.bodyMedium) }
        item {
            Card {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    RoleSelector(selectedRole = role, onRoleSelected = { role = it })
                    Button(
                        onClick = {
                            viewModel.register(name, email, password, role)
                            editingAccountId = null
                            name = ""
                            email = ""
                            password = ""
                            role = "Site Manager"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (editingAccountId == null) "Create Account" else "Update Account")
                    }
                    if (editingAccountId != null) {
                        TextButton(
                            onClick = {
                                editingAccountId = null
                                name = ""
                                email = ""
                                password = ""
                                role = "Site Manager"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel Edit")
                        }
                    }
                }
            }
        }
        item { Text("Accounts", style = MaterialTheme.typography.titleMedium) }
        items(users, key = { it.id }) { user ->
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium)
                    Text(user.role)
                    Text(user.email)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                editingAccountId = user.id
                                name = user.name
                                email = user.email
                                password = ""
                                role = user.role
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, null)
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = {
                                if (editingAccountId == user.id) {
                                    editingAccountId = null
                                    name = ""
                                    email = ""
                                    password = ""
                                    role = "Site Manager"
                                }
                                viewModel.deleteUser(user)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Delete, null)
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSelector(selectedRole: String, onRoleSelected: (String) -> Unit) {
    val roles = listOf("Admin", "Assign Officer", "Site Manager", "Audit Officer")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Role", style = MaterialTheme.typography.labelLarge)
        roles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { role ->
                    val selected = selectedRole == role
                    val modifier = Modifier.weight(1f)
                    if (selected) {
                        Button(onClick = { onRoleSelected(role) }, modifier = modifier) { Text(role) }
                    } else {
                        OutlinedButton(onClick = { onRoleSelected(role) }, modifier = modifier) { Text(role) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatePickerField(label: String, value: String, onDateSelected: (String) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    onDateSelected("%04d-%02d-%02d".format(year, month + 1, day))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("$label: ${value.ifBlank { "Select date" }}")
    }
}

@Composable
private fun DirectoryScreen(
    viewModel: AssetGuardViewModel,
    padding: PaddingValues,
    onEdit: (AssetEntity) -> Unit
) {
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code -> viewModel.query.value = code }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.query.value = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    label = { Text("Search equipment, serial, site, barcode") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan QR to search")) }) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR to search")
                }
            }
        }
        items(assets, key = { it.id }) { asset ->
            AssetCard(asset, onEdit = { onEdit(asset) }, onDelete = { viewModel.deleteAsset(asset) })
        }
    }
}

@Composable
private fun AssetCard(asset: AssetEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(
                model = asset.imageUri,
                contentDescription = asset.name,
                modifier = Modifier.size(82.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = MaterialTheme.typography.titleMedium)
                Text("${asset.category} | ${asset.serialNumber}")
                Text("Site: ${asset.site}")
                Text("Barcode: ${asset.barcode}")
                Text("Status: ${asset.status}${asset.assignedTo?.let { " to $it" } ?: ""}")
                asset.siteManager?.let { Text("Site manager: $it") }
                asset.employeeName?.let { Text("Employee: $it") }
                asset.repairDate?.takeIf { it.isNotBlank() }?.let { Text("Repair date: $it") }
                asset.deadlineDate?.takeIf { it.isNotBlank() }?.let { Text("Deadline: $it") }
                asset.brokenReason?.takeIf { it.isNotBlank() }?.let { Text("Broken reason: $it") }
                asset.lastAuditAt?.let { Text("Last audit: ${it.formatTime()}") }
                asset.lastAuditStatus?.let { Text("Audit status: $it") }
                asset.lastAuditNote?.takeIf { it.isNotBlank() }?.let { Text("Audit note: $it") }
                asset.lastAuditPhotoUri?.let {
                    AsyncImage(model = it, contentDescription = "Last audit photo", modifier = Modifier.fillMaxWidth().height(96.dp))
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                }
            }
        }
    }
}

@Composable
private fun AssetFormScreen(
    viewModel: AssetGuardViewModel,
    padding: PaddingValues,
    existing: AssetEntity?,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category.orEmpty()) }
    var serial by remember(existing?.id) { mutableStateOf(existing?.serialNumber.orEmpty()) }
    var purchaseDate by remember(existing?.id) { mutableStateOf(existing?.purchaseDate.orEmpty()) }
    var site by remember(existing?.id) { mutableStateOf(existing?.site.orEmpty()) }
    var barcode by remember(existing?.id) { mutableStateOf(existing?.barcode.orEmpty()) }
    var imageUri by remember(existing?.id) { mutableStateOf(existing?.imageUri?.let(Uri::parse)) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var photoRefreshKey by remember { mutableStateOf(0) }
    var photoUris by remember(existing?.id) { mutableStateOf(existing?.photoUris.orEmpty()) }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code ->
            barcode = code
            if (serial.isBlank()) serial = code.autoSerial()
        }
    }
    val serialScanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code ->
            serial = code.autoSerial()
            if (barcode.isBlank()) barcode = code
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val capturedUri = pendingPhotoUri
        if (saved && capturedUri != null) {
            imageUri = capturedUri
            photoUris = (photoUris.split("|").filter { it.isNotBlank() } + capturedUri.toString()).joinToString("|")
            pendingPhotoUri = null
            photoRefreshKey++
        } else {
            pendingPhotoUri = null
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val newUri = context.newImageUri()
            pendingPhotoUri = newUri
            photoLauncher.launch(newUri)
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scope.launch {
                val hasFineLocation = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasFineLocation) {
                    runCatching {
                        val client = LocationServices.getFusedLocationProviderClient(context)
                        client.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            CancellationTokenSource().token
                        ).await()
                    }.onSuccess { location ->
                        if (location != null) {
                            site = context.locationTag(location.latitude, location.longitude)
                        }
                    }.onFailure {
                        site = "Location unavailable"
                    }
                }
            }
        }
    }

    fun saveAssetForm() {
        val updatedAsset = if (existing == null) {
            AssetEntity(
                name = name,
                category = category,
                serialNumber = serial,
                purchaseDate = purchaseDate,
                site = site,
                barcode = barcode,
                imageUri = imageUri?.toString(),
                photoUris = photoUris
            )
        } else {
            existing.copy(
                name = name,
                category = category,
                serialNumber = serial,
                purchaseDate = purchaseDate,
                site = site,
                barcode = barcode,
                imageUri = imageUri?.toString(),
                photoUris = photoUris
            )
        }
        viewModel.saveAsset(updatedAsset)
        onSaved()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(if (existing == null) "Add New Asset" else "Edit Asset", style = MaterialTheme.typography.headlineSmall)
            }
            item {
                OutlinedTextField(name, { name = it }, label = { Text("Asset name") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                Text("Serial number: ${serial.ifBlank { "Scan QR or autofill" }}", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { serialScanLauncher.launch(ScanOptions().setPrompt("Scan QR to autofill serial number")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, null)
                        Text("Scan Serial QR")
                    }
                    OutlinedButton(
                        onClick = { serial = barcode.ifBlank { name }.autoSerial() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Autofill Serial")
                    }
                }
            }
            item {
                DatePickerField("Purchase date", purchaseDate) { purchaseDate = it }
            }
            item {
                OutlinedTextField(site, { site = it }, label = { Text("Current site") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedButton(
                    onClick = { locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.LocationOn, null)
                    Text("Use Map Location")
                }
            }
            item {
                OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode / QR value") }, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan asset barcode or QR")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.QrCodeScanner, null)
                        Text("Scan Asset QR")
                    }
                    OutlinedButton(
                        onClick = { cameraPermission.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, null)
                        Text("Add Photo")
                    }
                }
            }
            item {
                Text("Photo preview", style = MaterialTheme.typography.titleMedium)
                if (imageUri == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFEFF2F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No photo added")
                    }
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUri)
                            .memoryCacheKey("${imageUri}-$photoRefreshKey")
                            .diskCacheKey("${imageUri}-$photoRefreshKey")
                            .crossfade(true)
                            .build(),
                        contentDescription = "Asset image",
                        modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
        Button(
            onClick = { saveAssetForm() },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(if (existing == null) "Save Asset" else "Update Asset")
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AssignmentScreen(
    viewModel: AssetGuardViewModel,
    padding: PaddingValues,
    forcedAssignType: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var barcode by remember { mutableStateOf("") }
    var targetName by remember { mutableStateOf("") }
    var project by remember { mutableStateOf("") }
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    val siteManagers = users.filter { it.role == "Site Manager" }
    val assignType = forcedAssignType ?: when (user?.role) {
        "Site Manager" -> "Site Manager to Employee"
        else -> "Branch to Site Manager"
    }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code -> barcode = code }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scope.launch {
                val hasFineLocation = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasFineLocation) {
                    runCatching {
                        val client = LocationServices.getFusedLocationProviderClient(context)
                        client.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            CancellationTokenSource().token
                        ).await()
                    }.onSuccess { location ->
                        if (location != null) {
                            project = context.locationTag(location.latitude, location.longitude)
                        }
                    }.onFailure {
                        project = "Location unavailable"
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Assign Asset", style = MaterialTheme.typography.headlineSmall)
        Text(assignType, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(barcode, { barcode = it }, label = { Text("Scanned barcode / QR") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan asset to assign")) }) {
            Icon(Icons.Default.QrCodeScanner, null)
            Text("Scan Asset")
        }
        if (assignType == "Branch to Site Manager") {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = targetName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select site manager") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    if (siteManagers.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No site managers created") },
                            onClick = { expanded = false }
                        )
                    } else {
                        siteManagers.forEach { manager ->
                            DropdownMenuItem(
                                text = { Text("${manager.name} (${manager.email})") },
                                onClick = {
                                    targetName = manager.name
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                targetName,
                { targetName = it },
                label = { Text("Employee name") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(project, { project = it }, label = { Text("Project / map location") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = { locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.LocationOn, null)
            Text("Use Map Location")
        }
        Button(onClick = { viewModel.assign(barcode, targetName, project, assignType) }, modifier = Modifier.fillMaxWidth()) {
            Text("Assign")
        }
    }
}

@Composable
private fun AuditScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var barcode by remember { mutableStateOf("") }
    var auditStatus by remember { mutableStateOf("Present") }
    var auditNote by remember { mutableStateOf("") }
    var auditPhotoUri by remember { mutableStateOf<Uri?>(null) }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code -> barcode = code }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (!saved) auditPhotoUri = null
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val newUri = context.newImageUri()
            auditPhotoUri = newUri
            photoLauncher.launch(newUri)
        }
    }
    fun saveAudit(latitude: Double?, longitude: Double?) {
        viewModel.audit(
            barcode = barcode,
            latitude = latitude,
            longitude = longitude,
            status = auditStatus,
            note = auditNote,
            photoUri = auditPhotoUri?.toString()
        )
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scope.launch {
                val hasFineLocation = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasFineLocation) {
                    runCatching {
                        val client = LocationServices.getFusedLocationProviderClient(context)
                        client.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            CancellationTokenSource().token
                        ).await()
                    }.onSuccess { location ->
                        saveAudit(location?.latitude, location?.longitude)
                    }.onFailure {
                        saveAudit(null, null)
                    }
                } else {
                    saveAudit(null, null)
                }
            }
        } else {
            saveAudit(null, null)
        }
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Asset Audit Mode", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode / QR") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan asset to verify")) }) {
            Icon(Icons.Default.QrCodeScanner, null)
            Text("Scan Asset")
        }
        Text("Audit status", style = MaterialTheme.typography.titleMedium)
        listOf("Present", "Missing", "Damaged", "Needs repair").chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { status ->
                    if (auditStatus == status) {
                        Button(onClick = { auditStatus = status }, modifier = Modifier.weight(1f)) { Text(status) }
                    } else {
                        OutlinedButton(onClick = { auditStatus = status }, modifier = Modifier.weight(1f)) { Text(status) }
                    }
                }
            }
        }
        OutlinedTextField(
            auditNote,
            { auditNote = it },
            label = { Text("Audit note / condition details") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = { cameraPermission.launch(Manifest.permission.CAMERA) }) {
            Icon(Icons.Default.CameraAlt, null)
            Text("Add Audit Photo")
        }
        auditPhotoUri?.let {
            AsyncImage(model = it, contentDescription = "Audit photo", modifier = Modifier.fillMaxWidth().height(160.dp))
        }
        Button(onClick = { locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.LocationOn, null)
            Text("Save Audit With GPS")
        }
        OutlinedButton(onClick = { saveAudit(null, null) }, modifier = Modifier.fillMaxWidth()) {
            Text("Save Audit Without GPS")
        }
    }
}

@Composable
private fun RepairScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    var barcode by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Needs repair") }
    var repairDetails by remember { mutableStateOf("") }
    var brokenReason by remember { mutableStateOf("") }
    var repairDate by remember { mutableStateOf("") }
    var deadlineDate by remember { mutableStateOf("") }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code -> barcode = code }
    }

    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Repair & Broken Details", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode / QR") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan asset for repair update")) }) {
            Icon(Icons.Default.QrCodeScanner, null)
            Text("Scan Asset")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Needs repair", "Under repair", "Broken", "Ready").forEach { option ->
                if (status == option) {
                    Button(onClick = { status = option }, modifier = Modifier.weight(1f)) { Text(option) }
                } else {
                    OutlinedButton(onClick = { status = option }, modifier = Modifier.weight(1f)) { Text(option) }
                }
            }
        }
        OutlinedTextField(brokenReason, { brokenReason = it }, label = { Text("Broken reason") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(repairDetails, { repairDetails = it }, label = { Text("Repair details") }, modifier = Modifier.fillMaxWidth())
        DatePickerField("Repair date", repairDate) { repairDate = it }
        DatePickerField("Deadline", deadlineDate) { deadlineDate = it }
        Button(
            onClick = { viewModel.updateRepair(barcode, status, repairDetails, brokenReason, repairDate, deadlineDate) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Repair Status")
        }
    }
}

@Composable
private fun RemindersScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var barcode by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var deadlineDate by remember { mutableStateOf("") }
    var repairDate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) {
        it.contents?.let { code -> barcode = code }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Reminders", style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(barcode, { barcode = it }, label = { Text("Asset barcode / QR") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { scanLauncher.launch(ScanOptions().setPrompt("Scan asset for reminder")) }) {
                        Icon(Icons.Default.QrCodeScanner, null)
                        Text("Scan Asset")
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Reminder title") }, modifier = Modifier.fillMaxWidth())
                    DatePickerField("Deadline", deadlineDate) { deadlineDate = it }
                    DatePickerField("Repair date", repairDate) { repairDate = it }
                    OutlinedTextField(note, { note = it }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { viewModel.addReminder(barcode, title, deadlineDate, repairDate, note) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Reminder")
                    }
                }
            }
        }
        items(reminders, key = { it.id }) { reminder ->
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                    Text("Asset: ${reminder.assetBarcode}")
                    Text("Deadline: ${reminder.deadlineDate}")
                    Text("Repair date: ${reminder.repairDate}")
                    Text(reminder.note)
                    Text("By ${reminder.createdBy}")
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    val histories by viewModel.histories.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Asset History", style = MaterialTheme.typography.headlineSmall) }
        items(histories, key = { it.id }) { history ->
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(history.action, style = MaterialTheme.typography.titleMedium)
                    Text("Asset: ${history.assetBarcode}")
                    Text("Actor: ${history.actor}")
                    Text(history.details)
                    Text(history.createdAt.formatTime())
                }
            }
        }
    }
}

@Composable
private fun ReportsScreen(viewModel: AssetGuardViewModel, padding: PaddingValues) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Management Reports", style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total assets: ${report.totalAssets}")
                    Text("Assigned assets: ${report.assignedAssets}")
                    Text("Available assets: ${report.availableAssets}")
                    Text("Audited assets: ${report.auditedAssets}")
                    Text("Assets needing audit: ${report.missingAuditAssets}")
                }
            }
        }
        item {
            Text("Site Details", style = MaterialTheme.typography.titleMedium)
        }
        items(assets.groupBy { it.site }.toList(), key = { it.first }) { (site, siteAssets) ->
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(site.ifBlank { "No site" }, style = MaterialTheme.typography.titleSmall)
                    Text("Assets: ${siteAssets.size}")
                    Text("Assigned: ${siteAssets.count { it.assignedTo != null }}")
                    Text("Repair/Broken: ${siteAssets.count { it.status.contains("repair", true) || it.status.contains("broken", true) }}")
                }
            }
        }
    }
}

private fun android.content.Context.newImageUri(): Uri {
    val directory = File(cacheDir, "images").apply { mkdirs() }
    val file = File.createTempFile("asset_${System.currentTimeMillis()}", ".jpg", directory)
    return FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
}

private fun android.content.Context.locationTag(latitude: Double, longitude: Double): String {
    val fallback = "Pinned map location"
    return runCatching {
        val address = Geocoder(this, Locale.getDefault())
            .getFromLocation(latitude, longitude, 1)
            ?.firstOrNull()
            ?: return fallback

        listOfNotNull(
            address.featureName,
            address.subLocality,
            address.locality,
            address.adminArea
        )
            .distinct()
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { address.getAddressLine(0) ?: fallback }
    }.getOrElse { fallback }
}

private fun Long.formatTime(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(this))

private fun String.autoSerial(): String {
    val cleaned = filter { it.isLetterOrDigit() }.uppercase().takeLast(8)
    return if (cleaned.isBlank()) "SN-${System.currentTimeMillis().toString().takeLast(6)}" else "SN-$cleaned"
}
