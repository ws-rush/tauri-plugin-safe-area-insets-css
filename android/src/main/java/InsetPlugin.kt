package com.plugin.safe.area.insets.css

import android.app.Activity
import android.os.Build
import android.webkit.WebView
import app.tauri.annotation.Command
import app.tauri.annotation.InvokeArg
import app.tauri.annotation.TauriPlugin
import app.tauri.plugin.JSObject
import app.tauri.plugin.Plugin
import app.tauri.plugin.Invoke
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

@InvokeArg
class PingArgs {
    var value: String? = null
}

@TauriPlugin
class InsetPlugin(private val activity: Activity): Plugin(activity) {

    override fun load(webView: WebView) {
        super.load(webView)
        val rootView = activity.window.decorView

        // Listen for WindowInsets changes (keyboard show/hide)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val imeHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom

            if (imeHeight > 0) {
                trigger("keyboard_shown", JSObject())
                webView.scrollTo(0, 0)
            } else {
                trigger("keyboard_hidden", JSObject())
            }
            insets
        }
    }

    @Command
    fun getTopInset(invoke: Invoke) {
        val rootView = activity.window.decorView

        ViewCompat.getRootWindowInsets(rootView)?.let { windowInsets ->
            // Get status bar inset using AndroidX
            val topInset = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars()
            ).top

            val topInsetDIP = toDIPFromPixel(topInset.toFloat()).toDouble()
            val result = JSObject()
            result.put("inset", topInsetDIP)
            invoke.resolve(result)
        } ?: run {
            // Fallback if window insets are not available
            val result = JSObject()
            result.put("inset", 0.0)
            invoke.resolve(result)
        }
    }

    @Command
    fun getBottomInset(invoke: Invoke) {
        val rootView = activity.window.decorView

        ViewCompat.getRootWindowInsets(rootView)?.let { windowInsets ->
            // Check if keyboard (IME) is visible
            val ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime())

            val result = JSObject()
            if (ime.bottom > 0) {
                // Keyboard is visible - return keyboard height
                result.put("inset", toDIPFromPixel(ime.bottom.toFloat()).toDouble())
            } else {
                // Keyboard not visible - return navigation bar height
                val navBarInset = windowInsets.getInsets(
                    WindowInsetsCompat.Type.navigationBars()
                ).bottom

                val bottomInsetDIP = toDIPFromPixel(navBarInset.toFloat()).toDouble()
                result.put("inset", bottomInsetDIP)
            }
            invoke.resolve(result)
        } ?: invoke.reject("Failed to get window insets")
    }

    private fun toDIPFromPixel(pixels: Float): Float {
        val density = activity.resources.displayMetrics.density
        return pixels / density
    }
}