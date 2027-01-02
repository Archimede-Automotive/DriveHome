package com.archimede.drivehome

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal enum class HeaderGpsState(val description:String){
 OFF("GPS disattivato"), WAITING("GPS in attesa"), LIVE("GPS valido"), CACHED("GPS ultimo dato, non corrente"),
 PERMISSION_REQUIRED("GPS: posizione precisa non autorizzata"), UNAVAILABLE("GPS non disponibile")
}
internal fun headerGpsState(enabled:Boolean,diagnostic:GpsDiagnosticSnapshot?):HeaderGpsState=when{
 !enabled->HeaderGpsState.OFF
 diagnostic==null->HeaderGpsState.WAITING
 diagnostic.status==R.string.gps_active&&diagnostic.cached->HeaderGpsState.CACHED
 diagnostic.status==R.string.gps_active->HeaderGpsState.LIVE
 diagnostic.status==R.string.gps_precise_required->HeaderGpsState.PERMISSION_REQUIRED
 diagnostic.status==R.string.gps_unavailable->HeaderGpsState.UNAVAILABLE
 else->HeaderGpsState.WAITING
}
internal enum class HeaderBluetoothState(val description:String){
 UNKNOWN("Stato Bluetooth non disponibile"), PERMISSION_REQUIRED("Bluetooth: tocca per autorizzare il solo stato locale"),
 OFF("Bluetooth disattivato"), ACTIVE("Bluetooth attivo; collegamenti non verificati"), AUDIO_CONNECTED("Profilo audio Bluetooth collegato")
}
internal data class HeaderBluetooth(val state:HeaderBluetoothState,val requestPermission:()->Unit)
internal fun headerBluetoothState(permission:Boolean,adapterState:Int?,audioConnected:Boolean):HeaderBluetoothState=when{
 !permission->HeaderBluetoothState.PERMISSION_REQUIRED
 adapterState==BluetoothAdapter.STATE_OFF->HeaderBluetoothState.OFF
 adapterState==BluetoothAdapter.STATE_ON&&audioConnected->HeaderBluetoothState.AUDIO_CONNECTED
 adapterState==BluetoothAdapter.STATE_ON->HeaderBluetoothState.ACTIVE
 else->HeaderBluetoothState.UNKNOWN
}
private fun bluetoothStatus(context:Context):HeaderBluetoothState{
 if(Build.VERSION.SDK_INT>=31&&ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
  return HeaderBluetoothState.PERMISSION_REQUIRED
 return runCatching{
  val adapter=context.getSystemService(BluetoothManager::class.java)?.adapter?:return HeaderBluetoothState.UNKNOWN
  val adapterState=adapter.state
  val connected=adapterState==BluetoothAdapter.STATE_ON&&listOf(BluetoothProfile.A2DP,BluetoothProfile.HEADSET).any{adapter.getProfileConnectionState(it)==BluetoothProfile.STATE_CONNECTED}
  headerBluetoothState(true,adapterState,connected)
 }.getOrDefault(HeaderBluetoothState.UNKNOWN)
}
/** Foreground-only local adapter state. No polling, scanning, connection, identifier or storage. */
@Composable internal fun rememberHeaderBluetooth():HeaderBluetooth{
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 var state by remember{mutableStateOf(HeaderBluetoothState.UNKNOWN)}
 val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){state=bluetoothStatus(context)}
 DisposableEffect(context,lifecycle){
  var listening=false
  val receiver=object:BroadcastReceiver(){override fun onReceive(c:Context?,intent:Intent?){state=bluetoothStatus(context)}}
  fun start(){
   state=bluetoothStatus(context)
   if(!listening){
    val filter=IntentFilter().apply{addAction(BluetoothAdapter.ACTION_STATE_CHANGED);addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED");addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")}
    listening=runCatching{ContextCompat.registerReceiver(context,receiver,filter,ContextCompat.RECEIVER_EXPORTED);true}.getOrDefault(false)
   }
  }
  fun stop(){if(listening){runCatching{context.unregisterReceiver(receiver)};listening=false};state=HeaderBluetoothState.UNKNOWN}
  val observer=LifecycleEventObserver{_,event->when(event){Lifecycle.Event.ON_RESUME->start();Lifecycle.Event.ON_PAUSE->stop();else->Unit}}
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)&&!listening)start()
  onDispose{lifecycle.removeObserver(observer);stop()}
 }
 return HeaderBluetooth(state){if(Build.VERSION.SDK_INT>=31&&state==HeaderBluetoothState.PERMISSION_REQUIRED)launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)}
}
