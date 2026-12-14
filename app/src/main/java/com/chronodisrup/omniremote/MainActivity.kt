package com.chronodisrup.omniremote

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.provider.Settings
import android.view.View
import android.view.KeyEvent
import android.widget.*
import android.media.AudioManager

class MainActivity : Activity() {
    private val bg=Color.rgb(7,14,25); private val panel=Color.rgb(15,27,43); private val mint=Color.rgb(73,229,194)
    private lateinit var content:LinearLayout; private lateinit var discovery:DeviceDiscovery
    private lateinit var ir:InfraredController; private lateinit var speaker:BluetoothSpeakerController
    private val seen=linkedMapOf<String,DiscoveredDevice>(); private var selectedFamily=DeviceCatalog.families.first()
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState); discovery=DeviceDiscovery(this); ir=InfraredController(this); speaker=BluetoothSpeakerController(this)
        window.statusBarColor=bg; window.navigationBarColor=bg
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bg);setPadding(22,24,22,12)}
        root.addView(label("CHRONODISRUP / DEVICE ECOSYSTEM",11,mint));root.addView(label("OMNIREMOTE",30,Color.WHITE,true));root.addView(label("ONE PHONE. MANY PROTOCOLS.",11,Color.LTGRAY))
        val scroll=ScrollView(this);content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,16,0,24)}
        scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);render()
        if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT),41)
        else speaker.connectProfileProxy{runOnUiThread{if(!isFinishing)render()}}
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==41 && grantResults.isNotEmpty() && grantResults[0]==PackageManager.PERMISSION_GRANTED)speaker.connectProfileProxy{runOnUiThread{render()}}}
    override fun onResume(){super.onResume();if(::speaker.isInitialized && (Build.VERSION.SDK_INT<31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED))speaker.connectProfileProxy{runOnUiThread{if(!isFinishing)render()}}}
    private fun label(t:String,s:Int,c:Int,b:Boolean=false)=TextView(this).apply{text=t;textSize=s.toFloat();setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,5,0,5)}
    private fun section(t:String,d:String){content.addView(label(t,17,Color.WHITE,true));content.addView(label(d,12,Color.LTGRAY))}
    private fun card(t:String,d:String){val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(15,12,15,12);setBackgroundColor(panel)};box.addView(label(t,14,Color.WHITE,true));box.addView(label(d,12,Color.LTGRAY));val lp=LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,6,0,6);content.addView(box,lp)}
    private fun action(t:String,fn:()->Unit){val b=Button(this).apply{text=t;setTextColor(bg);setBackgroundColor(mint);setOnClickListener{fn()}};val lp=LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,5);content.addView(b,lp)}
    private fun field(h:String,v:String)=EditText(this).apply{setSingleLine(true);hint=h;setText(v);setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setPadding(14,8,14,8);setBackgroundColor(panel)}
    private fun render(){
        content.removeAllViews();section("HARDWARE STATUS","Detected from this phone.")
        val irStatus=ir.status();card("INFRARED",if(irStatus.available)"Emitter detected · ${irStatus.frequencies.size} carrier ranges" else "No built-in IR emitter detected.")
        section("BLUETOOTH SPEAKER","Pair the speaker in Android Bluetooth settings. This adapter checks A2DP and sends media keys to the phone's active media session.")
        val link=speaker.status()
        card("A2DP CONNECTION",when{!link.available->"Bluetooth off/unavailable or profile permission not granted.";link.connectedNames.isEmpty()->"No connected Bluetooth audio device. Pair and connect the speaker.";else->"Connected: ${link.connectedNames.joinToString()} · ${if(link.playing)"A2DP playing" else "idle"}"})
        action("PAIR / CONNECT SPEAKER"){startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))}
        val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        fun mediaButton(t:String,key:Int){val b=Button(this).apply{text=t;setTextColor(bg);setBackgroundColor(mint);setOnClickListener{val r=speaker.mediaKey(key);card(if(r.isSuccess)"MEDIA KEY SENT" else "MEDIA KEY FAILED",r.exceptionOrNull()?.message ?: "Sent to Android's active media player. Start a phone media player and ensure speaker is connected.")}};controls.addView(b,LinearLayout.LayoutParams(0,-2,1f))}
        mediaButton("PREV",KeyEvent.KEYCODE_MEDIA_PREVIOUS);mediaButton("PLAY / PAUSE",KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);mediaButton("NEXT",KeyEvent.KEYCODE_MEDIA_NEXT);content.addView(controls)
        val volume=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val down=Button(this).apply{text="VOL −";setOnClickListener{speaker.volume(false);render()}}
        val up=Button(this).apply{text="VOL +";setOnClickListener{speaker.volume(true);render()}}
        volume.addView(down);volume.addView(label("Phone media volume: ${speaker.volumeText()}",12,Color.WHITE),LinearLayout.LayoutParams(0,-2,1f));volume.addView(up);content.addView(volume)
        action("REFRESH SPEAKER STATUS"){render()}
        card("MP3 / USB / SD MODE", "A2DP is for streaming phone audio to the speaker. It does not expose the speaker's internal MP3/USB/SD player. Controlling that mode needs a documented model-specific Bluetooth command protocol; ordinary A2DP cannot do it.")
        section("PAIRED BLUETOOTH DEVICES","Devices already paired in Android.")
        val paired=discovery.bondedBluetoothDevices();if(paired.isEmpty())card("NO PAIRED DEVICES","Pair your speaker first.") else paired.forEach{card(it.name,it.detail)}
        section("IR DEVICE SELECTOR","Choose protocol and enter verified hexadecimal address and command.")
        val spinner=Spinner(this);spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,DeviceCatalog.families.map{"${it.category} · ${it.protocol.label}"});spinner.setSelection(DeviceCatalog.families.indexOf(selectedFamily).coerceAtLeast(0));content.addView(spinner)
        val address=field("Device address (hex)","00");val command=field("Command (hex)","45");content.addView(address);content.addView(command)
        val note=label(selectedFamily.note,11,Color.LTGRAY);content.addView(note)
        spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:AdapterView<*>?){};override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){selectedFamily=DeviceCatalog.families[pos];note.text=selectedFamily.note}}
        action("TRANSMIT IR COMMAND"){val a=address.text.toString().trim().removePrefix("0x").toLongOrNull(16);val c=command.text.toString().trim().removePrefix("0x").toLongOrNull(16);if(a==null||c==null){card("INVALID HEX","Enter valid hex values.");return@action};val encoded=runCatching{IrProtocolEngine.encode(selectedFamily.protocol,a,c)};if(encoded.isFailure){card("CODE ERROR",encoded.exceptionOrNull()?.message ?: "Invalid code");return@action};val frame=encoded.getOrThrow();val result=ir.transmit(frame.carrierHz,frame.timingsMicros);card(if(result.isSuccess)"IR SENT" else "IR FAILED",result.exceptionOrNull()?.message ?: "Transmitted; target response is not confirmed.")}
        section("NETWORK DISCOVERY","Local DNS-SD service discovery.")
        action("SCAN LOCAL NETWORK"){discovery.discoverNetwork({d->runOnUiThread{seen[d.transport+d.detail]=d;renderDiscovered()}},{msg->runOnUiThread{card("DISCOVERY",msg)}});card("SCAN STARTED","Waiting for service advertisements.")}
        renderDiscovered()
    }
    private fun renderDiscovered(){section("DISCOVERED DEVICES","Actual devices returned by discovery.");if(seen.isEmpty())card("NONE YET","Start a scan.")else seen.values.forEach{card(it.name,it.detail+" · "+it.transport)}}
    override fun onDestroy(){discovery.stop();speaker.close();super.onDestroy()}
}
