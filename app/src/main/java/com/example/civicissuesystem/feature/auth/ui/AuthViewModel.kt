package com.example.civicissuesystem.feature.auth.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.data.models.AuthPayload
import com.example.civicissuesystem.data.models.User
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.random.Random

class AuthViewModel : ViewModel() {

    var username by mutableStateOf("")
    var password by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var isLoginMode by mutableStateOf(true)
    var isLoading by mutableStateOf(false)

    private val _authSuccess = MutableSharedFlow<Boolean>()
    val authSuccess = _authSuccess.asSharedFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            SocketManager.observeAuthEvents().collect { authResponse ->
                isLoading = false
                val success = authResponse.optBoolean("success")
                val message = authResponse.optString("message")

                if (success) {
                    val userDataJson = authResponse.optJSONObject("user")
                    val user = Gson().fromJson(userDataJson.toString(), User::class.java)
                    SocketManager.setAuthUser(user)
                    _authSuccess.emit(true)
                } else {
                    _events.emit(message ?: "Authentication failed.")
                }
            }
        }
    }

    fun toggleMode() {
        isLoginMode = !isLoginMode
        username = ""
        password = ""
        email = ""
        phone = ""
    }

    fun authenticate() {
        if (username.isBlank() || password.isBlank()) {
            viewModelScope.launch { _events.emit("Please enter both username and password.") }
            return
        }
        if (!isLoginMode && (email.isBlank() || phone.isBlank())) {
            viewModelScope.launch { _events.emit("Please enter your email and phone number.") }
            return
        }

        isLoading = true
        val passwordHash = hashPassword(password)

        if (isLoginMode) {
            val credentials = AuthPayload(
                id = null,
                username = username,
                passwordHash = passwordHash,
                email = null,
                phone = null
            )
            SocketManager.login(credentials)
        } else {
            // Generate a random 10-digit ID for new users
            val randomId = Random.nextLong(1_000_000_000, 9_999_999_999).toString()
            val credentials = AuthPayload(
                id = randomId,
                username = username,
                passwordHash = passwordHash,
                email = email,
                phone = phone
            )
            SocketManager.signup(credentials)
        }
    }

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}