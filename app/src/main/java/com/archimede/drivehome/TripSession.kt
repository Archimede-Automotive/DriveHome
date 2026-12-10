package com.archimede.drivehome

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Process-scoped, main-thread owner. Only totals survive process loss; no GPS or wall time. */
internal class TripSession private constructor(private val prefs:SharedPreferences){
 companion object{
  private const val KEY="trip_totals_v1"
  private const val CHECKPOINT_MS=5_000L
  private var instance:TripSession?=null
  @Synchronized fun get(context:Context):TripSession=
   instance?:TripSession(context.applicationContext.getSharedPreferences("drivehome_trip",Context.MODE_PRIVATE)).also{instance=it}
 }
 private val engine=TripEngine(TripSnapshot.decode(runCatching{prefs.getString(KEY,null)}.getOrNull())?:TripReading())
 var reading by mutableStateOf(engine.reading())
  private set
 private var lastSaved=TripSnapshot.encode(reading)
 private var lastCheckpoint=SystemClock.elapsedRealtime()
 fun accept(fix:TripFix,now:Long){
  reading=engine.accept(fix,now)
  if(now-lastCheckpoint>=CHECKPOINT_MS)checkpoint()
 }
 fun disconnect(){reading=engine.disconnect();checkpoint()}
 fun reset(which:Int){reading=engine.reset(which);checkpoint()}
 private fun checkpoint(){
  val next=TripSnapshot.encode(reading)
  if(next!=lastSaved){
   // SharedPreferences applies both counters as one record; lifecycle flushes pending writes.
   prefs.edit().putString(KEY,next).apply()
   lastSaved=next
  }
  lastCheckpoint=SystemClock.elapsedRealtime()
 }
}
