package com.example.civicissuesystem.feature.reports.ui

import android.Manifest
import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import java.io.File
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.offset
import androidx.compose.foundation.layout.heightIn
// Add missing imports
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.unit.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Color
import com.example.civicissuesystem.data.SocketManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReportScreen(
    navController: NavController,
    viewModel: CreateReportViewModel = koinViewModel()
) {
    val context = LocalContext.current
    var tempImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    // --- State for bottom sheets ---
    var showPhotoOptions by remember { mutableStateOf(false) }
    var showLocationOptions by remember { mutableStateOf(false) } // NEW
    val photoSheetState = rememberModalBottomSheetState()
    val locationSheetState = rememberModalBottomSheetState() // NEW

//    val cameraLauncher = rememberLauncherForActivityResult(
//        contract = ActivityResultContracts.TakePicture(),
//        onResult = { success ->
//            if (success) {
//                SocketManager.onAppResume()
//                viewModel.onImageCaptured(tempImageUri)
//            }
//        }
//    )
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                // FIX: Check if the file actually exists and has content
                SocketManager.onAppResume()
                context.contentResolver.openInputStream(tempImageUri!!)?.use { inputStream ->
                    if (inputStream.available() > 0) {
                        viewModel.onImageCaptured(tempImageUri)
                    }
                }
            }
        }
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            viewModel.onImageCaptured(uri)
        }
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            val isLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val isCameraGranted = permissions[Manifest.permission.CAMERA] == true

            if (isLocationGranted) viewModel.fetchCurrentLocation()
            if (isCameraGranted) {
                tempImageUri = createImageUri(context)
                cameraLauncher.launch(tempImageUri!!)
            }
        }
    )

    LaunchedEffect(key1 = true) {
        viewModel.events.collectLatest { event ->
            Toast.makeText(context, event, Toast.LENGTH_SHORT).show()
        }
    }

    // --- NEW: Modal Bottom Sheet for Location Options ---
    if (showLocationOptions) {
        ModalBottomSheet(
            onDismissRequest = { showLocationOptions = false },
            sheetState = locationSheetState
        ) {
            Column(modifier = Modifier.padding(bottom = 32.dp)) {
                Text(
                    "Choose Location Method",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                // Option 1: Use Device Location
                ListItem(
                    headlineContent = { Text("Use Device Location") },
                    supportingContent = { Text("Get your current GPS location") },
                    leadingContent = {
                        Icon(Icons.Default.MyLocation, contentDescription = "Device Location")
                    },
                    modifier = Modifier.clickable {
                        viewModel.selectLocationMethod(CreateReportViewModel.LocationMethod.DEVICE_LOCATION)
                        showLocationOptions = false
                    }
                )

                // Option 2: Choose Location
                ListItem(
                    headlineContent = { Text("Choose Location") },
                    supportingContent = { Text("Search and select any location") },
                    leadingContent = {
                        Icon(Icons.Default.LocationOn, contentDescription = "Choose Location")
                    },
                    modifier = Modifier.clickable {
                        viewModel.selectLocationMethod(CreateReportViewModel.LocationMethod.CHOOSE_LOCATION)
                        showLocationOptions = false
                    }
                )
            }
        }
    }

    // --- Modal Bottom Sheet for Photo Options ---
    if (showPhotoOptions) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoOptions = false },
            sheetState = photoSheetState
        ) {
            Column(modifier = Modifier.padding(bottom = 32.dp)) {
                Text(
                    "Add Photo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                ListItem(
                    headlineContent = { Text("Take Photo") },
                    leadingContent = { Icon(Icons.Default.CameraAlt, contentDescription = "Take Photo") },
                    modifier = Modifier.clickable {
                        showPhotoOptions = false
                        permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                    }
                )
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Choose from Gallery") },
                    modifier = Modifier.clickable {
                        showPhotoOptions = false
                        galleryLauncher.launch("image/*")
                    }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create New Report") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(0.dp))

            // --- Issue Details Section ---
            SectionHeader("Issue Details")
            OutlinedTextField(
                value = viewModel.title,
                onValueChange = { viewModel.title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = viewModel.description,
                onValueChange = { viewModel.description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth().height(150.dp)
            )

            // Category & Priority Dropdowns
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReportDropdown(
                    label = "Category",
                    options = listOf("pothole", "streetlight", "trash", "traffic", "graffiti", "noise", "water_leak", "park_maintenance","road_damage", "other"),
                    selectedValue = viewModel.category,
                    onValueSelected = { viewModel.category = it },
                    modifier = Modifier.weight(1f)
                )
                ReportDropdown(
                    label = "Priority",
                    options = listOf("low", "medium", "high", "urgent"),
                    selectedValue = viewModel.priority,
                    onValueSelected = { viewModel.priority = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- NEW: Location & Photo Section ---
            SectionHeader("Location & Photo")

            // Location Method Selector Button
            OutlinedTextField(
                value = viewModel.getLocationMethodText(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Location Method") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLocationOptions = true },
                trailingIcon = {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Location Method")
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledBorderColor = MaterialTheme.colorScheme.outline
                ),
                enabled = false
            )

            // Show location input based on selected method
            when (viewModel.locationMethod) {
                CreateReportViewModel.LocationMethod.DEVICE_LOCATION -> {
                    // Device Location Option
                    OutlinedTextField(
                        value = viewModel.location?.address ?: "Click icon to fetch current location...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Current Location") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = {
                                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                            }) {
                                Icon(Icons.Default.MyLocation, contentDescription = "Fetch Current Location")
                            }
                        }
                    )
                }

                CreateReportViewModel.LocationMethod.CHOOSE_LOCATION -> {
                    // Manual Location Option with Suggestions
                    // Manual Location Option with Suggestions
                    Column {
                        Box {
                            OutlinedTextField(
                                value = viewModel.manualAddress,
                                onValueChange = { viewModel.updateManualAddress(it) },
                                label = { Text("Enter Address") },
                                placeholder = { Text("Start typing to see suggestions...") },
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    Row {
                                        if (viewModel.isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        if (viewModel.manualAddress.isNotBlank()) {
                                            IconButton(onClick = {
                                                viewModel.manualAddress = ""
                                                viewModel.clearSuggestions()
                                            }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        // Suggestions Dropdown - MOVED OUTSIDE AND IMPROVED
                        if (viewModel.showSuggestions && viewModel.locationSuggestions.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp), // Small gap from text field
                                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp), // INCREASED elevation
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 200.dp)
                                ) {
                                    items(viewModel.locationSuggestions) { suggestion ->
                                        ListItem(
                                            headlineContent = {
                                                Text(
                                                    suggestion.address,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            },
                                            leadingContent = {
                                                Icon(
                                                    Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.selectLocationSuggestion(suggestion)
                                                }
                                                .padding(horizontal = 4.dp),
                                            colors = ListItemDefaults.colors(
                                                containerColor = Color.Transparent
                                            )
                                        )
                                        if (suggestion != viewModel.locationSuggestions.last()) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Show selected location if available
                        if (viewModel.location != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Selected Location",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            viewModel.location!!.address,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                null -> {
                    // No method selected yet - show instruction
                    Text(
                        "Please select a location method above to continue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Camera Image Preview
            if (viewModel.imageUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(viewModel.imageUri),
                    contentDescription = "Report image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            MaterialTheme.shapes.medium
                        ),
                    contentScale = ContentScale.Crop
                )
            }

            // Photo Button
            OutlinedButton(
                onClick = { showPhotoOptions = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (viewModel.imageUri == null) "Add Photo" else "Change Photo")
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Submission Button
            Button(
                onClick = { viewModel.submitReport() },
                enabled = !viewModel.isSubmitting,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            ) {
                if (viewModel.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Submit Report")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
// ... unchanged
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDropdown(
// ... unchanged
    label: String,
    options: List<String>,
    selectedValue: String,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
// ... unchanged
    var isExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = isExpanded,
        onExpandedChange = { isExpanded = !isExpanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedValue.replaceFirstChar { it.uppercase() },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.replaceFirstChar { it.uppercase() }) },
                    onClick = {
                        onValueSelected(option)
                        isExpanded = false
                    }
                )
            }
        }
    }
}


// FIX: Improve the createImageUri function
private fun createImageUri(context: Context): Uri {
    // Create the images directory if it doesn't exist
    val imagesDir = File(context.cacheDir, "images").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    val imageFile = File(imagesDir, "picture_${System.currentTimeMillis()}.jpg")

    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        imageFile
    ).also {
        Log.d("CreateReport", "Created image file: ${imageFile.absolutePath}")
    }
}