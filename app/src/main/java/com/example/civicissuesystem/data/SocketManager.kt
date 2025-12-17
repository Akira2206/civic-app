package com.example.civicissuesystem.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.civicissuesystem.data.models.AuthPayload
import com.example.civicissuesystem.data.models.Report
import com.example.civicissuesystem.data.models.ReportUpdate
import com.example.civicissuesystem.data.models.User
import com.google.gson.Gson
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONArray
import org.json.JSONObject

object SocketManager {

    private var socket: Socket? = null
    private var authUser: User? = null
    private var isAppInForeground = true
    private const val SERVER_URL = "http://10.152.222.195:3001" //ip address + 3001
    private val _authEvents = MutableSharedFlow<JSONObject>(extraBufferCapacity = 1)

    private var prefs: SharedPreferences? = null
    private val gson = Gson()
    private const val PREFS_NAME = "CivicIssuePrefs"
    private const val KEY_USER_JSON = "auth_user_json"

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Try to load user from prefs on app start
        val userJson = prefs?.getString(KEY_USER_JSON, null)
        if (userJson != null) {
            try {
                authUser = gson.fromJson(userJson, User::class.java)
                Log.d("SocketManager", "✅ User session restored from Prefs: ${authUser?.username}")
                connect()
            } catch (e: Exception) {
                Log.e("SocketManager", "❌ Failed to parse user from Prefs", e)
                clearAuthUser() // Clear corrupted data
            }
        }
    }
    fun setAuthUser(user: User) {
        authUser = user
        // --- ADDED: Persist user to SharedPreferences on login ---
        try {
            val userJson = gson.toJson(user)
            prefs?.edit()?.putString(KEY_USER_JSON, userJson)?.apply()
            Log.d("SocketManager", "User session saved to Prefs.")
        } catch (e: Exception) {
            Log.e("SocketManager", "Failed to save user to Prefs", e)
        }
        // --- END OF ADDED LOGIC ---
    }

    fun getAuthUser(): User? = authUser

    fun clearAuthUser() {
        authUser = null
        // --- ADDED: Clear user from SharedPreferences on logout ---
        prefs?.edit()?.remove(KEY_USER_JSON)?.apply()
        Log.d("SocketManager", "Authenticated user cleared from memory and Prefs.")
        // --- END OF ADDED LOGIC ---
    }

    fun connect() {
        try {
            if (socket?.connected() == true) return

            val opts = IO.Options().apply {
                reconnection = true
                reconnectionAttempts = 5
                reconnectionDelay = 1000
                transports = arrayOf("websocket")
                timeout = 20000
            }
            socket?.disconnect()
            socket = IO.socket(SERVER_URL, opts)

            socket?.on(Socket.EVENT_CONNECT) {
                Log.d("SocketManager", "✅ Socket Connected")
                isAppInForeground = true
            }
            socket?.on(Socket.EVENT_CONNECT_ERROR) { Log.e("SocketManager", "❌ Connection Error: ${it.getOrNull(0)}") }
            socket?.on(Socket.EVENT_DISCONNECT) { Log.d("SocketManager", "🔌 Socket Disconnected") }
            socket?.connect()

            socket?.on("auth:response") { args ->
                val data = args[0] as? JSONObject
                if (data != null) {
                    _authEvents.tryEmit(data)
                }
            }
        } catch (e: Exception) {
            Log.e("SocketManager", "Socket connection failed", e)
        }
    }

    fun login(payload: AuthPayload) {
        if (socket?.connected() != true) {
            connect()
        }
        val credentialsJson = Gson().toJson(payload)
        socket?.emit("user:login", JSONObject(credentialsJson))
        Log.d("SocketManager", "Attempted login for user: ${payload.username}")
    }

    fun signup(payload: AuthPayload) {
        if (socket?.connected() != true) {
            connect()
        }
        val credentialsJson = Gson().toJson(payload)
        socket?.emit("user:signup", JSONObject(credentialsJson))
        Log.d("SocketManager", "Attempted signup for user: ${payload.username}")
    }

    fun sendReport(report: Report) {
        ensureConnection()
        if (socket?.connected() != true) {
            Log.e("SocketManager", "Cannot send report, socket not connected.")
            return
        }
        val reportJson = Gson().toJson(report)
        socket?.emit("report:new", JSONObject(reportJson))
        Log.d("SocketManager", "Sent new report: ${report.title}")
    }

    // ADDED: New function to request reports by a list of IDs from the server
    fun fetchReportsByIds(reportIds: List<String>) {
        if (socket?.connected() != true) {
            Log.e("SocketManager", "Cannot fetch reports, socket not connected.")
            return
        }
        val idsArray = JSONArray(reportIds)
        socket?.emit("report:fetch-by-ids", idsArray)
        Log.d("SocketManager", "Requested reports for IDs: $reportIds")
    }

    fun observeAuthEvents(): Flow<JSONObject> = _authEvents.asSharedFlow()

    fun observeReportUpdates(): Flow<JSONObject> = callbackFlow {
        if (authUser == null) {
            awaitClose { }
            return@callbackFlow
        }
        val listener = { args: Array<Any> ->
            val data = args[0] as? JSONObject
            if (data != null) {
                trySend(data).isSuccess
            }
        }
        val listListener = { args: Array<Any> ->
            val data = args[0] as? JSONArray
            if (data != null) {
                val reports = Gson().fromJson(data.toString(), Array<ReportUpdate>::class.java).toList()
                reports.forEach { report -> trySend(JSONObject(Gson().toJson(report))).isSuccess }
            }
        }

        socket?.on("report:new", listener)
        socket?.on("report:update", listener)
        // ADDED: Listen for the initial list of reports
        socket?.on("report:list-by-ids", listListener)

        awaitClose {
            socket?.off("report:new", listener)
            socket?.off("report:update", listener)
            socket?.off("report:list-by-ids", listListener)
        }
    }

    fun disconnect() {
        socket?.disconnect()
    }
    fun onAppResume() {
        isAppInForeground = true
        ensureConnection()
    }
    fun onAppPause() {
        isAppInForeground = false
    }
    fun isConnected(): Boolean {
        return socket?.connected() == true
    }

    fun ensureConnection() {
        if (!isConnected()) {
            connect()
        }
    }
}