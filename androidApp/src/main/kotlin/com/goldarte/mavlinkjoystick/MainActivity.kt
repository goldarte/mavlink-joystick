// Copyright (c) 2026 Arthur Golubtsov <goldartt@gmail.com>
// Copyright (c) 2026 Eugene Molotkov
// Repository: https://github.com/goldarte/mavlink-joystick

package com.goldarte.mavlinkjoystick

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.goldarte.mavlinkjoystick.mavlink.LocalNetworkPermission

class MainActivity : ComponentActivity() {
    private val requestLocalNetworkAccess = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        LocalNetworkPermission.refresh(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocalNetworkPermission.refresh(this)

        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Hide navigation bar
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            AndroidApp(
                onRequestLocalNetworkAccess = {
                    requestLocalNetworkAccess.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                },
                onOpenAppSettings = ::openAppSettings,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        LocalNetworkPermission.refresh(this)
    }

    private fun openAppSettings() {
        val appUri = Uri.fromParts("package", packageName, null)
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
    }
}
