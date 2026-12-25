package com.antigravity.nowbar95

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.antigravity.nowbar95.notifications.LiveNotificationListenerService
import com.antigravity.nowbar95.overlay.NowBarOverlayService
import com.antigravity.nowbar95.state.NowBarController
import com.antigravity.nowbar95.ui.MainScreen
import com.antigravity.nowbar95.ui.theme.NowBar95Theme

class MainActivity : ComponentActivity() {

    private val hasOverlayPermission = mutableStateOf(false)
    private val hasNotificationPermission = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NowBarController.init(this)
        refreshPermissions()

        setContent {
            NowBar95Theme {
                MainScreen(
                    hasOverlayPermission = hasOverlayPermission.value,
                    hasNotificationPermission = hasNotificationPermission.value,
                    onToggleOverlay = { toggleOverlayMode() },
                    onRequestOverlayPermission = { openOverlayPermissionSettings() },
                    onToggleRealNotifications = { enabled -> handleToggleRealNotifications(enabled) },
                    onOpenNotificationSettings = { openNotificationListenerSettings() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        if (hasNotificationPermission.value && NowBarController.state.value.realNotificationsEnabled) {
            LiveNotificationListenerService.syncNowIfConnected()
        }
    }

    private fun refreshPermissions() {
        hasOverlayPermission.value = Settings.canDrawOverlays(this)
        val granted = LiveNotificationListenerService.isPermissionGranted(this)
        hasNotificationPermission.value = granted
        NowBarController.setNotificationPermissionGranted(granted)
    }

    private fun handleToggleRealNotifications(enabled: Boolean) {
        if (!enabled) {
            NowBarController.setRealNotificationsEnabled(false)
            return
        }
        val granted = LiveNotificationListenerService.isPermissionGranted(this)
        hasNotificationPermission.value = granted
        NowBarController.setNotificationPermissionGranted(granted)
        NowBarController.setRealNotificationsEnabled(true)
        if (granted) {
            LiveNotificationListenerService.syncNowIfConnected()
        } else {
            openNotificationListenerSettings()
            Toast.makeText(
                this,
                "Activa \"Now Bar 9.5\" en Acceso a notificaciones para mostrarlas en la píldora",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openNotificationListenerSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Abre Ajustes → Acceso a notificaciones", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleOverlayMode() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlayPermissionSettings()
            Toast.makeText(
                this,
                "Concede 'Mostrar sobre otras apps' para activar la píldora flotante",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (NowBarController.state.value.isOverlayRunning) {
            stopService(Intent(this, NowBarOverlayService::class.java))
            NowBarController.setOverlayRunning(false)
        } else {
            val svc = Intent(this, NowBarOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc)
            } else {
                startService(svc)
            }
            NowBarController.setOverlayRunning(true)
        }
    }

    private fun openOverlayPermissionSettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (_: Exception) {
            Toast.makeText(this, "Abre Ajustes → Mostrar sobre otras apps", Toast.LENGTH_LONG).show()
        }
    }
}
