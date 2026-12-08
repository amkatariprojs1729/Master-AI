package com.example.core

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class FocusModeController(private val activity: Activity?) {
    var isFocusLockEnabled by mutableStateOf(false)
        private set

    var isScreenPinned by mutableStateOf(false)
        private set

    var distractionCount by mutableIntStateOf(0)
        private set

    var showDistractionWarning by mutableStateOf(false)
        private set

    var showEarlyExitWarning by mutableStateOf(false)
        private set

    private var suppressNextStopUntilMs by mutableLongStateOf(0L)

    fun refreshPinState() {
        val act = activity ?: return
        isScreenPinned = try {
            val am = act.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mode = am?.lockTaskModeState ?: ActivityManager.LOCK_TASK_MODE_NONE
            mode != ActivityManager.LOCK_TASK_MODE_NONE
        } catch (_: Exception) {
            false
        }
    }

    fun enableFocusLock(pinScreenIfSupported: Boolean = false) {
        isFocusLockEnabled = true
        applyImmersiveMode(true)
        if (pinScreenIfSupported) {
            requestScreenPinning()
        }
    }

    fun disableFocusLock() {
        isFocusLockEnabled = false
        showDistractionWarning = false
        showEarlyExitWarning = false
        applyImmersiveMode(false)
        stopScreenPinning()
    }

    fun requestScreenPinning(): Boolean {
        val act = activity ?: return false
        suppressNextStopUntilMs = System.currentTimeMillis() + 3_500L
        return try {
            act.startLockTask()
            refreshPinState()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopScreenPinning() {
        val act = activity ?: return
        try {
            val am = act.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if ((am?.lockTaskModeState ?: ActivityManager.LOCK_TASK_MODE_NONE) != ActivityManager.LOCK_TASK_MODE_NONE) {
                act.stopLockTask()
            }
        } catch (_: Exception) {
            // Device policy or unpinned state
        }
        isScreenPinned = false
    }

    fun onAppLeftToBackground() {
        if (!isFocusLockEnabled) return
        if (System.currentTimeMillis() < suppressNextStopUntilMs) return
        distractionCount += 1
        showDistractionWarning = true
    }

    fun onAppResumed() {
        refreshPinState()
        if (isFocusLockEnabled) {
            applyImmersiveMode(true)
        }
    }

    fun dismissDistractionWarning(rePinScreen: Boolean = false) {
        showDistractionWarning = false
        if (rePinScreen) {
            requestScreenPinning()
        }
    }

    fun flagEarlyExitAttempt() {
        if (isFocusLockEnabled) {
            showEarlyExitWarning = true
        }
    }

    fun dismissEarlyExitWarning() {
        showEarlyExitWarning = false
    }

    fun resetSessionIntegrity() {
        distractionCount = 0
        showDistractionWarning = false
        showEarlyExitWarning = false
    }

    private fun applyImmersiveMode(enable: Boolean) {
        val window = activity?.window ?: return
        try {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (enable) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.show(WindowInsetsCompat.Type.navigationBars())
            }
        } catch (_: Exception) {
            // Safe no-op on restricted window hosts
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun rememberFocusModeController(): FocusModeController {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val controller = remember(activity) { FocusModeController(activity) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> controller.onAppLeftToBackground()
                Lifecycle.Event.ON_RESUME -> controller.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.disableFocusLock()
        }
    }
    return controller
}
