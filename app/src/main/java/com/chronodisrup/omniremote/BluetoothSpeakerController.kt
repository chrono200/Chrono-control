package com.chronodisrup.omniremote

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

data class SpeakerLink(val available:Boolean,val connectedNames:List<String>,val playing:Boolean)
class BluetoothSpeakerController(private val context:Context) {
    private val adapter=(context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private val audio=context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    @Volatile private var proxy:BluetoothA2dp?=null
    @Volatile private var ready=false
    fun connectProfileProxy(onReady:()->Unit={}) {
        val bt=adapter ?: return
        runCatching { bt.getProfileProxy(context,object:BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile:Int,p:BluetoothProfile) { if(profile==BluetoothProfile.A2DP) proxy=p as BluetoothA2dp; ready=true; onReady() }
            override fun onServiceDisconnected(profile:Int) { if(profile==BluetoothProfile.A2DP) proxy=null; ready=false }
        },BluetoothProfile.A2DP) }
    }
    @SuppressLint("MissingPermission")
    fun status():SpeakerLink {
        val bt=adapter ?: return SpeakerLink(false,emptyList(),false)
        if(!bt.isEnabled) return SpeakerLink(false,emptyList(),false)
        val p=proxy ?: return SpeakerLink(false,emptyList(),false)
        return runCatching { val devices=p.connectedDevices; SpeakerLink(ready,devices.map{it.name ?: "Bluetooth audio device"},devices.any{p.isA2dpPlaying(it)}) }
            .getOrElse { SpeakerLink(ready,emptyList(),false) }
    }
    fun mediaKey(code:Int):Result<Unit> = runCatching {
        require(code in listOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,KeyEvent.KEYCODE_MEDIA_PLAY,KeyEvent.KEYCODE_MEDIA_PAUSE,KeyEvent.KEYCODE_MEDIA_NEXT,KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP,code))
    }
    fun volume(up:Boolean) { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,if(up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,AudioManager.FLAG_SHOW_UI) }
    fun volumeText()="${audio.getStreamVolume(AudioManager.STREAM_MUSIC)}/${audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}"
    fun close(){ proxy?.let{runCatching{adapter?.closeProfileProxy(BluetoothProfile.A2DP,it)}}; proxy=null; ready=false }
}
