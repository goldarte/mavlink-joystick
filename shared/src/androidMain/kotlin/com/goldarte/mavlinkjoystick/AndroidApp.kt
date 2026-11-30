// Copyright (c) 2026 Arthur Golubtsov <goldartt@gmail.com>
// Copyright (c) 2026 Eugene Molotkov
// Repository: https://github.com/goldarte/mavlink-joystick

package com.goldarte.mavlinkjoystick

import androidx.compose.runtime.Composable
import com.goldarte.mavlinkjoystick.mavlink.LocalNetworkPermission

@Composable
fun AndroidApp(
    onRequestLocalNetworkAccess: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    App(
        localNetworkAccessGranted = LocalNetworkPermission.accessGranted,
        onRequestLocalNetworkAccess = onRequestLocalNetworkAccess,
        onOpenAppSettings = onOpenAppSettings,
    )
}
