package com.mediadeck.launcher

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject

class ControllerInputManager(
    private val context: Context,
    private val webView: WebView
) : InputManager.InputDeviceListener {
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager

    fun register() {
        inputManager.registerInputDeviceListener(this, null)
        pushControllerStatus()
    }
    fun unregister() = inputManager.unregisterInputDeviceListener(this)

    fun setNavCapture(enabled: Boolean) {
        val mode = if (enabled) "launcher" else "passthrough"
        webView.post {
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('mediadeck:input-mode', { detail: { mode: '$mode' } }));",
                null
            )
        }
    }

    fun getConnectedControllersJson(): String {
        val list = JSONArray()
        for (id in InputDevice.getDeviceIds()) {
            val dev = InputDevice.getDevice(id) ?: continue
            val sources = dev.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (!isGamepad) continue
            val connType = when {
                dev.isExternal && dev.name.contains("Bluetooth", ignoreCase = true) -> "bluetooth"
                dev.isExternal -> "usb-c"
                else -> "integrated"
            }
            list.put(JSONObject().apply {
                put("id", dev.descriptor)
                put("name", dev.name)
                put("connection", connType)
            })
        }
        return list.toString()
    }

    fun pushControllerStatus() {
        val payload = getConnectedControllersJson()
        webView.post {
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('mediadeck:controller-status', { detail: $payload }));",
                null
            )
        }
    }

    override fun onInputDeviceAdded(deviceId: Int) = pushControllerStatus()
    override fun onInputDeviceRemoved(deviceId: Int) = pushControllerStatus()
    override fun onInputDeviceChanged(deviceId: Int) = pushControllerStatus()
}
