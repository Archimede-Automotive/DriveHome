package com.archimede.drivehome
import android.bluetooth.BluetoothAdapter
import org.junit.Assert.*
import org.junit.Test

class PremiumHeaderStatusTest {
 @Test fun gpsNeverConfusesCachedPermissionAndLive(){
  assertEquals(HeaderGpsState.OFF,headerGpsState(false,GpsDiagnosticSnapshot(R.string.gps_active,4,false)))
  assertEquals(HeaderGpsState.WAITING,headerGpsState(true,null))
  assertEquals(HeaderGpsState.LIVE,headerGpsState(true,GpsDiagnosticSnapshot(R.string.gps_active,4,false)))
  assertEquals(HeaderGpsState.CACHED,headerGpsState(true,GpsDiagnosticSnapshot(R.string.gps_active,4,true)))
  assertEquals(HeaderGpsState.PERMISSION_REQUIRED,headerGpsState(true,GpsDiagnosticSnapshot(R.string.gps_precise_required,null,false)))
  assertEquals(HeaderGpsState.UNAVAILABLE,headerGpsState(true,GpsDiagnosticSnapshot(R.string.gps_unavailable,null,false)))
 }
 @Test fun bluetoothNeverInfersConnectedFromAnEnabledAdapter(){
  assertEquals(HeaderBluetoothState.PERMISSION_REQUIRED,headerBluetoothState(false,BluetoothAdapter.STATE_ON,true))
  assertEquals(HeaderBluetoothState.UNKNOWN,headerBluetoothState(true,null,false))
  assertEquals(HeaderBluetoothState.OFF,headerBluetoothState(true,BluetoothAdapter.STATE_OFF,false))
  assertEquals(HeaderBluetoothState.ACTIVE,headerBluetoothState(true,BluetoothAdapter.STATE_ON,false))
  assertEquals(HeaderBluetoothState.AUDIO_CONNECTED,headerBluetoothState(true,BluetoothAdapter.STATE_ON,true))
 }
}
