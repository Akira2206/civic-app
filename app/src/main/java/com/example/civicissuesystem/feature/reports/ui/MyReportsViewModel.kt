package com.example.civicissuesystem.feature.reports.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.data.models.ReportUpdate
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

class MyReportsViewModel : ViewModel() {
    val reports = mutableStateListOf<ReportUpdate>()
    private val _notificationEvents = MutableSharedFlow<Pair<String, String>>()
    val notificationEvents = _notificationEvents.asSharedFlow()

    init {
        viewModelScope.launch {

            SocketManager.observeReportUpdates().collect { reportJson ->
                val updatedReport = Gson().fromJson(reportJson.toString(), ReportUpdate::class.java)

                // Find the existing report in the list
                val existingIndex = reports.indexOfFirst { it.id == updatedReport.id }

                // Check if the status has changed
                if (existingIndex != -1) {
                    val oldReport = reports[existingIndex]
                    if (oldReport.status != updatedReport.status) {
                        // The status has changed, so emit a notification event
                        _notificationEvents.emit(
                            Pair(
                                updatedReport.id,
                                "Status of report '${updatedReport.title}' changed to ${updatedReport.status}."
                            )
                        )
                    }
                    // Update the report in the list
                    reports[existingIndex] = updatedReport
                } else {
                    // This is a new report, add it to the list
                    reports.add(0, updatedReport)
                }
            }
        }
    }
}