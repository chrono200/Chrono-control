package com.chronodisrup.omniremote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.bluetooth.BluetoothManager

data class DiscoveredDevice(val name: String, val detail: String, val transport: String)

class DeviceDiscovery(private val context: Context) {
    private val nsd = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val types = listOf("_googlecast._tcp.", "_airplay._tcp.", "_http._tcp.", "_hap._tcp.", "_roku-ecp._tcp.")
    private val listeners = mutableListOf<NsdManager.DiscoveryListener>()

    fun discoverNetwork(onDevice: (DiscoveredDevice) -> Unit, onStatus: (String) -> Unit) {
        types.forEach { type ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) { onStatus("Searching $serviceType") }
                override fun onServiceFound(service: NsdServiceInfo) {
                    nsd.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val host = info.host?.hostAddress ?: "Address unavailable"
                            onDevice(DiscoveredDevice(info.serviceName, "$host:" + info.port, "Wi-Fi / " + info.serviceType))
                        }
                    })
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { onStatus("Discovery unavailable for $serviceType ($errorCode)") }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            listeners += listener
            runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }
                .onFailure { onStatus("Could not start $type discovery") }
        }
    }

    @SuppressLint("MissingPermission")
    fun bondedBluetoothDevices(): List<DiscoveredDevice> {
        if (Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter ?: return emptyList()
        return runCatching { adapter.bondedDevices.map { DiscoveredDevice(it.name ?: "Bluetooth device", it.address, "Bluetooth · paired") } }.getOrDefault(emptyList())
    }
    fun stop() {
        listeners.forEach { listener -> runCatching { nsd.stopServiceDiscovery(listener) } }
        listeners.clear()
    }
}
