package com.chronodisrup.omniremote

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 14, 25)
    private val panel = Color.rgb(15, 27, 43)
    private val mint = Color.rgb(73, 229, 194)
    private lateinit var content: LinearLayout
    private lateinit var discovery: DeviceDiscovery
    private lateinit var ir: InfraredController
    private val seen = linkedMapOf<String, DiscoveredDevice>()
    private var selectedFamily = DeviceCatalog.families.first()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        discovery = DeviceDiscovery(this); ir = InfraredController(this)
        window.statusBarColor = bg; window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(22, 24, 22, 12) }
        root.addView(label("CHRONODISRUP  /  DEVICE ECOSYSTEM", 11, mint))
        root.addView(label("OMNIREMOTE", 30, Color.WHITE, true))
        root.addView(label("ONE PHONE. MANY PROTOCOLS.", 11, Color.LTGRAY))
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 16, 0, 24) }
        scroll.addView(content); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root); render()
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN), 41)
    }
    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD; setPadding(0, 5, 0, 5)
    }
    private fun section(title: String, subtitle: String) { content.addView(label(title, 17, Color.WHITE, true)); content.addView(label(subtitle, 12, Color.LTGRAY)) }
    private fun card(title: String, detail: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(15, 12, 15, 12); setBackgroundColor(panel) }
        box.addView(label(title, 14, Color.WHITE, true)); box.addView(label(detail, 12, Color.LTGRAY))
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 6, 0, 6); content.addView(box, lp)
    }
    private fun action(text: String, onClick: () -> Unit) {
        val b = Button(this).apply { this.text = text; setTextColor(bg); setBackgroundColor(mint); setOnClickListener { onClick() } }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 5, 0, 5); content.addView(b, lp)
    }
    private fun field(hintText: String, value: String) = EditText(this).apply {
        setSingleLine(true); hint = hintText; setText(value); setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        setPadding(14, 8, 14, 8); setBackgroundColor(panel)
    }
    private fun render() {
        content.removeAllViews()
        section("HARDWARE STATUS", "Capabilities are detected from this phone, not assumed.")
        val status = ir.status()
        card("INFRARED", if (status.available) "Emitter detected · ${status.frequencies.size} supported carrier range(s)." else "No built-in IR emitter detected. A compatible external IR blaster can extend reach.")
        card("BLUETOOTH", "Paired-device inventory is available. Protocol-specific control requires a matching adapter and explicit pairing.")
        card("WI-FI", "Local DNS-SD discovery searches Cast, AirPlay, HomeKit, HTTP and Roku advertisements.")
        section("IR DEVICE / PROTOCOL SELECTOR", "Select the target family, then enter its documented address and command as hexadecimal.")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, DeviceCatalog.families.map { "${it.category} · ${it.protocol.label}" })
        spinner.setSelection(DeviceCatalog.families.indexOf(selectedFamily).coerceAtLeast(0))
        content.addView(spinner)
        val address = field("Device address (hex)", "00")
        val command = field("Command code (hex)", "45")
        content.addView(address); content.addView(command)
        val note = label(selectedFamily.note, 11, Color.LTGRAY); content.addView(note)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedFamily = DeviceCatalog.families[position]; note.text = selectedFamily.note
            }
        }
        action("TRANSMIT SELECTED IR COMMAND") {
            val addr = address.text.toString().trim().removePrefix("0x").toLongOrNull(16)
            val cmd = command.text.toString().trim().removePrefix("0x").toLongOrNull(16)
            if (addr == null || cmd == null) { card("INVALID HEX", "Enter valid hexadecimal address and command values."); return@action }
            val encoded = runCatching { IrProtocolEngine.encode(selectedFamily.protocol, addr, cmd) }
            if (encoded.isFailure) { card("CODE ERROR", encoded.exceptionOrNull()?.message ?: "Invalid code."); return@action }
            val frame = encoded.getOrThrow()
            val result = ir.transmit(frame.carrierHz, frame.timingsMicros)
            card(if (result.isSuccess) "IR SIGNAL SENT" else "IR TRANSMISSION FAILED",
                result.exceptionOrNull()?.message ?: "Android transmitted the frame. This does not confirm the appliance acted on it.")
        }
        card("CODE LIBRARY", "Protocol encoders are included, not a complete verified manufacturer/model database. Codes must be sourced and checked for the exact model. Never guess and label a code as verified.")
        section("NETWORK DISCOVERY", "Find devices advertising supported local services.")
        action("SCAN LOCAL NETWORK") {
            discovery.discoverNetwork({ device -> runOnUiThread {
                seen[device.transport + device.detail] = device
                renderDiscovered()
            } }, { message -> runOnUiThread { card("DISCOVERY", message) } })
            card("SCAN STARTED", "Waiting for local DNS-SD advertisements.")
        }
        action("SHOW PAIRED BLUETOOTH DEVICES") {
            val devices = discovery.bondedBluetoothDevices()
            if (devices.isEmpty()) card("NO PAIRED DEVICES", "No bonded devices found, permission denied, or Bluetooth unavailable.")
            else devices.forEach { card(it.name, it.detail + " · " + it.transport) }
        }
        action("REFRESH HARDWARE STATUS") { render() }
        renderDiscovered()
        section("COMPATIBILITY", "A phone cannot control a device with no compatible receiver, exposed protocol or authorized API. AC units commonly require long stateful frames and are not supported by this generic short-command encoder.")
    }
    private fun renderDiscovered() {
        section("DISCOVERED DEVICES", "Only devices actually returned by Android discovery are listed.")
        if (seen.isEmpty()) card("NOTHING DISCOVERED YET", "Start a scan. Devices that do not advertise supported services may not appear.")
        else seen.values.forEach { card(it.name, it.detail + " · " + it.transport) }
    }
    override fun onDestroy() { discovery.stop(); super.onDestroy() }
}
