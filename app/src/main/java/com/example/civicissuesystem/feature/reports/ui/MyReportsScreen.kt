package com.example.civicissuesystem.feature.reports.ui

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.example.civicissuesystem.NotificationHelper
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.data.models.ReportUpdate
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// --- Copied from MainActivity.kt ---
data class BottomNavigationItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val hasNews: Boolean,
    val badgeCount: Int? = null,
    val onClick: () -> Unit = {}
)
// --- End of copy ---


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyReportsScreen(
    navController: NavController,
    viewModel: MyReportsViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val authUser = SocketManager.getAuthUser()

    // Launcher for requesting notification permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted: Boolean ->
            if (isGranted) {
                Toast.makeText(context, "Notification permission granted", Toast.LENGTH_SHORT).show()
                SocketManager.fetchReportsByIds((authUser?.reports ?: "") as List<String>)
            } else {
                Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    )

    // Request notification permission when the screen starts
    LaunchedEffect(key1 = Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionStatus = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionStatus != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (authUser != null && authUser.reports.isNotEmpty()) {
            SocketManager.fetchReportsByIds(authUser.reports)
        }

        // Observe notification events and show a notification
        viewModel.notificationEvents.collectLatest { (reportId, message) ->
            NotificationHelper.showNotification(
                context,
                reportId,
                "Report Status Update",
                message
            )
        }
    }

    // --- Added states from MainActivity.kt ---
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE

    // --- Copied and modified navigation items from MainActivity.kt ---
    // Make sure the routes like "add_content" and "fav_content" exist in your NavGraph
    val bottomNavigationItems = listOf(
        BottomNavigationItem(
            title = "Home",
            selectedIcon = Icons.Default.Home,
            unselectedIcon = Icons.Outlined.Home,
            hasNews = false,
            onClick = {
                // --- MODIFIED: Correct navigation for BottomNav ---
                navController.navigate("logged_in_flow") {
                    // Pop up to the start destination to avoid building a stack
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true // Avoid multiple copies
                    restoreState = true // Restore state when re-navigating
                }
            }
        ),
        BottomNavigationItem(
            title = "Account",
            selectedIcon = Icons.Default.AccountCircle,
            unselectedIcon = Icons.Outlined.AccountCircle,
            hasNews = false,
            badgeCount = null, // !! MODIFIED: Removed NotesViewModel dependency
            onClick = {
                // --- MODIFIED: Navigate to new 'account' route ---
                navController.navigate("account") {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        ),
        BottomNavigationItem(
            title = "Settings",
            selectedIcon = Icons.Default.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            hasNews = true,
            onClick = {
                // --- MODIFIED: Navigate to new 'settings' route ---
                navController.navigate("settings") {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            // Add onClick for settings if needed
        )
    )
    // Assuming this report screen is the "Home" destination, so we select index 0.
    // Change this if this screen corresponds to a different nav item.
    //var selectedIcon by rememberSaveable { mutableIntStateOf(0) }
    // --- End of added logic ---


    // --- WRAPPED in ModalNavigationDrawer ---
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            if (isLandscape) {
                DrawerContent(
                    navController = navController as NavHostController, // Cast if necessary, or pass NavHostController
                    onCloseDrawer = {
                        scope.launch {
                            drawerState.close()
                        }
                    },
                )
            }
        }
    ) {
        Scaffold(
            // --- MODIFIED: Added nestedScroll modifier ---
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("My Submitted Reports") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    // --- ADDED: navigationIcon for landscape drawer ---
                    navigationIcon = {
                        if (isLandscape) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        drawerState.open()
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Open drawer",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 8.dp)
                                )
                            }
                        }
                    },
                    // --- ADDED: scrollBehavior ---
                    scrollBehavior = scrollBehavior
                )
            },
            // --- REMOVED: floatingActionButton parameter removed from here ---

            // --- ADDED: bottomBar from MainActivity ---
            // --- ADDED: bottomBar from MainActivity ---
            bottomBar = {
                if (!isLandscape) {
                    NavigationBar {
                        bottomNavigationItems.forEach { item ->
                            NavigationBarItem(
                                // --- MODIFIED: Selection is now hardcoded to index 0 (Home) ---
                                selected = (bottomNavigationItems.indexOf(item) == 0),
                                onClick = {
                                    // --- MODIFIED: Removed the local state update ---
                                    item.onClick()
                                },
                                label = {
                                    Text(text = item.title)
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.badgeCount != null && item.badgeCount > 0) {
                                                Badge {
                                                    Text(text = item.badgeCount.toString())
                                                }
                                            } else if (item.hasNews) {
                                                Badge(
                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            modifier = Modifier.padding(start = 5.dp, end = 5.dp),
                                            imageVector =
                                                // --- MODIFIED: Logic now uses the hardcoded selection ---
                                                if (bottomNavigationItems.indexOf(item) == 0) {
                                                    item.selectedIcon
                                                } else {
                                                    item.unselectedIcon
                                                },
                                            contentDescription = item.title
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            // --- MODIFIED: Wrapped content in a Box to hold both content and FAB ---
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues) // Apply scaffold padding here
            ) {
                // --- Original content logic ---
                if (viewModel.reports.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(), // Removed padding, handled by outer Box
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(
                                "No reports submitted yet.",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Click the + button to create one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize(), // Removed padding, handled by outer Box
                        contentPadding = PaddingValues(16.dp), // Kept internal list padding
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(viewModel.reports, key = { it.id }) { report ->
                            ReportCard(report = report)
                        }
                    }
                }

                // --- ADDED: FAB moved here from Scaffold slot ---
                FloatingActionButton(
                    onClick = { navController.navigate("create_report") },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp) // Standard padding from window edges
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Report New Issue")
                }
            }
        }
    }
}

@Composable
fun ReportCard(report: ReportUpdate) {
    // (Your existing ReportCard code remains unchanged)
    val priorityColor = when (report.priority.lowercase()) {
        "urgent", "high" -> MaterialTheme.colorScheme.errorContainer
        "medium" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val statusDetails = when (report.status.lowercase()) {
        "pending" -> Pair(MaterialTheme.colorScheme.secondaryContainer, Icons.Default.HourglassTop)
        "in_progress" -> Pair(MaterialTheme.colorScheme.primaryContainer, Icons.Default.Sync)
        "resolved" -> Pair(MaterialTheme.colorScheme.tertiaryContainer, Icons.Default.CheckCircle)
        "rejected" -> Pair(MaterialTheme.colorScheme.errorContainer, Icons.Default.Close)
        else -> Pair(MaterialTheme.colorScheme.surfaceVariant, Icons.Default.CheckCircle)
    }
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(report.location.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            if(report.status.lowercase() == "rejected"){
                Text("Reason for Rejection:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(report.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(report.status.replaceFirstChar { it.uppercase() }) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = statusDetails.first),
                    leadingIcon = { Icon(statusDetails.second, contentDescription = "Status Icon", modifier = Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = {},
                    label = { Text(report.priority.replaceFirstChar { it.uppercase() }) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = priorityColor),
                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = "Priority Icon", modifier = Modifier.size(18.dp)) }
                )
            }
        }
    }
}


// --- Copied DrawerContent from MainActivity.kt ---
@Composable
fun DrawerContent(
    navController: NavHostController,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(280.dp)
    ) {
        // Drawer Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Civic App", // You can change this title
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        // Drawer Menu Items
        DrawerMenuItem(
            icon = Icons.Default.Home,
            text = "Home",
            onClick = {
                onCloseDrawer()
                // --- MODIFIED: Added launchSingleTop to prevent relaunching the screen ---
                navController.navigate("logged_in_flow") {
                    launchSingleTop = true
                }
            },
            badgeCount = 0,
            hasNews = false
        )

        DrawerMenuItem(
            icon = Icons.Default.AccountCircle, // Changed icon
            text = "My Account",             // Changed text
            onClick = {
                onCloseDrawer()
                // --- MODIFIED: Navigate to new 'account' route ---
                navController.navigate("account")
            },
            badgeCount = 0, // Removed ViewModel dependency
            hasNews = false
        )

        DrawerMenuItem(
            icon = Icons.Default.Settings,
            text = "Settings",
            onClick = {
                onCloseDrawer()
                // --- MODIFIED: Navigate to new 'settings' route ---
                navController.navigate("settings")
            },
            badgeCount = 0,
            hasNews = true
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            thickness = DividerDefaults.Thickness,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --- Copied DrawerMenuItem from MainActivity.kt ---
@Composable
fun DrawerMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    hasNews: Boolean,
    badgeCount: Int? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasNews) {
                Badge(
                    modifier = Modifier.align(Alignment.Top)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (badgeCount != null && badgeCount > 0) {
            Badge(
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}