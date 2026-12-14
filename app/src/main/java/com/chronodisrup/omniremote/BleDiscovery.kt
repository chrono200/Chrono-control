package com.chronodisrup.omniremote

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

class BleDiscovery(private val context:Context) {
    private val adapter=(context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var scanner:BluetoothLeScanner?=null
    private var callback:ScanCallback?=null
    @SuppressLint("MissingPermission")
    fun start(onFound:(String,String,String)->Unit,onError:(String)->Unit) {
        if(Build.VERSION.SDK_INT>=31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED){onError("Bluetooth scan permission not granted.");return}
        scanner=adapter?.bluetoothLeScanner
        val s=scanner ?: run{onError("BLE scanner unavailable; check Bluetooth is enabled.");return}
        val cb=object:ScanCallback(){
            override fun onScanResult(type:Int,result:ScanResult){
                val name=runCatching{result.device.name}.getOrNull() ?: result.scanRecord?.deviceName ?: "Unnamed BLE device"
                val address=result.device.address
                val services=result.scanRecord?.serviceUuids?.joinToString{it.uuid.toString()} ?: "No advertised service UUID"
                onFound(name,address,services)
            }
            override fun onScanFailed(errorCode:Int){onError("BLE scan failed: $errorCode")}
        }
        callback=cb
        runCatching{s.startScan(null,ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),cb)}
            .onFailure{onError(it.message ?: "Could not start BLE scan")}
    }
    @SuppressLint("MissingPermission")
    fun stop(){val s=scanner;val cb=callback;if(s!=null && cb!=null)runCatching{s.stopScan(cb)};callback=null;scanner=null}
}
