package com.chronodisrup.omniremote

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 14, 25)
    private val panel = Color.rgb(15, 27, 43)
    private val mint = Color.rgb(73, 229, 194)
    private lateinit var content: LinearLayout
    private lateinit var discovery: DeviceDiscovery
    private lateinit var ir: InfraredController
    private val seen = linkedSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        discovery = DeviceDiscovery(this); ir = InfraredController(this)
        window.statusBarColor = bg; window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(22, 28, 22, 16) }
        root.addView(label("CHRONODISRUP  /  DEVICE ECOSYSTEM", 11, mint))
        root.addView(label("OMNIREMOTE", 30, Color.WHITE, true))
        root.addView(label("ONE PHONE. MANY PROTOCOLS.", 11, Color.LTGRAY))
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 18, 0, 24) }
        scroll.addView(content); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root); render()
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN), 41)
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD; setPadding(0, 5, 0, 5)
    }
    private fun section(title: String, subtitle: String) {
        content.addView(label(title, 17, Color.WHITE, true)); content.addView(label(subtitle, 12, Color.LTGRAY))
    }
    private fun card(title: String, detail: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 13, 16, 13); setBackgroundColor(panel) }
        box.addView(label(title, 15, Color.WHITE, true)); box.addView(label(detail, 12, Color.LTGRAY))
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 7, 0, 7); content.addView(box, lp)
    }
    private fun action(text: String, onClick: () -> Unit) {
        val b = Button(this).apply { this.text = text; setTextColor(bg); setBackgroundColor(mint); setOnClickListener { onClick() } }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 7, 0, 7); content.addView(b, lp)
    }
    private fun render() {
        content.removeAllViews()
        section("CONTROL CENTER", "Local-first discovery · real hardware capability checks")
        val status = ir.status()
        card("INFRARED", if (status.available) "Emitter detected · " + status.frequencies.size + " supported carrier range(s). Matching protocol codes are still required." else "No built-in IR emitter detected. IR control is unavailable on this phone; no external blaster is assumed.")
        card("BLUETOOTH", "Inventory of already-paired devices. New-device scanning and pairing are a later increment.")
        card("WI-FI DISCOVERY", "mDNS / DNS-SD discovery for Cast, AirPlay, HomeKit, HTTP and Roku-compatible service advertisements.")
        action("SCAN LOCAL NETWORK") {
            discovery.discoverNetwork({ device -> runOnUiThread {
                val key = device.transport + device.detail
                if (seen.add(key)) card(device.name, device.detail + " · " + device.transport)
            } }, { message -> runOnUiThread { titleStatus(message) } })
            titleStatus("Discovery started · waiting for advertised services")
        }
        action("SHOW PAIRED BLUETOOTH DEVICES") {
            val devices = discovery.bondedBluetoothDevices()
            if (devices.isEmpty()) card("NO PAIRED DEVICES", "No bonded devices found, permission denied, or Bluetooth unavailable.")
            else devices.forEach { card(it.name, it.detail + " · " + it.transport) }
        }
        action("REFRESH HARDWARE STATUS") { render() }
        section("DISCOVERED DEVICES", "Only devices actually returned by Android discovery are listed.")
        if (seen.isEmpty()) card("NOTHING DISCOVERED YET", "Start a scan. Devices that do not advertise supported discovery services may not appear.")
        section("COMPATIBILITY REALITY", "There is no single protocol that controls every device ever made. IR needs matching codes; Wi-Fi/Bluetooth devices need an exposed protocol or authorized API. Unsupported devices remain unsupported.")
    }
    private fun titleStatus(value: String) {
        content.addView(label(value, 11, mint), 1)
    }
    override fun onDestroy() { discovery.stop(); super.onDestroy() }
}
