package com.example.civicissuesystem.feature.reports.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.data.models.Report
import com.example.civicissuesystem.data.models.ReportLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.*

class CreateReportViewModel(application: Application) : AndroidViewModel(application) {

    var title by mutableStateOf("")
    var description by mutableStateOf("")
    var imageUri by mutableStateOf<Uri?>(null)
    var location by mutableStateOf<ReportLocation?>(null)
    var citizenName by mutableStateOf(SocketManager.getAuthUser()?.username ?: "Anonymous Citizen")
    var category by mutableStateOf("pothole")
    var priority by mutableStateOf("medium")
    var isSubmitting by mutableStateOf(false)

    // Location selection states
    var locationMethod by mutableStateOf<LocationMethod?>(null)
    var manualAddress by mutableStateOf("")

    // Suggestion states
    var locationSuggestions by mutableStateOf<List<LocationSuggestion>>(emptyList())
    var isSearching by mutableStateOf(false)
    var showSuggestions by mutableStateOf(false)

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()
    private val locationClient = LocationServices.getFusedLocationProviderClient(application)

    // Enum for location methods
    enum class LocationMethod {
        DEVICE_LOCATION,
        CHOOSE_LOCATION
    }

    // Data class for suggestions
    data class LocationSuggestion(
        val address: String,
        val lat: Double,
        val lng: Double
    )

    // RENAMED: Function to select location method
    fun selectLocationMethod(method: LocationMethod) {
        locationMethod = method
        // Clear previous data when switching methods
        location = null
        manualAddress = ""
        clearSuggestions()
    }

    // Function to get location method display text
    fun getLocationMethodText(): String {
        return when (locationMethod) {
            LocationMethod.DEVICE_LOCATION -> "Using Device Location"
            LocationMethod.CHOOSE_LOCATION -> "Choose Location"
            null -> "Select location method..."
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation() {
        val cancellationTokenSource = CancellationTokenSource()
        locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    val address = getAddressFromCoordinates(loc.latitude, loc.longitude)
                    location = ReportLocation(loc.latitude, loc.longitude, address)
                } else {
                    viewModelScope.launch { _events.emit("Could not get location.") }
                }
            }
    }

    // Search for location suggestions
    fun searchLocationSuggestions(query: String) {
        if (query.length < 3) {
            locationSuggestions = emptyList()
            showSuggestions = false
            return
        }

        isSearching = true
        viewModelScope.launch {
            try {
                val geocoder = Geocoder(getApplication(), Locale.getDefault())
                val addresses = geocoder.getFromLocationName(query, 5)

                locationSuggestions = addresses?.map { address ->
                    LocationSuggestion(
                        address = address.getAddressLine(0) ?: "Unknown Address",
                        lat = address.latitude,
                        lng = address.longitude
                    )
                } ?: emptyList()

                showSuggestions = locationSuggestions.isNotEmpty()
            } catch (e: Exception) {
                locationSuggestions = emptyList()
                showSuggestions = false
            } finally {
                isSearching = false
            }
        }
    }

    // Select a suggestion
    fun selectLocationSuggestion(suggestion: LocationSuggestion) {
        manualAddress = suggestion.address
        location = ReportLocation(
            lat = suggestion.lat,
            lng = suggestion.lng,
            address = suggestion.address
        )
        showSuggestions = false
        locationSuggestions = emptyList()
    }

    // Clear suggestions
    fun clearSuggestions() {
        showSuggestions = false
        locationSuggestions = emptyList()
    }

    // Update manual address with suggestions
    fun updateManualAddress(address: String) {
        manualAddress = address
        if (address != location?.address) {
            location = null
        }
        searchLocationSuggestions(address)
    }

    fun submitReport() {
        if (title.isBlank() || description.isBlank() || location == null) {
            viewModelScope.launch { _events.emit("Please fill all fields and select a location.") }
            return
        }
        isSubmitting = true
        val imageBase64 = imageUri?.let { convertUriToBase64(getApplication(), it) } ?: ""

        val authUser = SocketManager.getAuthUser()
        if (authUser == null) {
            viewModelScope.launch { _events.emit("User not authenticated.") }
            isSubmitting = false
            return
        }

        val report = Report(
            title = title,
            description = description,
            category = category,
            priority = priority,
            citizenName = authUser.username,
            citizenEmail = authUser.email,
            citizenPhone = authUser.phone,
            citizenId = authUser.id,
            location = location!!,
            images = if (imageBase64.isNotBlank()) listOf("data:image/jpeg;base64,$imageBase64") else emptyList()
        )
        SocketManager.sendReport(report)
        viewModelScope.launch { _events.emit("Report Submitted!") }
        clearForm()
        isSubmitting = false
    }

    fun onImageCaptured(uri: Uri?) { imageUri = uri }

    private fun clearForm() {
        title = ""
        description = ""
        imageUri = null
        location = null
        locationMethod = null
        manualAddress = ""
        clearSuggestions()
    }

    private fun getAddressFromCoordinates(lat: Double, lng: Double): String {
        val geocoder = Geocoder(getApplication(), Locale.getDefault())
        return try {
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0) ?: "Unknown Address"
        } catch (e: Exception) { "Address not available" }
    }

//    private fun convertUriToBase64(context: Context, uri: Uri): String? {
//        return try {
//            context.contentResolver.openInputStream(uri)?.use { inputStream ->
//                val bytes = inputStream.readBytes()
//                Base64.encodeToString(bytes, Base64.DEFAULT)
//            }
//        } catch (e: Exception) { null }
//    }
private fun convertUriToBase64(context: Context, uri: Uri): String? {
    return try {
// 1) Read bounds
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val maxDim = 1280
        var inSampleSize = 1
        while (bounds.outWidth / inSampleSize > maxDim || bounds.outHeight / inSampleSize > maxDim) {
            inSampleSize *= 2
        }

        // 2) Decode scaled bitmap
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        // 3) Compress to JPEG
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        bitmap.recycle()
        val bytes = baos.toByteArray()

        // 4) Base64 without line wraps
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}
}