package com.archimede.drivehome

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Local sensors only, no location requests, files, logging or network. */
@Composable internal fun rememberMagneticHeading(enabled:Boolean):MagneticHeading?{
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 var heading by remember{mutableStateOf<MagneticHeading?>(null)}
 DisposableEffect(enabled,lifecycle,context){
  val manager=context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  val rotation=manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
  val accel=manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  val mag=manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
  val matrix=FloatArray(9)
  var active=false
  var gravity:FloatArray?=null
  var field:FloatArray?=null
  var gravityTime=0L
  var fieldTime=0L
  var magneticAccuracy=SensorManager.SENSOR_STATUS_UNRELIABLE
  var lastPublished=0L
  fun clear(){heading=null}
  @Suppress("DEPRECATION")
  fun publish(time:Long){
   val now=SystemClock.elapsedRealtime()
   if(!active||now-time !in 0L..1000L){clear();return}
   if(now-lastPublished<150L)return
   lastPublished=now
   val display=(context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
   val degrees=MagneticHeadingPolicy.fromMatrix(matrix,display?.rotation?:0)
   heading=degrees?.let{MagneticHeading(it,time)}
  }
  val listener=object:SensorEventListener{
   override fun onAccuracyChanged(sensor:Sensor,accuracy:Int){
    if(sensor.type==Sensor.TYPE_MAGNETIC_FIELD)magneticAccuracy=accuracy
    if((sensor.type==Sensor.TYPE_ROTATION_VECTOR||sensor.type==Sensor.TYPE_MAGNETIC_FIELD)&&accuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM)clear()
   }
   override fun onSensorChanged(event:SensorEvent){
    if(!active)return
    val time=event.timestamp/1_000_000L
    when(event.sensor.type){
     Sensor.TYPE_ROTATION_VECTOR->{
      if(event.accuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM||
       event.values.size<3||event.values.any{!it.isFinite()}||
       (event.values.size>=5&&event.values[4]>=0f&&event.values[4]>0.61f)){clear();return}
      SensorManager.getRotationMatrixFromVector(matrix,event.values)
      publish(time)
     }
     Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_MAGNETIC_FIELD->{
      if(event.values.size<3||event.values.take(3).any{!it.isFinite()}){clear();return}
      if(event.sensor.type==Sensor.TYPE_ACCELEROMETER){
       gravity=event.values.copyOf(3);gravityTime=time
      }else{
       magneticAccuracy=event.accuracy
       field=event.values.copyOf(3);fieldTime=time
      }
      val g=gravity;val f=field
      val now=SystemClock.elapsedRealtime()
      if(g==null||f==null||magneticAccuracy<SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM||
       now-gravityTime !in 0L..1000L||now-fieldTime !in 0L..1000L){clear();return}
      val norm=kotlin.math.sqrt(g.sumOf{it.toDouble()*it})
      val strength=kotlin.math.sqrt(f.sumOf{it.toDouble()*it})
      if(norm !in 7.0..12.5||strength !in 15.0..90.0||!SensorManager.getRotationMatrix(matrix,null,g,f)){clear();return}
      publish(minOf(gravityTime,fieldTime))
     }
    }
   }
  }
  fun stop(){
   active=false;manager?.unregisterListener(listener)
   gravity=null;field=null;gravityTime=0;fieldTime=0;lastPublished=0;clear()
  }
  fun start(){
   if(!enabled||active||manager==null)return
   active=true
   if(rotation!=null&&manager.registerListener(listener,rotation,SensorManager.SENSOR_DELAY_UI))return
   if(accel!=null&&mag!=null&&manager.registerListener(listener,accel,SensorManager.SENSOR_DELAY_UI)&&
    manager.registerListener(listener,mag,SensorManager.SENSOR_DELAY_UI))return
   stop()
  }
  val observer=LifecycleEventObserver{_,event->when(event){
   Lifecycle.Event.ON_RESUME->start()
   Lifecycle.Event.ON_PAUSE,Lifecycle.Event.ON_STOP->stop()
   else->Unit
  }}
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))start()
  onDispose{lifecycle.removeObserver(observer);stop()}
 }
 return if(enabled)heading else null
}
