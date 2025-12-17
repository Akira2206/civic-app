package com.example.civicissuesystem.data.models

// Defines the data structure for a NEW report being sent FROM the app TO the server.
data class Report(
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val citizenName: String,
    val citizenEmail: String,      // Added
    val citizenPhone: String,      // Added
    val citizenId: String,         // Added
    val location: ReportLocation,
    val images: List<String> // List of Base64 encoded image strings
)

data class ReportLocation(
    val lat: Double,
    val lng: Double,
    val address: String
)