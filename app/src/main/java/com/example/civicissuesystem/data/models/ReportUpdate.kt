package com.example.civicissuesystem.data.models

// Defines the data structure for a COMPLETE report received FROM the server.
data class ReportUpdate(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val priority: String,
    val location: ReportLocation,
    val images: List<String>,
    val createdAt: String,
    val updatedAt: String,
    val citizenName: String,
    val citizenEmail: String,      // Added
    val citizenPhone: String,      // Added
    val citizenId: String,          // Added
    val notes: String
)