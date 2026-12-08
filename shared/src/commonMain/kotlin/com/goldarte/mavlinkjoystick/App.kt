// Copyright (c) 2026 Arthur Golubtsov <goldartt@gmail.com>
// Copyright (c) 2026 Eugene Molotkov
// Repository: https://github.com/goldarte/mavlink-joystick

package com.goldarte.mavlinkjoystick

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.goldarte.mavlinkjoystick.di.platformModule
import com.goldarte.mavlinkjoystick.data.AppSettings
import com.goldarte.mavlinkjoystick.di.sharedModule
import com.goldarte.mavlinkjoystick.ui.Orientation
import com.goldarte.mavlinkjoystick.ui.OrientationLock
import com.goldarte.mavlinkjoystick.ui.console.compose.MavlinkConsoleScreen
import com.goldarte.mavlinkjoystick.ui.flight.compose.FlightScreen
import com.goldarte.mavlinkjoystick.ui.menu.compose.MenuScreen
import com.goldarte.mavlinkjoystick.ui.settings.compose.SettingsScreen
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.dsl.koinConfiguration

@Serializable
sealed interface Route : NavKey

@Serializable
data object Flight : Route

@Serializable
data object Menu : Route

@Serializable
data object Settings : Route

@Serializable
data object MavlinkConsole : Route

@OptIn(ExperimentalSerializationApi::class)
private val config = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclassesOfSealed<Route>()
        }
    }
}

@Composable
@Preview
fun App() = App(
    localNetworkAccessGranted = null,
    onRequestLocalNetworkAccess = {},
    onOpenAppSettings = {},
)

@Composable
internal fun App(
    localNetworkAccessGranted: StateFlow<Boolean>?,
    onRequestLocalNetworkAccess: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    KoinApplication(
        configuration = koinConfiguration(declaration = { modules(sharedModule, platformModule) }),
        content = {
            MaterialTheme {
                val backStack = rememberNavBackStack(config, Flight)
                val appSettings = koinInject<AppSettings>()
                // Keep the preference collected while the menu is visible, before
                // creating a new console entry. null means storage has not loaded yet.
                val consoleLandscape by appSettings.consoleLandscape
                    .collectAsStateWithLifecycle<Boolean?>(initialValue = null)
                val isConsole = backStack.lastOrNull() == MavlinkConsole
                val orientation = when {
                    !isConsole -> Orientation.Landscape
                    consoleLandscape == null -> null
                    consoleLandscape == true -> Orientation.Landscape
                    else -> Orientation.Portrait
                }
                // One owner for orientation: outgoing navigation entries must not
                // reset the orientation requested by the incoming screen.
                orientation?.let { OrientationLock(it) }
                val entryProvider: (NavKey) -> NavEntry<NavKey> = entryProvider {
                    entry<Flight> {
                        val hasLocalNetworkAccess = localNetworkAccessGranted
                            ?.collectAsStateWithLifecycle()?.value ?: true
                        Column {
                            if (!hasLocalNetworkAccess) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF1E1E1E)),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    TextButton(onClick = onRequestLocalNetworkAccess) {
                                        Text("Allow local network access", color = Color.White)
                                    }
                                    TextButton(onClick = onOpenAppSettings) {
                                        Text("App settings", color = Color.White)
                                    }
                                }
                            }
                            FlightScreen(openMenu = { backStack.add(Menu) })
                        }
                    }
                    entry<Menu> {
                        MenuScreen(
                            onJoystickClick = { backStack.removeLastOrNull() },
                            onConsoleClick = { backStack.add(MavlinkConsole) },
                            onSettingsClick = { backStack.add(Settings) }
                        )
                    }
                    entry<Settings> {
                        SettingsScreen(
                            goBack = { backStack.removeLastOrNull() }
                        )
                    }
                    entry<MavlinkConsole> {
                        // On a cold restore, do not show a console with an assumed
                        // orientation while the persisted preference is still loading.
                        if (consoleLandscape != null) {
                            MavlinkConsoleScreen(
                                goBack = { backStack.removeLastOrNull() }
                            )
                        }
                    }
                }

                NavDisplay(
                    backStack = backStack,
                    entryProvider = entryProvider,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    )
                )
            }
        })
}
