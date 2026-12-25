package com.antigravity.nowbar95.overlay

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.antigravity.nowbar95.MainActivity
import com.antigravity.nowbar95.NowBarApp
import com.antigravity.nowbar95.R
import com.antigravity.nowbar95.state.NowBarController
import com.antigravity.nowbar95.ui.OneUi95NowBarPill
import com.antigravity.nowbar95.ui.theme.NowBar95Theme

class NowBarOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_OPEN_PILL -> {
                NowBarController.init(this)
                NowBarController.wakeAndOpenPill(expand = true)
            }
            ACTION_HIDE_PILL -> {
                NowBarController.init(this)
                NowBarController.hidePill()
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            NowBarController.setOverlayRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        NowBarController.init(this)
        startForegroundSafely()

        if (composeView == null) {
            attachOverlayPill()
        }
        NowBarController.setOverlayRunning(true)
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val openPillIntent = PendingIntent.getService(
            this,
            100,
            Intent(this, NowBarOverlayService::class.java).apply { action = ACTION_OPEN_PILL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hidePillIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, NowBarOverlayService::class.java).apply { action = ACTION_HIDE_PILL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, NowBarOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, NowBarApp.OVERLAY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pill_notif)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText("Toca para abrir o mostrar la píldora • Usa los botones para ocultar")
            .setContentIntent(openPillIntent)
            .addAction(0, "Abrir", openPillIntent)
            .addAction(0, "Ocultar", hidePillIntent)
            .addAction(0, "Detener", stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun attachOverlayPill() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        lifecycleOwner = owner

        val view = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)

            setContent {
                NowBar95Theme {
                    val state by NowBarController.state.collectAsState()
                    Box(
                        modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp, bottom = 8.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        OneUi95NowBarPill(
                            state = state,
                            isOverlayMode = true
                        )
                    }
                }
            }
        }
        composeView = view

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 14
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        wm.addView(view, lp)
        owner.onResume()
    }

    override fun onDestroy() {
        super.onDestroy()
        composeView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        composeView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        NowBarController.setOverlayRunning(false)
    }

    companion object {
        const val ACTION_STOP = "com.antigravity.nowbar95.STOP_OVERLAY"
        const val ACTION_OPEN_PILL = "com.antigravity.nowbar95.OPEN_PILL"
        const val ACTION_HIDE_PILL = "com.antigravity.nowbar95.HIDE_PILL"
        private const val NOTIF_ID = 9501
    }
}
