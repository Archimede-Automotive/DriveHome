package com.archimede.drivehome

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileNotFoundException

/** Process-scoped main-thread owner. Tiny atomic snapshot, legacy v1 migration.
 * No GPS history; ordinary signed in-place APK updates retain internal files.
 * A user export is necessary if Android removes app data. */
internal class TripSession private constructor(context:Context,private val prefs:SharedPreferences){
 companion object{
  private const val KEY="trip_totals_v1"
  private const val CHECKPOINT_MS=5_000L
  private var instance:TripSession?=null
  @Synchronized fun get(context:Context):TripSession=
   instance?:TripSession(context.applicationContext,context.applicationContext.getSharedPreferences("drivehome_trip",Context.MODE_PRIVATE)).also{instance=it}
 }
 private val file=AtomicFile(File(context.filesDir,"trip-totals-v2.txt"))
 private data class Loaded(val reading:TripReading,val persisted:Boolean,val blocked:Boolean)
 private fun load():Loaded{
  try{
   val decoded=file.openRead().use{TripSnapshot.read(it)}
   return if(decoded!=null)Loaded(decoded,true,false)else Loaded(TripReading(),false,true)
  }catch(_:FileNotFoundException){
   if(file.baseFile.exists()||File(file.baseFile.path+".bak").exists())return Loaded(TripReading(),false,true)
  }catch(_:Exception){return Loaded(TripReading(),false,true)}
  val raw=runCatching{prefs.getString(KEY,null)}.getOrElse{return Loaded(TripReading(),false,true)}
  if(raw==null)return Loaded(TripReading(),false,prefs.contains(KEY))
  val decoded=TripSnapshot.decode(raw)
  return if(decoded!=null)Loaded(decoded,false,false)else Loaded(TripReading(),false,true)
 }
 private val loaded=load()
 private var blocked=loaded.blocked
 private var engine=TripEngine(loaded.reading)
 var reading by mutableStateOf(engine.reading())
  private set
 var storageError by mutableStateOf(blocked)
  private set
 private var lastSaved=if(loaded.persisted)TripSnapshot.encode(reading)else null
 private var lastCheckpoint=SystemClock.elapsedRealtime()
 init{if(!blocked)checkpoint()}
 private fun persist(record:String):Boolean{
  var out:java.io.FileOutputStream?=null
  return try{
   out=file.startWrite()
   out.write(record.toByteArray(Charsets.UTF_8))
   out.fd.sync()
   file.finishWrite(out)
   file.openRead().use{TripSnapshot.read(it)?.let(TripSnapshot::encode)==record}
  }catch(_:Exception){out?.let{runCatching{file.failWrite(it)}};false}
 }
 fun accept(fix:TripFix,now:Long){
  if(blocked)return
  reading=engine.accept(fix,now)
  if(now-lastCheckpoint>=CHECKPOINT_MS)checkpoint()
 }
 fun disconnect(){reading=engine.disconnect();checkpoint()}
 fun reset(which:Int):Boolean{
  if(blocked)return false
  val old=reading
  reading=engine.reset(which)
  if(checkpoint())return true
  engine=TripEngine(old);reading=engine.reading();return false
 }
 fun calibrate(km:Long):Boolean{
  if(blocked)return false
  val old=reading
  reading=engine.calibrateOdometer(km)
  if(checkpoint())return true
  engine=TripEngine(old);reading=engine.reading();return false
 }
 fun exportRecord():String?=if(blocked)null else TripSnapshot.encode(reading)
 /** Restore is an explicit user-confirmed replacement. */
 fun restore(record:TripReading):Boolean{
  val next=TripSnapshot.encode(record)
  if(!persist(next)){storageError=true;return false}
  engine=TripEngine(record);reading=engine.reading()
  blocked=false;lastSaved=next;lastCheckpoint=SystemClock.elapsedRealtime();storageError=false
  return true
 }
 private fun checkpoint():Boolean{
  if(blocked)return false
  val next=TripSnapshot.encode(reading)
  val ok=next==lastSaved||persist(next)
  if(ok)lastSaved=next
  storageError=!ok
  lastCheckpoint=SystemClock.elapsedRealtime()
  return ok
 }
}
