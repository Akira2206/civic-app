package com.example.civicissuesystem.data.models

data class User(
    val id: String,
    val username: String,
    val email: String,
    val phone: String,
    val token: String?,
    val reports: List<String> // ADDED: List to store submitted report IDs
)

data class AuthPayload(
    val id: String?,
    val username: String,
    val passwordHash: String,
    val email: String?,
    val phone: String?
)