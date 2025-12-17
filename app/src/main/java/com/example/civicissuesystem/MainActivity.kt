package com.example.civicissuesystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.feature.reports.ui.AppNavigation
import com.example.civicissuesystem.ui.theme.CivicIssueSystemTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // REMOVED: The isDarkMode observation since it's now handled in the theme
            CivicIssueSystemTheme(
                dynamicColor = false
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SocketManager.onAppResume()
    }

    override fun onPause() {
        super.onPause()
        SocketManager.onAppPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        SocketManager.disconnect()
    }

}