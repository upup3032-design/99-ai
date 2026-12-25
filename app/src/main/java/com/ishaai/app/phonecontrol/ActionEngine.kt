package com.ishaai.app.phonecontrol

import android.content.*
import android.hardware.camera2.*
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import com.ishaai.app.accessibility.AutomationService
import com.ishaai.app.core.*
import kotlinx.coroutines.delay

class ActionEngine(private val context: Context) {
    private val launcher = AppLauncher(context)

    /** Runs steps in order and stops at the first failure. Returns a message to speak, or null. */
    suspend fun run(steps: List<Action>): String? {
        var info: String? = null
        for (a in steps.take(6)) {
            when (a.kind) {
                Kind.OPEN_APP -> if (!launcher.open(a.arg)) return "${a.arg} app nahi mila."
                Kind.WIFI_SETTINGS -> settings(Settings.ACTION_WIFI_SETTINGS)
                Kind.BLUETOOTH_SETTINGS -> settings(Settings.ACTION_BLUETOOTH_SETTINGS)
                Kind.TORCH_ON, Kind.TORCH_OFF -> if (!torch(a.kind == Kind.TORCH_ON)) return "Torch nahi chali."
                Kind.VOLUME_UP, Kind.VOLUME_DOWN -> context.getSystemService(AudioManager::class.java)
                    .adjustVolume(if (a.kind == Kind.VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI)
                Kind.BATTERY -> info = "Battery " + context.getSystemService(BatteryManager::class.java)
                    .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " percent hai."
                else -> {
                    val service = AutomationService.instance ?: return "Settings mein 99 AI ki Accessibility on kijiye."
                    if (a.kind == Kind.READ_SCREEN) info = service.readScreen()
                    else service.run(a)?.let { return it }
                }
            }
            delay(1500) // let the screen update; cancelled by Stop
        }
        return info
    }

    private fun settings(action: String) =
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun torch(on: Boolean): Boolean = runCatching {
        val cm = context.getSystemService(CameraManager::class.java)
        val id = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        cm.setTorchMode(id, on)
    }.isSuccess
}
