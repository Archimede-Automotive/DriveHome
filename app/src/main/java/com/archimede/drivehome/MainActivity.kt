package com.archimede.drivehome

import android.os.Bundle
import android.os.UserManager
import android.os.Build
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import androidx.activity.OnBackPressedCallback
import android.content.Intent
import android.content.ComponentName
import android.content.ActivityNotFoundException
import android.provider.Settings
import android.widget.Toast
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import java.time.ZonedDateTime
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

data class LaunchApp(val label: String, val component: ComponentName) {
 val id get() = component.flattenToString()
 val pkg get() = component.packageName
}

class MainActivity : ComponentActivity() {
 private val prefs by lazy { getSharedPreferences("drivehome", MODE_PRIVATE) }
 private var apps by mutableStateOf(emptyList<LaunchApp>())
 private var updateInventoryRevision by mutableIntStateOf(0)
 private var page by mutableStateOf(0)
 private val radioSession by lazy { DriveWaveSession(this,AudioPeer.WAVE) }
 private val musicSession by lazy { DriveWaveSession(this,AudioPeer.MUSIC) }
 private val widgets by lazy { HomeWidgetHost(this) }
 private val tripSession by lazy{TripSession.get(this)}
 // HOME is eligible during Direct Boot, but credential-encrypted services and UI are not.
 private var started=false
 private var resumed by mutableStateOf(false)
 private var dashboardReady=false
 private var sessionsStarted=false
 private var unlockRegistered=false
 private var alertWindowFocused by mutableStateOf(false)
 private val waitingBack=object:OnBackPressedCallback(true){
  override fun handleOnBackPressed(){if(!isDefaultHome())finish()}
 }
 private val unlockReceiver=object:BroadcastReceiver(){
  override fun onReceive(context:Context,intent:Intent){
   if(intent.action==Intent.ACTION_USER_UNLOCKED)activateAfterUnlock()
  }
 }
 private fun userUnlocked():Boolean=getSystemService(UserManager::class.java)?.isUserUnlocked==true
 private fun startSessions(){
  if(!DirectBootPolicy.canStartSessions(dashboardReady,started,sessionsStarted))return
  sessionsStarted=true
  radioSession.start();musicSession.start();widgets.start()
 }
 private fun stopSessions(){
  if(!sessionsStarted)return
  sessionsStarted=false
  tripSession.disconnect();widgets.stop();radioSession.close();musicSession.close()
 }
 private fun activateAfterUnlock():Boolean{
  if(!DirectBootPolicy.canPromote(userUnlocked(),dashboardReady,isFinishing||isDestroyed))return false
  dashboardReady=true
  waitingBack.isEnabled=false
  enableEdgeToEdge()
  // Disposable CI emulator only: test the full viewport without altering OEM settings or release behavior.
  applyQaBars(intent)
  startSessions()
  if(resumed)refreshApps()
  setContent{Dashboard()}
  unregisterUnlockReceiver()
  return true
 }
 private fun unregisterUnlockReceiver(){
  if(unlockRegistered){unregisterReceiver(unlockReceiver);unlockRegistered=false}
 }
 override fun onStart(){super.onStart();started=true;activateAfterUnlock();startSessions()}
 override fun onStop(){started=false;stopSessions();super.onStop()}
 override fun onResume(){
  super.onResume();resumed=true;alertWindowFocused=hasWindowFocus()
  if(!activateAfterUnlock()&&dashboardReady)refreshApps()
 }
 override fun onPause(){resumed=false;alertWindowFocused=false;super.onPause()}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);alertWindowFocused=hasFocus&&resumed}
 override fun onDestroy(){unregisterUnlockReceiver();super.onDestroy()}
 private fun refreshApps(){
  updateInventoryRevision++
  widgets.refresh()
  apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
   .map { LaunchApp(it.loadLabel(packageManager).toString(),ComponentName(it.activityInfo.packageName,it.activityInfo.name)) }
   .filter { it.pkg != packageName }.distinctBy { it.id }.sortedBy { it.label.lowercase(Locale.getDefault()) }
 }
 @Deprecated("Platform widget configuration result")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(dashboardReady)widgets.onResult(requestCode,resultCode,data)
 }
 override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); page=0; if(dashboardReady)applyQaBars(intent) }
 /** Test-only: applies to initial and singleTask-delivered intents. No production OEM changes. */
 private fun applyQaBars(intent:Intent){
  if(!BuildConfig.DEBUG||!intent.hasExtra("qa_hide_system_bars"))return
  val hide=intent.getBooleanExtra("qa_hide_system_bars",false)
  val decor=window.decorView
  val controller=WindowCompat.getInsetsController(window,decor)
  val type=androidx.core.view.WindowInsetsCompat.Type.systemBars()
  if(hide)controller.hide(type)else controller.show(type)
  decor.postDelayed({
   val insets=androidx.core.view.ViewCompat.getRootWindowInsets(decor)
   if(insets!=null)android.util.Log.i("DriveHomeLayout","qaBars hide="+hide+" status="+insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.statusBars())+" nav="+insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.navigationBars()))
  },1500L)
 }
 private fun isDefaultHome():Boolean = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName==packageName
 private fun open(intent: Intent, error: Int = R.string.not_installed) {
  try { launchExternalActivity(intent) } catch (_: ActivityNotFoundException) { Toast.makeText(this,error,Toast.LENGTH_SHORT).show() }
  catch (_: SecurityException) { Toast.makeText(this,error,Toast.LENGTH_SHORT).show() }
 }
 private fun tryOpenPhone(intent:Intent?):Boolean {
  if(intent==null)return false
  return try { launchExternalActivity(intent);true }
  catch(_:ActivityNotFoundException){false}
  catch(_:SecurityException){false}
 }
 private fun openPhone(){
  // Prefer the actual public OEM phone activity. No call, service, broadcast or new permission.
  val pkg="com.nwd.android.phone"
  if(tryOpenPhone(packageManager.getLaunchIntentForPackage(pkg)))return
  if(tryOpenPhone(Intent(Intent.ACTION_DIAL).setPackage(pkg)))return
  open(Intent(Intent.ACTION_DIAL))
 }
 private fun launch(app: LaunchApp) {
  try {
   launchExternalActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component))
  } catch(_:ActivityNotFoundException){Toast.makeText(this,R.string.not_installed,Toast.LENGTH_SHORT).show()}
  catch(_:SecurityException){Toast.makeText(this,R.string.not_installed,Toast.LENGTH_SHORT).show()}
 }
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  onBackPressedDispatcher.addCallback(this,waitingBack)
  // Register before checking: an unlock racing the check cannot be missed.
  val filter=IntentFilter(Intent.ACTION_USER_UNLOCKED)
  if(Build.VERSION.SDK_INT>=33)registerReceiver(unlockReceiver,filter,Context.RECEIVER_NOT_EXPORTED)
  else registerReceiver(unlockReceiver,filter)
  unlockRegistered=true
  if(!activateAfterUnlock()){
   // Native, storage-free placeholder; no Compose, preferences, GPS, IPC, widgets or audio before unlock.
   setContentView(android.widget.FrameLayout(this).apply{
    setBackgroundColor(android.graphics.Color.rgb(10,14,20))
    addView(android.widget.TextView(this@MainActivity).apply{
     text="DriveHome ///\nAvvio in corso";textSize=26f
     contentDescription=getString(R.string.direct_boot_waiting)
     setTextColor(android.graphics.Color.WHITE);gravity=android.view.Gravity.CENTER
    },android.widget.FrameLayout.LayoutParams(-1,-1))
   })
  }
 }

 @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
 @Composable private fun Dashboard() {
  var mode by remember { mutableStateOf(runCatching{ThemeMode.valueOf(prefs.getString("theme","AUTOMATIC")!!)}.getOrDefault(ThemeMode.AUTOMATIC)) }
  val v6Layout=LocalConfiguration.current.screenWidthDp>=600 && LocalConfiguration.current.orientation==Configuration.ORIENTATION_PORTRAIT
   var safeStart by remember { mutableIntStateOf(prefs.getInt("v6_safe_start",28).coerceIn(0,72)) }
   val doorProvider=remember{DoorStatusProvider()}
   var doors by remember{mutableStateOf(doorProvider.read())}
   DisposableEffect(Unit){
    val doorIpc=DriveCanDoorIpc(this@MainActivity,doorProvider){doors=it}
    val lifecycleObserver=androidx.lifecycle.LifecycleEventObserver{_,event->
     when(event){
      androidx.lifecycle.Lifecycle.Event.ON_START -> doorIpc.start()
      androidx.lifecycle.Lifecycle.Event.ON_STOP -> {doorProvider.disableSimulation();doorIpc.stop()}
      else -> Unit
     }
    }
    lifecycle.addObserver(lifecycleObserver)
    if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))doorIpc.start()
    onDispose{lifecycle.removeObserver(lifecycleObserver);doorProvider.disableSimulation();doorIpc.close()}
   }
   var vehicleName by remember{mutableStateOf(GtDialPolicy.vehicleLabel(prefs.getString("gt_vehicle_name","Ford Fiesta VI").orEmpty()))}
  var showVehicleName by remember{mutableStateOf(prefs.getBoolean("gt_vehicle_visible",true))}
  var showHybrid by remember{mutableStateOf(prefs.getBoolean("gt_hybrid_visible",true))}
  var favorites by remember { mutableStateOf(prefs.getStringSet("favorites",emptySet())?.toSet() ?: emptySet()) }
  var hidden by remember { mutableStateOf(prefs.getStringSet("hidden",emptySet())?.toSet() ?: emptySet()) }
  var gpsEnabled by remember { mutableStateOf(prefs.getBoolean("gps_enabled",false)) }
  var gpsDiagnostic by remember { mutableStateOf<GpsDiagnosticSnapshot?>(null) }
  LaunchedEffect(Unit){prefs.edit().remove("assisted_gps").remove("google_gps").apply()}
  var autoWidgetSize by remember { mutableStateOf(prefs.getBoolean("widget_auto_size",true)) }
  var homeWidget by remember { mutableStateOf(prefs.getBoolean("dashboard_widget_visible",false)) }
  var homeMedia by remember { mutableStateOf(prefs.getBoolean("dashboard_media",true)) }
  var homeActions by remember { mutableStateOf(prefs.getBoolean("dashboard_actions",true)) }
  // Historical dashboard_favorites preference retained on disk; favorites now live in Apps.
  var homeSuggestions by remember { mutableStateOf(prefs.getBoolean("gt_suggested_shortcuts",true)) }
  var excludedSuggestions by remember { mutableStateOf(prefs.getStringSet("gt_suggested_excluded",emptySet()).orEmpty().toSet()) }
  var fmId by remember { mutableStateOf(prefs.getString("oem_fm_component","").orEmpty()) }
  var fmPicker by remember { mutableStateOf(false) }
  var fmConfirm by remember { mutableStateOf<LaunchApp?>(null) }
  var fmSigner by remember { mutableStateOf(prefs.getString("oem_fm_verified_signer",null)) }
  var mediaInspection by remember { mutableStateOf<LaunchApp?>(null) }
  val fmCandidates=apps.filter{PublicAudioPolicy.allowed(it.pkg)}
  val fmInstalled=fmCandidates.firstOrNull{it.id==fmId}
  val fmApp=remember(fmInstalled,fmSigner,updateInventoryRevision){
   fmInstalled?.takeIf{PublicAudioPolicy.confirmedFm(it.pkg,fmSigner,installedSigner(this@MainActivity,it.pkg))}
  }
  val setFm:(String,String?)->Unit={id,signer->fmId=id;fmSigner=signer
   prefs.edit().putString("oem_fm_component",id).putString("oem_fm_verified_signer",signer).apply()
  }
  var approvedAudio by remember{mutableStateOf(PublicAudioPolicy.approvals(prefs.getStringSet("public_audio_approvals",emptySet()).orEmpty()))}
  var publicPicker by remember{mutableStateOf(false)}
  val saveApproval:(Map<String,String>)->Unit={next->approvedAudio=next;prefs.edit().putStringSet("public_audio_approvals",next.mapNotNull{(pkg,signer)->PublicAudioPolicy.approval(pkg,signer)}.toSet()).apply()}
  val externalSessions=rememberPublicAudioSessions(approvedAudio,apps.map{it.pkg}.toSet(),updateInventoryRevision)
  var showSpeed by remember { mutableStateOf(prefs.getBoolean("home_speed",true)) }
  var showRoadLimit by remember { mutableStateOf(prefs.getBoolean("road_limit_enabled",true)) }
  val roadLimitStore=remember{RoadLimitStore(this@MainActivity)}
  var roadLimitRevision by remember{mutableIntStateOf(0)}
  var roadDiagnostics by remember{mutableStateOf(prefs.getBoolean("road_limit_diagnostics",false))}
  var lastRoadStatus by remember{mutableStateOf<LimitStatus?>(null)}
  var showRoadCredit by remember{mutableStateOf(true)}
  LaunchedEffect(Unit){delay(6500);showRoadCredit=false}
  // Debug evidence only. Let the temporary attribution leave composition and
  // finish layout before UIAutomator traverses the legacy Home hierarchy.
  if(BuildConfig.DEBUG && !v6Layout && page==0 && (!showRoadCredit || !showRoadLimit)){
   LaunchedEffect(Unit){
    repeat(2){ androidx.compose.runtime.withFrameNanos { Unit } }
    android.util.Log.i("DriveHomeLayout","legacyHomeAfterCredit=true")
   }
  }
  // Session-only opt-in: never enabled automatically after restart.
  var roadSharedEnabled by remember{mutableStateOf(prefs.getBoolean("road_central_enabled",true))}
  var roadSharedStats by remember{mutableStateOf(com.archimede.roadshared.SharedRoadStats())}
  var roadConnectionStatus by remember{mutableStateOf<List<String>>(emptyList())}
  var roadConnectionBusy by remember{mutableStateOf(false)}
  var roadShadowEnabled by remember{mutableStateOf(false)}
  var roadShadowStats by remember{mutableStateOf(RoadShadowStats())}
  var quickNavigator by remember { mutableStateOf(prefs.getString("quick_navigator","drivehome").orEmpty()) }
  var vehicleInfo by remember { mutableStateOf(false) }
  var currentFix by remember { mutableStateOf<android.location.Location?>(null) }
  // Only aggregate distance and measured duration are stored locally.
  val tripReading=tripSession.reading
  val tripScope=rememberCoroutineScope()
  var restoreTrip by remember{mutableStateOf<TripReading?>(null)}
  var tripMessage by remember{mutableStateOf<Int?>(null)}
  var odoEdit by remember{mutableStateOf(false)}
  var odoDraft by remember{mutableStateOf("")}
  val backupTrip=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
   val record=tripSession.exportRecord()
   if(uri!=null&&record!=null)tripScope.launch{
    val ok=withContext(Dispatchers.IO){runCatching{
     require(uri.scheme=="content")
     requireNotNull(contentResolver.openOutputStream(uri,"wt")).use{it.write(record.toByteArray(Charsets.UTF_8))}
    }.isSuccess}
    tripMessage=if(ok)R.string.trip_backup_saved else R.string.trip_storage_error
   }
  }
  val importTrip=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
   if(uri!=null)tripScope.launch{
    val restored=withContext(Dispatchers.IO){runCatching{
     require(uri.scheme=="content")
     requireNotNull(contentResolver.openInputStream(uri)).use{TripSnapshot.read(it)}
    }.getOrNull()}
    if(restored!=null)restoreTrip=restored else tripMessage=R.string.trip_import_invalid
   }
  }
  var tripSelected by remember{mutableIntStateOf(0)}
  var tripHeaderMode by remember{mutableIntStateOf(prefs.getInt("trip_header_mode",0).coerceIn(0,2))}
  var rotatingCompass by remember{mutableStateOf(prefs.getBoolean("compass_rotating_dial",false))}
  val setTripMode:(Int)->Unit={tripHeaderMode=it;prefs.edit().putInt("trip_header_mode",it).apply()}
  LaunchedEffect(Unit){if(prefs.contains("weather_opt_in_v1"))prefs.edit().remove("weather_opt_in_v1").apply()}
  val courseTracker=remember{GpsCourseTracker()}
  var gpsCourse by remember{mutableStateOf<TripHeading?>(null)}
  val tripFix:(android.location.Location?)->Unit={fix->
   if(fix==null){courseTracker.clear();gpsCourse=null;tripSession.disconnect()}else {
    val sample=TripFix(fix.elapsedRealtimeNanos/1_000_000L,fix.accuracy.toDouble(),
     if(fix.hasSpeed())fix.speed.toDouble()else null,
     if(fix.hasSpeedAccuracy())fix.speedAccuracyMetersPerSecond.toDouble()else null,
     if(fix.hasBearing())fix.bearing.toDouble()else null,
     if(fix.hasBearingAccuracy())fix.bearingAccuracyDegrees.toDouble()else null)
    val elapsed=android.os.SystemClock.elapsedRealtime()
    gpsCourse=courseTracker.accept(sample,elapsed)
    tripSession.accept(sample,elapsed)
   }
  }
  var solarDay by remember { mutableStateOf<SolarDay?>(null) }
  var solarMinute by remember { mutableLongStateOf(Long.MIN_VALUE) }
  val setGpsEnabled:(Boolean)->Unit={if(gpsEnabled!=it)gpsDiagnostic=null;gpsEnabled=it;if(!it){solarDay=null;solarMinute=Long.MIN_VALUE;currentFix=null;courseTracker.clear();gpsCourse=null;tripSession.disconnect()};prefs.edit().putBoolean("gps_enabled",it).apply()}
  val navApps=apps.filter{isNavigator(it.pkg)}.distinctBy{it.pkg}
  val favoriteApps=apps.filter{it.id in favorites&&it.id !in hidden}
  val suggestedApps=if(homeSuggestions) GtDialPolicy.suggestedPackages.mapNotNull{group->
   group.firstNotNullOfOrNull{pkg->apps.firstOrNull{it.pkg==pkg&&it.id !in hidden&&it.id !in excludedSuggestions}}
  }.filter{app->favoriteApps.none{it.pkg==app.pkg}} else emptyList()
  var navigatorChooser by remember { mutableStateOf(false) }
  var pendingDestination by remember { mutableStateOf("") }
  var recent by remember { mutableStateOf<List<String>>(emptyList()) }
  val addressBook=remember{CockpitAddressBook(this)}
  val startDestination:(LaunchApp,String)->Unit={app,value->
   val q=DestinationLaunchPolicy.clean(value)
   if(q.isEmpty())launch(app)
   else {
    val share=DestinationLaunchPolicy.driveNavShare(app.pkg,q)
    val uri=DestinationLaunchPolicy.uri(app.pkg,q)
    val intent=if(share!=null){
     val pin=DriveUpdateInventory.apps.single{it.name=="DriveNav"}.signer
     if(pin!=null&&hasExactSigner(this,app.pkg,pin))Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,share).setPackage(app.pkg)
     else null
    }else uri?.let{Intent(Intent.ACTION_VIEW,Uri.parse(it)).setPackage(app.pkg)}
    if(intent==null)Toast.makeText(this,R.string.cockpit_destination_unsupported,Toast.LENGTH_LONG).show()
    else try{launchExternalActivity(intent);recent=(listOf(q)+recent.filter{it!=q}).take(8)}
    catch(_:ActivityNotFoundException){Toast.makeText(this,R.string.cockpit_destination_failed,Toast.LENGTH_SHORT).show()}
    catch(_:SecurityException){Toast.makeText(this,R.string.cockpit_destination_failed,Toast.LENGTH_SHORT).show()}
   }
  }
  var widgetPicker by rememberSaveable { mutableStateOf(false) }
  var widgetRemove by rememberSaveable { mutableStateOf(false) }
  val navigate:(String)->Unit={value->
   val q=DestinationLaunchPolicy.clean(value)
   val target=navApps.firstOrNull{it.pkg==quickNavigator}
   if(target!=null&&(q.isEmpty()||DestinationLaunchPolicy.supports(target.pkg)))startDestination(target,q)
   else {pendingDestination=q;navigatorChooser=true}
  }
  val gpsPermission=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()){result->
   setGpsEnabled(result[android.Manifest.permission.ACCESS_FINE_LOCATION]==true)
  }
  val enableGps:()->Unit={
   if(androidx.core.content.ContextCompat.checkSelfPermission(this@MainActivity,android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED)setGpsEnabled(true)
   else gpsPermission.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION))
  }
  val peers=mapOf(AudioPeer.WAVE to radioSession,AudioPeer.MUSIC to musicSession)
  val integratedApps=remember(apps){AudioPeer.entries.mapNotNull{peer->
   apps.firstOrNull{it.pkg==peer.pkg}?.takeIf{peer.signer?.let{sig->hasExactSigner(this@MainActivity,peer.pkg,sig)}==true}
  }}
  val publicApps=remember(apps,approvedAudio,updateInventoryRevision){apps.filter{app->approvedAudio[app.pkg]?.let{hasExactSigner(this@MainActivity,app.pkg,it)}==true}.distinctBy{it.pkg}}
  val sourceApps=(listOfNotNull(fmApp)+integratedApps+publicApps).distinctBy{it.pkg}
  val sourceIds=sourceApps.map{it.pkg}.toSet()
  val sessions=peers.mapKeys{it.key.pkg}+externalSessions
  val observed=sessions.filter{(pkg,session)->pkg in sourceIds&&session.state.connected}.mapValues{it.value.state.audible}
  var selectedSource by remember{mutableStateOf(prefs.getString("selected_audio_package",null)?:prefs.getString("last_integrated_audio",null)?.let{v->AudioPeer.entries.firstOrNull{it.name==v}?.pkg})}
  var observedBefore by remember{mutableStateOf(emptyMap<String,Boolean>())}
  val selectSource:(String)->Unit={pkg->selectedSource=pkg;prefs.edit().putString("selected_audio_package",pkg).apply()}
  // Keep the explicit selection through transient service disconnects and app-list startup.
  val activeId=selectedSource?.takeIf{it in sourceIds}?:PublicAudioPolicy.choose(sourceIds,null,observed,observedBefore)
  LaunchedEffect(sourceIds,observed){
   if(sourceIds.isNotEmpty()){
    val next=PublicAudioPolicy.choose(sourceIds,selectedSource,observed,observedBefore)
    observedBefore=observedBefore.filterKeys{it in sourceIds}+observed
    if(next!=null&&next!=selectedSource)selectSource(next)
   }
  }
  val activeApp=sourceApps.firstOrNull{it.pkg==activeId}
  val openSource:(LaunchApp)->Unit={app->selectSource(app.pkg);launch(app)}
  val displayMedia=homeMedia&&(activeApp!=null||v6Layout)
  var audioManage by remember { mutableStateOf(false) }
  var audioApps by remember { mutableStateOf(false) }
  var audioBluetooth by remember { mutableStateOf(false) }
  var mediaVideo by remember { mutableStateOf(false) }
  var mediaApps by remember { mutableStateOf(false) }
  var audioLocal by remember { mutableStateOf<Int?>(null) }
  var roleLinks by remember { mutableStateOf(EcosystemRole.entries.mapNotNull { role ->
   prefs.getString("ecosystem_link_"+role.name,null)?.let { role to it }
  }.toMap()) }
  var rolePicker by remember { mutableStateOf<EcosystemRole?>(null) }
  val resolveRole:(EcosystemRole)->LaunchApp?={role->EcosystemLinks.resolve(roleLinks[role],apps,{it.id},{it.pkg})}
  val saveRole:(EcosystemRole,LaunchApp?)->Unit={role,app->
   roleLinks=if(app==null)roleLinks-role else roleLinks+(role to app.id)
   prefs.edit().apply{if(app==null)remove("ecosystem_link_"+role.name)else putString("ecosystem_link_"+role.name,app.id)}.apply()
  }
  val waveApp=integratedApps.firstOrNull{it.pkg==AudioPeer.WAVE.pkg}
  val linkApp=apps.firstOrNull{it.pkg=="com.archimede.drivelink"}
  val multimediaApps=remember(apps,updateInventoryRevision){
   apps.distinctBy{it.pkg}.mapNotNull{app->
    val category=runCatching{packageManager.getApplicationInfo(app.pkg,0).category}.getOrNull()
    if(category in listOf(android.content.pm.ApplicationInfo.CATEGORY_AUDIO,android.content.pm.ApplicationInfo.CATEGORY_VIDEO,android.content.pm.ApplicationInfo.CATEGORY_IMAGE))app else null
   }
  }
  val waveInstalled=apps.any{it.pkg==AudioPeer.WAVE.pkg}
  val externalAudioApps=publicApps.filter{it.pkg!=fmApp?.pkg}
  val otherAudible=sourceApps.filter{it.pkg!=activeId&&sessions[it.pkg]?.state?.let{state->state.verified&&state.connected&&state.audible}==true}
  val openAudio:()->Unit={page=3}
  // Selection never sends a transport command or launches another activity.
  val selectAudioApp:(LaunchApp)->Unit={app->selectSource(app.pkg)}

  val quickPhone:()->Unit={openPhone()}
  val quickVehicle:()->Unit={vehicleInfo=true}

  var favoriteOnly by rememberSaveable { mutableStateOf(false) }
  var zonedNow by remember { mutableStateOf(ZonedDateTime.now()) }
  // Compose owns this job; onPause cancels it through the resumed key.
  // Recheck after delay as well, so no work runs while the window is paused.
  LaunchedEffect(mode,resumed) {
   if(!resumed)return@LaunchedEffect
   zonedNow=ZonedDateTime.now()
   while(resumed){
    delay(if(mode==ThemeMode.AUTOMATIC)1000L else 1000L*(60L-zonedNow.second))
    if(resumed)zonedNow=ZonedDateTime.now()
   }
  }
  val now=zonedNow.toLocalDateTime()
  val validSolar=solarDay?.takeIf{gpsEnabled && it.matches(zonedNow)}
  val updateSolar:(android.location.Location)->Unit={fix->
   currentFix=android.location.Location(fix)
   val instant=ZonedDateTime.now()
   val minute=instant.toEpochSecond()/60L
   if(gpsEnabled && (solarMinute!=minute || solarDay?.matches(instant)!=true)){
    solarMinute=minute
    solarDay=SolarTheme.calculate(instant,fix.latitude,fix.longitude)
   }
  }
  val dark=SolarTheme.dark(mode,zonedNow,validSolar)
  val magneticHeading=rememberMagneticHeading(page==0&&!v6Layout&&tripHeaderMode!=1)
  val accent by animateColorAsState(if(dark) Color(0xFFFF1744) else if(v6Layout) Color(0xFF0066FF) else Color(0xFFC5122B),animationSpec=tween(220),label="accent")
  val ink=if(dark) Color(0xFFF1F1F4) else Color(0xFF202126)
  val muted=if(dark) Color(0xFFB7B9BE) else Color(0xFF555961)
  val panel=if(v6Layout) {if(dark) Color(0xFF08131D) else Color(0xFFEAF4FD)} else if(dark) Color(0xFF101215) else Color(0xFFF9FAFB)
  val bg=if(v6Layout) {if(dark) Color(0xFF020811) else Color(0xFFE3F0FB)} else if(dark) Color(0xFF07080A) else Color(0xFFE5E8ED)
  val tint by animateColorAsState(if(dark) Color(0xFF500D18) else if(v6Layout) Color(0xFFD5E7FF) else Color(0xFFF8DDE1),animationSpec=tween(220),label="tint")
  val colors=if(dark) darkColorScheme(primary=accent,onPrimary=Color.White,secondary=muted,secondaryContainer=tint,onSecondaryContainer=accent,background=bg,onBackground=ink,surface=panel,onSurface=ink,onSurfaceVariant=muted,outline=Color(0xFF777981)) else lightColorScheme(primary=accent,onPrimary=Color.White,secondary=muted,secondaryContainer=tint,onSecondaryContainer=accent,background=bg,onBackground=ink,surface=panel,onSurface=ink,onSurfaceVariant=muted,outline=Color(0xFF777981))
  SideEffect {
   WindowCompat.getInsetsController(window,window.decorView).apply {
    isAppearanceLightStatusBars=!dark
    isAppearanceLightNavigationBars=!dark
   }
  }
  val toggleFavorite: (LaunchApp)->Unit = { app ->
   val removing=app.id in favorites
   if(!removing&&!HomeFavoritesPolicy.canAdd(favorites.size)){
    Toast.makeText(this,R.string.home_favorites_limit,Toast.LENGTH_SHORT).show()
   }else{
    favorites=if(removing) favorites-app.id else favorites+app.id
    excludedSuggestions=if(removing)excludedSuggestions+app.id else excludedSuggestions-app.id
    prefs.edit().putStringSet("favorites",favorites).putStringSet("gt_suggested_excluded",excludedSuggestions).apply()
   }
  }
  val toggleHidden: (LaunchApp)->Unit = { app ->
   hidden=if(app.id in hidden) hidden-app.id else hidden+app.id
   prefs.edit().putStringSet("hidden",hidden).apply()
  }
  BackHandler { when(homeBackAction(page,isDefaultHome())) { HomeBackAction.SHOW_HOME -> page=0; HomeBackAction.STAY_HOME -> Unit; HomeBackAction.EXIT_NON_DEFAULT -> finish() } }
  MaterialTheme(colorScheme=colors) {
   rolePicker?.let{role->
    AlertDialog(onDismissRequest={rolePicker=null},title={Text(role.label)},text={
     LazyColumn(Modifier.heightIn(max=340.dp)){
      val candidates=apps.filter{EcosystemLinks.eligible(it.pkg)}
      if(candidates.isEmpty())item{Text("Nessuna applicazione Archimede disponibile")}
      items(candidates,key={it.id}){app->
       TextButton(onClick={saveRole(role,app);rolePicker=null},modifier=Modifier.fillMaxWidth()){Column{Text(app.label);Text(app.pkg,style=MaterialTheme.typography.labelSmall)}}
      }
     }
    },confirmButton={TextButton(onClick={saveRole(role,null);rolePicker=null}){Text("Rimuovi collegamento")}},
    dismissButton={TextButton(onClick={rolePicker=null}){Text(stringResource(android.R.string.cancel))}})
   }
   if(mediaVideo)AlertDialog(onDismissRequest={mediaVideo=false},title={Text(stringResource(R.string.media_video))},text={Text(stringResource(R.string.media_video_block_note))},confirmButton={TextButton(onClick={mediaVideo=false}){Text(stringResource(R.string.gt_done))}})
   if(mediaApps)AlertDialog(onDismissRequest={mediaApps=false},title={Text(stringResource(R.string.media_multimedia_apps))},text={
    LazyColumn(Modifier.heightIn(max=340.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
     item{Text(stringResource(R.string.media_apps_note),style=MaterialTheme.typography.bodySmall)}
     if(multimediaApps.isEmpty())item{Text(stringResource(R.string.audio_app_missing))}
     items(multimediaApps,key={it.pkg}){app->
      Row(Modifier.fillMaxWidth().heightIn(min=48.dp).padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
       AppIcon(app,Modifier.size(32.dp));Text(app.label,Modifier.weight(1f))
      }
     }
    }
   },confirmButton={TextButton(onClick={mediaApps=false}){Text(stringResource(R.string.gt_done))}})
   if(audioManage)AlertDialog(onDismissRequest={audioManage=false},title={Text(stringResource(R.string.audio_manage_title))},text={
    LazyColumn(Modifier.heightIn(max=340.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
     item { Text(stringResource(R.string.audio_manage_note),style=MaterialTheme.typography.bodySmall) }
     item { Text(stringResource(R.string.audio_source_consent),style=MaterialTheme.typography.bodySmall) }
     item { OutlinedButton(onClick={audioManage=false;publicPicker=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(stringResource(R.string.audio_add_source))} }
     items(approvedAudio.keys.sorted(),key={"public-"+it}){pkg->
      val app=apps.firstOrNull{it.pkg==pkg}
      Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
       if(app!=null)AppIcon(app,Modifier.size(32.dp))
       Column(Modifier.weight(1f)){Text(app?.label?:pkg);Text(stringResource(if(externalSessions[pkg]?.state?.connected==true)R.string.audio_session_connected else R.string.gt_audio_external),style=MaterialTheme.typography.labelSmall)}
       TextButton(onClick={saveApproval(approvedAudio-pkg)}){Text(stringResource(R.string.audio_remove_source))}
      }
     }
     item { HorizontalDivider() }
     item { Text(stringResource(R.string.fm_note),style=MaterialTheme.typography.bodySmall) }
     item { OutlinedButton(onClick={audioManage=false;fmPicker=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(fmApp?.label?:stringResource(R.string.fm_choose))} }
     if(fmId.isNotBlank()&&fmApp==null)item{Text(stringResource(if(fmInstalled==null)R.string.not_installed else R.string.fm_confirmation_needed),color=accent)}
     if(fmId.isNotBlank())item{TextButton(onClick={setFm("",null)}){Text(stringResource(R.string.fm_remove))}}
    }
   },confirmButton={TextButton(onClick={audioManage=false}){Text(stringResource(R.string.gt_done))}})
   if(audioApps)AlertDialog(onDismissRequest={audioApps=false},title={Text(stringResource(R.string.audio_external_apps))},text={
    LazyColumn(Modifier.heightIn(max=340.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
     if(externalAudioApps.isEmpty())item{Text(stringResource(R.string.gt_audio_empty))}
     items(externalAudioApps,key={it.pkg}){app->
      Row(Modifier.fillMaxWidth().heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically){
       Row(Modifier.weight(1f).clickable{selectAudioApp(app);audioApps=false}.padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        AppIcon(app,Modifier.size(36.dp))
        Column(Modifier.weight(1f)){Text(app.label);Text(stringResource(if(sessions[app.pkg]?.state?.connected==true)R.string.audio_session_connected else R.string.gt_audio_external),style=MaterialTheme.typography.labelSmall)}
       }
       TextButton(onClick={audioApps=false;openSource(app)}){Text(stringResource(R.string.open_external_app))}
      }
     }
    }
   },confirmButton={TextButton(onClick={audioApps=false;publicPicker=true}){Text(stringResource(R.string.audio_add_source))}},dismissButton={TextButton(onClick={audioApps=false}){Text(stringResource(R.string.gt_done))}})
   if(audioBluetooth)AlertDialog(onDismissRequest={audioBluetooth=false},title={Text(stringResource(R.string.audio_bluetooth))},text={Text(stringResource(if(linkApp!=null)R.string.audio_bluetooth_note else R.string.audio_bluetooth_missing))},
    confirmButton={TextButton(onClick={audioBluetooth=false;linkApp?.let{launch(it)}}){Text(stringResource(if(linkApp!=null)R.string.audio_open_link else R.string.gt_done))}},
    dismissButton={if(linkApp!=null)TextButton(onClick={audioBluetooth=false}){Text(stringResource(android.R.string.cancel))}})
   audioLocal?.let{label->AlertDialog(onDismissRequest={audioLocal=null},title={Text(stringResource(label))},text={Text(stringResource(if(label==R.string.audio_dab)R.string.audio_dab_pending else R.string.audio_local_note))},confirmButton={TextButton(onClick={audioLocal=null}){Text(stringResource(R.string.gt_done))}})}
   if(publicPicker)AlertDialog(onDismissRequest={publicPicker=false},title={Text(stringResource(R.string.audio_add_source))},text={
    var query by remember{mutableStateOf("")}
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
     Text(stringResource(R.string.audio_source_consent),style=MaterialTheme.typography.bodySmall)
     OutlinedTextField(query,{query=it},label={Text(stringResource(R.string.search))},singleLine=true)
     LazyColumn(Modifier.heightIn(max=300.dp)){
      items(apps.filter{PublicAudioPolicy.inspectable(it.pkg)}.distinctBy{it.pkg}.filter{it.label.contains(query,true)||it.pkg.contains(query,true)},key={it.pkg}){app->
       val selected=approvedAudio.containsKey(app.pkg)
       val enabled=PublicAudioPolicy.allowed(app.pkg)&&(selected||approvedAudio.size<PublicAudioPolicy.MAX_APPS)
       Row(Modifier.fillMaxWidth().heightIn(min=52.dp).padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.weight(1f).clickable(enabled=enabled){
         if(selected)saveApproval(approvedAudio-app.pkg)
         else installedSigner(this@MainActivity,app.pkg)?.let{signer->saveApproval(approvedAudio+(app.pkg to signer))}
        },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
         AppIcon(app,Modifier.size(32.dp));Column(Modifier.weight(1f)){Text(app.label);Text(app.pkg,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)}
         Checkbox(checked=selected,onCheckedChange=null,enabled=enabled)
        }
        TextButton(onClick={publicPicker=false;mediaInspection=app}){Text(stringResource(R.string.audio_inspect))}
       }
      }
     }
    }
   },confirmButton={TextButton(onClick={publicPicker=false}){Text(stringResource(R.string.gt_done))}})
   if(fmPicker)AlertDialog(onDismissRequest={fmPicker=false},title={Text(stringResource(R.string.fm_choose))},text={
    var query by remember{mutableStateOf("")}
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
     Text(stringResource(R.string.fm_note),style=MaterialTheme.typography.bodySmall)
     OutlinedTextField(query,{query=it},label={Text(stringResource(R.string.search))},singleLine=true)
     LazyColumn(Modifier.heightIn(max=300.dp)){
      items(fmCandidates.filter{it.label.contains(query,true)||it.pkg.contains(query,true)},key={it.id}){app->
       Row(Modifier.fillMaxWidth().heightIn(min=52.dp).clickable{fmPicker=false;fmConfirm=app}.padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        AppIcon(app,Modifier.size(32.dp));Column(Modifier.weight(1f)){Text(app.label);Text(app.pkg,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)}
       }
      }
     }
    }
   },confirmButton={TextButton(onClick={fmPicker=false}){Text(stringResource(android.R.string.cancel))}},dismissButton={if(fmId.isNotBlank())TextButton(onClick={setFm("",null);fmPicker=false}){Text(stringResource(R.string.fm_remove))}})

   
   mediaInspection?.let{app->
    val info=remember(app.pkg,updateInventoryRevision){inspectPublicMedia(this@MainActivity,app.pkg)}
    val approved=PublicAudioPolicy.allowed(app.pkg)&&info.signer!=null&&approvedAudio[app.pkg]==info.signer
    val current=if(approved)externalSessions[app.pkg]?.state else null
    AlertDialog(onDismissRequest={mediaInspection=null;publicPicker=true},title={Text(app.label)},text={
     LazyColumn(Modifier.heightIn(max=400.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
      item{Text(stringResource(R.string.audio_inspection_note),style=MaterialTheme.typography.bodySmall)}
      item{Text(info.pkg);Text(stringResource(R.string.audio_inspect_version,info.version?:stringResource(R.string.audio_inspect_unknown)))}
      item{Text(stringResource(R.string.audio_inspect_signature,info.signer?:stringResource(R.string.audio_inspect_unknown)),style=MaterialTheme.typography.bodySmall)}
      if(!PublicAudioPolicy.allowed(app.pkg))item{Text(stringResource(R.string.audio_inspect_excluded),color=MaterialTheme.colorScheme.error)}
      else if(!approved)item{Text(stringResource(R.string.audio_inspect_not_approved))}
      if(info.services.isEmpty())item{Text(stringResource(R.string.audio_inspect_no_service))}
      items(info.services){service->
       Column{
        Text(service.component.flattenToShortString(),style=MaterialTheme.typography.bodySmall)
        Text(service.action,style=MaterialTheme.typography.labelSmall)
        Text(stringResource(R.string.audio_inspect_service_flags,service.exported.toString(),service.enabled.toString(),service.permission?:"—",service.permitted.toString()),style=MaterialTheme.typography.labelSmall)
       }
      }
      item{
       Text(stringResource(if(current?.connected==true)R.string.audio_session_connected else R.string.audio_inspect_not_connected))
       current?.serviceComponent?.let{Text(it,style=MaterialTheme.typography.labelSmall)}
        current?.connectionDiagnostic?.let{Text(stringResource(R.string.audio_inspect_connection_diagnostic,it),style=MaterialTheme.typography.labelSmall)}
        current?.navigationDiagnostic?.let{Text(it,style=MaterialTheme.typography.labelSmall)}
       if(current?.verified==true&&current.connected){
        val commands=listOfNotNull(
         if(current.canPlay)stringResource(R.string.play) else null,
         if(current.canPause)stringResource(R.string.pause) else null,
         if(current.canPrevious)stringResource(R.string.previous) else null,
         if(current.canNext)stringResource(R.string.next) else null,
         if(current.canStop)stringResource(R.string.stop) else null)
        Text(commands.joinToString(", ").ifEmpty{stringResource(R.string.audio_inspect_no_commands)})
       }
      }
     }
    },confirmButton={TextButton(onClick={mediaInspection=null;publicPicker=true}){Text(stringResource(R.string.gt_done))}})
   }
   fmConfirm?.let{app->
    val signer=remember(app.pkg,updateInventoryRevision){installedSigner(this@MainActivity,app.pkg)}
    AlertDialog(onDismissRequest={fmConfirm=null;fmPicker=true},title={Text(app.label)},text={
     Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text(stringResource(R.string.fm_confirm_physical))
      Text(app.pkg,style=MaterialTheme.typography.bodySmall)
      if(signer==null)Text(stringResource(R.string.gt_audio_unverified),color=MaterialTheme.colorScheme.error)
     }
    },confirmButton={TextButton(enabled=signer!=null,onClick={
     if(signer!=null&&hasExactSigner(this@MainActivity,app.pkg,signer))setFm(app.id,signer)
     fmConfirm=null
    }){Text(stringResource(R.string.fm_confirm_action))}},dismissButton={TextButton(onClick={fmConfirm=null;fmPicker=true}){Text(stringResource(android.R.string.cancel))}})
   }

   if(widgetPicker) WidgetPicker(widgets,{widgetPicker=false},{info->widgetPicker=false;widgets.add(info)})
   if(widgetRemove) AlertDialog(onDismissRequest={widgetRemove=false},title={Text(stringResource(R.string.widget_remove))},text={Text(stringResource(R.string.widget_remove_note))},confirmButton={TextButton(onClick={widgetRemove=false;widgets.remove()}){Text(stringResource(R.string.widget_remove))}},dismissButton={TextButton(onClick={widgetRemove=false}){Text(stringResource(android.R.string.cancel))}})

   if(navigatorChooser) AlertDialog(
    onDismissRequest={navigatorChooser=false},
    title={Text(stringResource(R.string.preferred_nav))},
    text={
     val eligible=if(pendingDestination.isBlank())navApps else navApps.filter{DestinationLaunchPolicy.supports(it.pkg)}
     Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
      if(eligible.isEmpty())Text(stringResource(if(pendingDestination.isBlank())R.string.no_nav else R.string.cockpit_destination_unsupported))
      else LazyColumn(Modifier.heightIn(max=300.dp)){
       items(eligible,key={it.pkg}){app->
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable{navigatorChooser=false;startDestination(app,pendingDestination);pendingDestination=""}.padding(4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
         AppIcon(app,Modifier.size(36.dp));Text(app.label,modifier=Modifier.weight(1f))
        }
       }
      }
      if(pendingDestination.isNotBlank())Text(stringResource(R.string.cockpit_choose_compatible),style=MaterialTheme.typography.bodySmall)
      Text(stringResource(R.string.launcher_external_note),style=MaterialTheme.typography.bodySmall)
     }
    },
    confirmButton={TextButton(onClick={navigatorChooser=false;page=2}){Text(stringResource(R.string.settings))}},
    dismissButton={TextButton(onClick={navigatorChooser=false}){Text(stringResource(android.R.string.cancel))}}
   )
   if(vehicleInfo) AlertDialog(
    onDismissRequest={vehicleInfo=false},
    title={Text(stringResource(R.string.quick_vehicle))},
    text={Text(stringResource(R.string.vehicle_unconnected))},
    confirmButton={TextButton(onClick={vehicleInfo=false;page=2}){Text(stringResource(R.string.settings))}},
    dismissButton={TextButton(onClick={vehicleInfo=false}){Text(stringResource(android.R.string.cancel))}})
   if(page==0&&alertWindowFocused) DoorAjarPopup(doors)
   Surface(Modifier.fillMaxSize().semantics{testTagsAsResourceId=true},color=bg) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(if(v6Layout)listOf(bg,bg) else if(dark)listOf(Color.Black,Color(0xFF050507),Color.Black) else listOf(Color(0xFFF1F3F6),Color(0xFFE1E5EA)))).safeDrawingPadding().padding(start=if(v6Layout)safeStart.dp else 10.dp,end=10.dp)) {
     if(page==0&&!v6Layout){
      GtBrandStrip(vehicleName,showVehicleName)
      if(showRoadCredit&&showRoadLimit)Text("© OpenStreetMap contributors · ODbL",style=MaterialTheme.typography.labelMedium,color=muted)
      TripCockpitHeader(tripReading,tripSelected,{tripSelected=it},
       {if(!tripSession.reset(it))tripMessage=R.string.trip_storage_error},tripHeaderMode,
       android.os.SystemClock.elapsedRealtime(),magneticHeading,showHybrid,rotatingCompass,gpsCourse)
       if(tripSession.storageError)Text(stringResource(R.string.trip_storage_error),color=accent,style=MaterialTheme.typography.labelSmall)
     }else if(page!=3&&page!=0){
      Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(vertical=6.dp),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically){
       Text(stringResource(if(page==1)R.string.apps else R.string.settings),fontSize=25.sp,fontWeight=FontWeight.SemiBold)
      }
     }
     BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
      val landscape=LocalConfiguration.current.orientation==Configuration.ORIENTATION_LANDSCAPE
      val wide=landscape&&maxWidth>=520.dp
      val fontScale=LocalDensity.current.fontScale
      val density=LocalDensity.current.density
      key(page) { when(page) {
       0 -> {
        if(v6Layout) {
         val viewport=maxHeight
         // Use measured available height, not a model-specific screen constant.
         // Keep all action targets and the navigation preview at their existing sizes.
         val compactV6=viewport<830.dp
         val contentBudget=(viewport.value-64f-118f-30f-(if(displayMedia)136f else 0f)).coerceAtLeast(331f)
         val v6StageHeight=(contentBudget*.40f).coerceIn(156f,270f).dp
         val navigationHeight=(contentBudget-v6StageHeight.value).coerceIn(175f,410f).dp
         var premiumLimit by remember{mutableStateOf<Int?>(null)}
         var premiumLimitApproximate by remember{mutableStateOf(false)}
         HomeWithoutOverscroll {
          Column(Modifier.fillMaxSize().homeOverflowScroll(reportPortraitFit=true),verticalArrangement=Arrangement.spacedBy(if(compactV6)4.dp else 6.dp)) {
           val bluetoothStatus=rememberHeaderBluetooth()
           V6Header(headerGpsState(gpsEnabled,gpsDiagnostic),
            doors.source==DoorSource.SIMULATION,dark,now,mode==ThemeMode.AUTOMATIC,bluetoothStatus.state,bluetoothStatus.requestPermission){mode=when(mode){ThemeMode.DARK->ThemeMode.LIGHT;ThemeMode.LIGHT->ThemeMode.AUTOMATIC;ThemeMode.AUTOMATIC->ThemeMode.DARK};prefs.edit().putString("theme",mode.name).apply()}
           if(tripSession.storageError)Text(stringResource(R.string.trip_storage_error),color=accent)
           V6NavigationCard(Modifier.fillMaxWidth().height(navigationHeight),gpsCourse,dark,premiumLimit,premiumLimitApproximate){
            CockpitPlacesPanel(navigate,addressBook,recent,modifier=Modifier.fillMaxSize().testTag("v6_places"),v6Places=true,currentPosition={currentFix?.takeIf{gpsEnabled}?.let{fix->DestinationLaunchPolicy.position(fix.latitude,fix.longitude,(android.os.SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L,fix.accuracy)}})
           }
           HomeGpsPanel(gpsEnabled,setGpsEnabled,updateSolar,showSpeed,dark,
            onFixCleared={currentFix=null;courseTracker.clear();gpsCourse=null;tripSession.disconnect()},
            roadStore=roadLimitStore,roadEnabled=showRoadLimit,roadRevision=roadLimitRevision,roadDiagnostics=roadDiagnostics,
            onTripFix=tripFix,onLimitStatus={lastRoadStatus=it},sharedEnabled=roadSharedEnabled,
            onSharedSample={a,b,c,d->if(roadSharedEnabled)roadSharedStats=roadSharedStats.add(a,b,c,d)},
            onDiagnostic={gpsDiagnostic=it},onRoadLimit={limit,approximate->premiumLimit=limit;premiumLimitApproximate=approximate},customDial={speed->
             V6SpeedRpm(speed,tripReading.odoMetres,Modifier.fillMaxWidth().height(v6StageHeight))
            })
           V6TelemetryTrip(tripReading,tripSelected,{tripSelected=it}){if(!tripSession.reset(it))tripMessage=R.string.trip_storage_error}
           if(displayMedia){if(activeApp!=null)IntegratedMediaPanel(activeApp,sessions[activeApp.pkg],{launch(activeApp)},v6=true) else V6Card(Modifier.fillMaxWidth().heightIn(min=112.dp)){Box(Modifier.fillMaxWidth().height(96.dp),contentAlignment=Alignment.Center){Text("Nessuna sorgente audio",fontSize=22.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}

          }
         }
        } else {
        val hasWidget=widgets.activeId>0
        val showFavoriteStrip=false
        val widgetInfo=widgets.activeInfo
        val minimum=DashboardLayoutPolicy.providerMinimum(widgetInfo?.minHeight?:0,widgetInfo?.minResizeHeight?:0,
         (widgetInfo?.resizeMode?:0) and android.appwidget.AppWidgetProviderInfo.RESIZE_VERTICAL !=0,density)
        val widgetHeight=CockpitLayoutPolicy.widgetHeight(maxHeight.value.toInt(),if(wide)maxWidth.value*0.60f else maxWidth.value,fontScale,minimum,widgets.heightDp,displayMedia,showFavoriteStrip,wide,autoWidgetSize).dp
        val gaugeHeight=CockpitLayoutPolicy.gaugeHeight(maxHeight.value.toInt(),displayMedia,showFavoriteStrip,homeWidget,wide,fontScale,maxWidth.value).dp
        val rightPanels=displayMedia||showFavoriteStrip
        val gpsBody:@Composable (Dp?)->Unit={budget->
         HomeGpsPanel(gpsEnabled,setGpsEnabled,updateSolar,showSpeed,dark,onFixCleared={currentFix=null;courseTracker.clear();gpsCourse=null;tripSession.disconnect()},onTripFix=tripFix,gaugeHeight=gaugeHeight,roadStore=roadLimitStore,roadEnabled=showRoadLimit,roadRevision=roadLimitRevision,roadDiagnostics=roadDiagnostics,onLimitStatus={lastRoadStatus=it},shadowEnabled=roadShadowEnabled,onShadowComparison={if(roadShadowEnabled)roadShadowStats=roadShadowStats.record(it)},sharedEnabled=roadSharedEnabled,onSharedSample={a,b,c,d->if(roadSharedEnabled)roadSharedStats=roadSharedStats.add(a,b,c,d)},panelBudget=budget,onDiagnostic={gpsDiagnostic=it})
        }
        val compactSearch=CockpitLayoutPolicy.compactWideHome(maxWidth.value,maxHeight.value,fontScale,landscape)
        val odoBody:@Composable (Modifier)->Unit={modifier->
          Row(modifier.testTag("cockpit_odo").padding(horizontal=8.dp,vertical=2.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
           Text(stringResource(R.string.odo_label),fontSize=11.sp,fontWeight=FontWeight.Bold,color=muted)
           Spacer(Modifier.width(8.dp))
           Text(tripReading.odoMetres?.let{stringResource(R.string.odo_estimate,(it/1000).toLong())}?:stringResource(R.string.odo_unset),fontSize=15.sp,fontWeight=FontWeight.Bold,maxLines=1)
          }
        }
        val placesBody:@Composable (Modifier)->Unit={modifier->
         CockpitPlacesPanel(navigate,addressBook,recent,
          currentPosition={currentFix?.takeIf{gpsEnabled && androidx.core.content.ContextCompat.checkSelfPermission(this@MainActivity,android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED}?.let{fix->DestinationLaunchPolicy.position(fix.latitude,fix.longitude,(android.os.SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L,fix.accuracy)}},modifier=modifier)
        }
        val navigationBody:@Composable ()->Unit={
         val selected=navApps.firstOrNull{it.pkg==quickNavigator}
         GtNavigateShell{
          val chevronColor=MaterialTheme.colorScheme.onSurface
          Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("navigate_action").clickable(role=Role.Button,onClick={navigate("")}).padding(horizontal=4.dp,vertical=4.dp),
           verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
           Box(Modifier.size(32.dp),contentAlignment=Alignment.Center){
            if(selected!=null)AppIcon(selected,Modifier.size(28.dp))
            else Icon(painterResource(R.drawable.ic_quick_navigation),contentDescription=null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(28.dp))
           }
           Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            Text(stringResource(R.string.quick_navigation),fontSize=25.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,maxLines=1)
            Text(selected?.label?:stringResource(R.string.launcher_ask_navigator),style=MaterialTheme.typography.bodySmall,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
           }
           Box(Modifier.size(32.dp),contentAlignment=Alignment.Center){
            Canvas(Modifier.size(18.dp)){
             val c=size.height*.5f
             val x=size.width*.35f
             drawLine(chevronColor,androidx.compose.ui.geometry.Offset(x,c-size.height*.28f),androidx.compose.ui.geometry.Offset(size.width*.72f,c),2.dp.toPx(),androidx.compose.ui.graphics.StrokeCap.Round)
             drawLine(chevronColor,androidx.compose.ui.geometry.Offset(size.width*.72f,c),androidx.compose.ui.geometry.Offset(x,c+size.height*.28f),2.dp.toPx(),androidx.compose.ui.graphics.StrokeCap.Round)
            }
           }
          }
         }
        }
        val searchBody:@Composable ()->Unit={
         // ODO is always directly below the dial, never beside the shortcuts.
         odoBody(Modifier.fillMaxWidth())
         if(compactSearch)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
          Box(Modifier.weight(.62f)){navigationBody()}
          placesBody(Modifier.weight(.38f))
         }else{navigationBody();placesBody(Modifier.fillMaxWidth())}
        }
        val mapBody:@Composable ()->Unit={
         FiestaPanel(corner=18.dp){
          if(hasWidget)HomeWidgetPanel(widgets,{page=2},widgetHeight)
          else Column(Modifier.fillMaxWidth().heightIn(min=widgetHeight).padding(12.dp),
           horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
           Icon(painterResource(R.drawable.ic_quick_navigation),contentDescription=null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(40.dp))
           Spacer(Modifier.height(8.dp));Text(stringResource(R.string.cockpit_widget_empty),textAlign=TextAlign.Center,style=MaterialTheme.typography.bodyMedium)
           TextButton(onClick={widgets.refresh();widgetPicker=true}){Text(stringResource(R.string.widget_add))}
          }
         }
        }
        val mediaBody:@Composable ()->Unit={activeApp?.let{app->IntegratedMediaPanel(app,sessions[app.pkg],{launch(app)})}}
        val favoritesBody:@Composable ()->Unit={HomeFavoriteStrip(favoriteApps,suggestedApps,onAll={favoriteOnly=false;page=1},onAdd={toggleFavorite(it)},onDismissSuggestion={app->excludedSuggestions=excludedSuggestions+app.id;prefs.edit().putStringSet("gt_suggested_excluded",excludedSuggestions).apply()})}
        // Keep the search composable in the same slot when IME changes available height.
        // Measure portrait controls first; retain scroll only when minimum readable sizes cannot fit.
        HomeWithoutOverscroll {
         if(wide&&rightPanels)Row(Modifier.fillMaxSize().padding(bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
          Column(Modifier.weight(1.6f).fillMaxHeight().homeOverflowScroll(),verticalArrangement=Arrangement.spacedBy(6.dp)){
           gpsBody(null);searchBody();if(homeWidget)mapBody()
          }
          if(displayMedia||showFavoriteStrip)Column(Modifier.weight(1f).fillMaxHeight().homeOverflowScroll(),verticalArrangement=Arrangement.spacedBy(6.dp)){
           if(displayMedia)mediaBody()
           if(showFavoriteStrip)favoritesBody()
          }
         }else {
          // Reserve the bottom margin inside HomePortraitBody so it can yield to measured content.
          BoxWithConstraints(Modifier.fillMaxSize()){
           val viewport=maxHeight
           Box(Modifier.fillMaxSize().homeOverflowScroll(reportPortraitFit=true)){
            HomePortraitBody(viewport,if(homeWidget)8.dp else 4.dp,gps={gpsBody(it)},decorativeBottom=if(compactSearch)2.dp else 8.dp){
             searchBody();if(homeWidget)mapBody()
             if(displayMedia)mediaBody()
             if(showFavoriteStrip)favoritesBody()
            }
           }
          }
         }
        }
        }
       }
       1 -> {
        var query by rememberSaveable { mutableStateOf("") }
        
        Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
         OutlinedTextField(query,{query=it},label={Text(stringResource(R.string.search))},singleLine=true,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth())
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          FilterChip(selected=!favoriteOnly,onClick={favoriteOnly=false},label={Text(stringResource(R.string.apps))})
          FilterChip(selected=favoriteOnly,onClick={favoriteOnly=true},label={Text(stringResource(R.string.favorites))})
         }
         val visible=apps.filter{it.label.contains(query,true) && it.id !in hidden && (!favoriteOnly || it.id in favorites)}
         LazyVerticalGrid(columns=GridCells.Adaptive(96.dp),modifier=Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=8.dp)) {
          items(visible,key={it.id}) { app ->
           AppTile(app,app.id in favorites,{launch(app)},{toggleFavorite(app)},{toggleHidden(app)})
          }
         }
        }
       }
       3 -> AudioCenter(
        activeApp=activeApp,session=activeApp?.let{sessions[it.pkg]},otherAudible=otherAudible.map{it.label},
        externalApps=externalAudioApps,activeId=activeId,multimediaCount=multimediaApps.size,
        onUsb={resolveRole(EcosystemRole.FILES)?.let{launch(it)}?:run{audioLocal=R.string.audio_usb}},onInternal={resolveRole(EcosystemRole.LOCAL_MUSIC)?.let{launch(it)}?:run{audioLocal=R.string.audio_internal}},
        onVideo={mediaVideo=true},onMultimedia={mediaApps=true},onExternal={audioApps=true},
        onManage={audioManage=true},onOpen={activeApp?.let{launch(it)}},
        appIcon={app,modifier->AppIcon(app,modifier)}
       )
       2 -> LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(top=8.dp,bottom=12.dp)) {
        item { Text(stringResource(R.string.theme),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(vertical=8.dp)) }
        items(ThemeMode.entries.toList()) { option ->
         Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(12.dp)) {
          Row(Modifier.fillMaxWidth().clickable { mode=option; prefs.edit().putString("theme",mode.name).apply() }.padding(4.dp),verticalAlignment=Alignment.CenterVertically) {
           RadioButton(selected=mode==option,onClick=null)
           Text(stringResource(when(option){ThemeMode.AUTOMATIC->R.string.automatic;ThemeMode.LIGHT->R.string.light;ThemeMode.DARK->R.string.dark}))
          }
         }
        }
        if(mode==ThemeMode.AUTOMATIC) item {
         val solar=validSolar
         Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
          Text(stringResource(if(solar!=null)R.string.solar_active else R.string.solar_fallback),color=muted,style=MaterialTheme.typography.bodySmall)
          if(solar!=null) {
           val fmt=DateTimeFormatter.ofPattern("HH:mm")
           val rise=solar.sunrise?.atZone(solar.zone)?.format(fmt) ?: "—"
           val set=solar.sunset?.atZone(solar.zone)?.format(fmt) ?: "—"
           Text(stringResource(R.string.solar_times,rise,set),color=ink,style=MaterialTheme.typography.bodyMedium)
           if(solar.transitions.isEmpty())Text(stringResource(if(solar.startsLight)R.string.solar_polar_day else R.string.solar_polar_night),color=muted,style=MaterialTheme.typography.bodySmall)
          }
         }
        }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.gt_vehicle_settings) }
        item {
         OutlinedTextField(vehicleName,{vehicleName=GtDialPolicy.vehicleLabel(it);prefs.edit().putString("gt_vehicle_name",vehicleName).apply()},label={Text(stringResource(R.string.gt_vehicle_name))},singleLine=true,modifier=Modifier.fillMaxWidth())
        }
        item { DashboardToggle(R.string.gt_vehicle_visible,showVehicleName){showVehicleName=it;prefs.edit().putBoolean("gt_vehicle_visible",it).apply()} }
        item { DashboardToggle(R.string.gt_hybrid_visible,showHybrid){showHybrid=it;prefs.edit().putBoolean("gt_hybrid_visible",it).apply()} }
        item { Text(stringResource(R.string.gt_obd_not_integrated_note),color=muted,style=MaterialTheme.typography.bodySmall) }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.dashboard_layout_title) }
         item {
          Text("Safe-zone sinistra: "+safeStart+" dp")
          Slider(value=safeStart.toFloat(),onValueChange={safeStart=it.toInt().coerceIn(0,72)},onValueChangeFinished={prefs.edit().putInt("v6_safe_start",safeStart).apply()},valueRange=0f..72f,steps=71)
          Text("Simulatore portiere — solo test a veicolo fermo",fontWeight=FontWeight.Bold)
         }
         item(key="v6_door_simulation"){
          val checked=doors.source==DoorSource.SIMULATION
          Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("v6_door_simulation")
           .toggleable(value=checked,role=Role.Switch,onValueChange={if(it)doorProvider.enableSimulation()else doorProvider.disableSimulation();doors=doorProvider.read(android.os.SystemClock.elapsedRealtime())}),
           verticalAlignment=Alignment.CenterVertically){
           Text("Modalità simulazione",Modifier.weight(1f))
           Switch(checked=checked,onCheckedChange=null)
          }
         }
         if(doors.source==DoorSource.SIMULATION)items(premiumDoors,key={"v6_door_"+it.name}){door->
          val checked=door in doors.opened
          Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("v6_door_"+door.name)
           .toggleable(value=checked,role=Role.Switch,onValueChange={doorProvider.setOpen(door,it);doors=doorProvider.read(android.os.SystemClock.elapsedRealtime())}),
           verticalAlignment=Alignment.CenterVertically){
           Text(door.label,Modifier.weight(1f))
           Switch(checked=checked,onCheckedChange=null)
          }
         }
        item { Text(stringResource(R.string.dashboard_layout_description),color=muted,style=MaterialTheme.typography.bodySmall) }
        item { DashboardToggle(R.string.dashboard_media,homeMedia){homeMedia=it;prefs.edit().putBoolean("dashboard_media",it).apply()} }
        item { DashboardToggle(R.string.dashboard_actions,homeActions){homeActions=it;prefs.edit().putBoolean("dashboard_actions",it).apply()} }
        item { CockpitPlacesPanel(navigate,addressBook,recent,savedDestinationsOnly=true,
          currentPosition={currentFix?.takeIf{gpsEnabled && androidx.core.content.ContextCompat.checkSelfPermission(this@MainActivity,android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED}?.let{fix->DestinationLaunchPolicy.position(fix.latitude,fix.longitude,(android.os.SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L,fix.accuracy)}}) }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.trip_header_title) }
        item { Text(stringResource(R.string.trip_privacy),color=muted,style=MaterialTheme.typography.bodySmall) }

         item {
          Text(stringResource(R.string.odo_explanation),color=muted,style=MaterialTheme.typography.bodySmall)
          OutlinedButton(onClick={odoDraft=tripReading.odoMetres?.let{(it/1000).toLong().toString()}.orEmpty();odoEdit=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(stringResource(R.string.odo_calibrate))}
         }
         item {
          OutlinedButton(enabled=tripSession.exportRecord()!=null,onClick={backupTrip.launch("DriveHome-Trip-backup.txt")},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(stringResource(R.string.trip_backup))}
          OutlinedButton(onClick={importTrip.launch(arrayOf("text/plain","application/octet-stream"))},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(stringResource(R.string.trip_restore))}
          tripMessage?.let{Text(stringResource(it),color=muted,style=MaterialTheme.typography.bodySmall)}
         }
        item { NavigatorChoice(stringResource(R.string.trip_header_both),tripHeaderMode==0){setTripMode(0)} }
        item { NavigatorChoice(stringResource(R.string.trip_header_trip),tripHeaderMode==1){setTripMode(1)} }
        item { NavigatorChoice(stringResource(R.string.trip_header_compass),tripHeaderMode==2){setTripMode(2)} }
        item { DashboardToggle(R.string.compass_rotating_dial,rotatingCompass){rotatingCompass=it;prefs.edit().putBoolean("compass_rotating_dial",it).apply()} }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.gt_audio_manage) }
        item { OutlinedButton(onClick=openAudio,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.gt_media_label))} }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.widget_title) }
        item { DashboardToggle(R.string.gt_widget_visible,homeWidget){homeWidget=it;prefs.edit().putBoolean("dashboard_widget_visible",it).apply()} }
        item { WidgetSettings(widgets,{widgets.refresh();widgetPicker=true},{widgetRemove=true},autoWidgetSize){autoWidgetSize=it;prefs.edit().putBoolean("widget_auto_size",it).apply()} }
        item { HorizontalDivider() }
        item { SectionTitle(R.string.quick_nav_settings) }
        item { Text(stringResource(R.string.quick_nav_explanation),color=muted,style=MaterialTheme.typography.bodySmall) }
        item { NavigatorChoice(stringResource(R.string.launcher_ask_navigator),quickNavigator=="drivehome"){quickNavigator="drivehome";prefs.edit().putString("quick_navigator",quickNavigator).apply()} }
        items(navApps,key={"quick-"+it.pkg}) { app ->
         NavigatorChoice(app.label,quickNavigator==app.pkg){quickNavigator=app.pkg;prefs.edit().putString("quick_navigator",quickNavigator).apply()}
        }
        if(quickNavigator!="drivehome" && navApps.none{it.pkg==quickNavigator}) item { Text(stringResource(R.string.quick_nav_missing),color=accent) }
        item { TextButton(onClick=quickVehicle){Text(stringResource(R.string.quick_vehicle))} }
        item { SectionTitle(R.string.home_instruments) }
        item { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.show_speed),modifier=Modifier.weight(1f));Switch(checked=showSpeed,onCheckedChange={showSpeed=it;prefs.edit().putBoolean("home_speed",it).apply()})} }
        item { Text(stringResource(R.string.instrument_disclosure),color=muted,style=MaterialTheme.typography.bodySmall) }
        item { SectionTitle(R.string.road_limit_title) }
        item { RoadLimitSettings(roadLimitStore,showRoadLimit,{showRoadLimit=it;prefs.edit().putBoolean("road_limit_enabled",it).apply()},{roadLimitRevision++},roadDiagnostics,{roadDiagnostics=it;if(!it)lastRoadStatus=null;prefs.edit().putBoolean("road_limit_diagnostics",it).apply()}) }
        if(roadDiagnostics)item{val label=lastRoadStatus?.let{stringResource(it.label())}?:"non disponibile";Text("Ultima diagnostica cockpit: "+label,style=MaterialTheme.typography.bodySmall,color=muted)}
        item {
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
          Text(stringResource(R.string.road_shadow_enable),Modifier.weight(1f))
          Switch(roadShadowEnabled,{roadShadowEnabled=it;roadShadowStats=RoadShadowStats()})
         }
         Text(stringResource(R.string.road_shadow_disclosure),color=muted,style=MaterialTheme.typography.bodySmall)
         if(roadShadowEnabled){
          Text(stringResource(R.string.road_shadow_samples,roadShadowStats.samples,roadShadowStats.agree,roadShadowStats.differ),style=MaterialTheme.typography.bodySmall)
          Text(stringResource(R.string.road_shadow_availability,roadShadowStats.roadOnly,roadShadowStats.legacyOnly,roadShadowStats.neither,roadShadowStats.errors),style=MaterialTheme.typography.bodySmall)
         }
        }
        item {
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Limiti centralizzati DriveRoad",Modifier.weight(1f));Switch(roadSharedEnabled,{roadSharedEnabled=it;prefs.edit().putBoolean("road_central_enabled",it).apply();roadSharedStats=com.archimede.roadshared.SharedRoadStats()})}
          Text("Fonte unica: archivio attivo e servizio limiti in DriveRoad. Se disattivi questa opzione torni agli archivi locali; con dati incerti non viene mostrato un limite.",color=muted,style=MaterialTheme.typography.bodySmall)
         if(roadSharedEnabled){
          Text(roadSharedStats.summary(),style=MaterialTheme.typography.bodySmall)
          Text("Contatori di trasporto; nessun confronto RD5 locale in modalità centralizzata.",color=muted,style=MaterialTheme.typography.bodySmall)
         }
          OutlinedButton(enabled=!roadConnectionBusy,onClick={tripScope.launch{
           roadConnectionBusy=true
           try{roadConnectionStatus=com.archimede.roadshared.RoadConnectionDiagnostics.run(this@MainActivity,points=false)}finally{roadConnectionBusy=false}
          }},modifier=Modifier.fillMaxWidth().heightIn(min=56.dp)){Text(if(roadConnectionBusy)"Verifica in corso…" else "Verifica comunicazione DriveRoad")}
          roadConnectionStatus.forEach{Text(it,style=MaterialTheme.typography.bodyMedium)}
        }
        item { SectionTitle(R.string.hidden_apps) }
        val hiddenApps=apps.filter{it.id in hidden}
        if(hiddenApps.isEmpty()) item { Text(stringResource(R.string.no_hidden_apps),color=muted) }
        items(hiddenApps,key={"hidden-"+it.id}) { app ->
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          AppIcon(app,Modifier.size(36.dp));Text(app.label,modifier=Modifier.weight(1f))
          TextButton(onClick={toggleHidden(app)}){Text(stringResource(R.string.unhide_app))}
         }
        }
        item { Text("Collegamenti Archimede",fontWeight=FontWeight.Bold) }
        items(EcosystemRole.entries.toList(), key={"ecosystem-"+it.name}){role->
         val target=resolveRole(role)
         Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
          Column(Modifier.weight(1f)){Text(role.label);Text(target?.label?:"Non configurato",color=muted)}
          TextButton(onClick={rolePicker=role}){Text("Scegli")}
          if(target!=null&&role!=EcosystemRole.VIDEO)TextButton(onClick={launch(target)}){Text("Apri")}
         }
        }
        item { Text("Collegamenti espliciti a app installate; nessun controllo remoto. Video non avviabile dal cockpit.",color=muted,style=MaterialTheme.typography.bodySmall) }
        item { SectionTitle(R.string.gps_provider) }
        item { Text(stringResource(R.string.gps_satellite_only),fontWeight=FontWeight.Bold) }
        item { Text(stringResource(R.string.gps_privacy),color=muted,style=MaterialTheme.typography.bodySmall) }
        item { DashboardToggle(R.string.cockpit_gps_setting,gpsEnabled){if(it)enableGps()else setGpsEnabled(false)} }
        item {
         val observation=gpsDiagnostic
         val detail=when{
          !gpsEnabled->stringResource(R.string.gps_off)
          observation==null->stringResource(R.string.gps_diag_none)
          observation.accuracyMetres!=null->stringResource(if(observation.cached)R.string.gps_cached_accuracy else R.string.gps_accuracy,observation.accuracyMetres)
          else->stringResource(observation.status)
         }
         Text(stringResource(R.string.gps_diag_last),style=MaterialTheme.typography.labelMedium,color=muted)
         Text(detail,style=MaterialTheme.typography.bodyMedium,color=ink)
        }
        item { SectionTitle(R.string.launcher_legacy_title) }
        item { Text(stringResource(R.string.launcher_legacy_note),color=muted,style=MaterialTheme.typography.bodySmall) }
        item {
         Text("Aggiornamenti",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold)
         Text("Apri le pagine ufficiali nel browser per controllare e scaricare i pacchetti. Connessione necessaria; può essere richiesto l'accesso a GitHub. Nessun download automatico da DriveHome.",color=muted,style=MaterialTheme.typography.bodySmall)
        }
        items(DriveUpdateInventory.apps,key={"update-"+it.name}){entry->
         val installed=remember(updateInventoryRevision,entry){DriveUpdateInventory.installedVersion(packageManager,entry)}
          val verified=remember(updateInventoryRevision,entry,installed){entry.signer?.let{pin->entry.packageName?.let{hasExactSigner(this@MainActivity,it,pin)}}==true}
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
          Column(Modifier.weight(1f)){
           Text(entry.name,style=MaterialTheme.typography.titleMedium)
           Text(installed?.let{"Installata: "+it+(if(verified)" · Firma verificata" else if(entry.signer==null)" · Pin non disponibile" else " · Firma non verificata")}?:"Non rilevata",style=MaterialTheme.typography.bodySmall,color=if(installed!=null&&!verified)MaterialTheme.colorScheme.error else muted)
          }
          TextButton(onClick={open(Intent(Intent.ACTION_VIEW,Uri.parse(entry.releaseUrl)))}){Text("Release")}
         }
        }
        item { OutlinedButton(onClick={open(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Archimede-Automotive/DriveHome/blob/main/docs/fonti-cartografiche-offline.md")))},modifier=Modifier.fillMaxWidth()){Text("Mappe offline · Guida aggiornamenti")} }
        item { SectionTitle(R.string.system) }
        item { OutlinedButton(onClick={open(Intent(Settings.ACTION_HOME_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.default_home))} }
        item { OutlinedButton(onClick={open(Intent(Settings.ACTION_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.android_settings))} }
        item { Text("DriveHome "+BuildConfig.VERSION_NAME,color=muted,style=MaterialTheme.typography.labelLarge) }
       }
      }
     }
     }
     CockpitDock(page,{if(it==1)favoriteOnly=false;page=it},if(homeActions)openAudio else null,if(homeActions)quickPhone else null,musicLabel=R.string.gt_media_label,v6=v6Layout)

      if(odoEdit)AlertDialog(onDismissRequest={odoEdit=false},title={Text(stringResource(R.string.odo_calibrate))},
       text={Column{
        Text(stringResource(R.string.odo_explanation))
        OutlinedTextField(odoDraft,{odoDraft=it.filter{ch->ch in '0'..'9'}.take(7)},singleLine=true,label={Text(stringResource(R.string.odo_label))},keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
       }},
       confirmButton={TextButton(enabled=odoDraft.toLongOrNull()?.let{it in 0L..2_000_000L}==true,onClick={
        if(!tripSession.calibrate(odoDraft.toLong()))tripMessage=R.string.trip_storage_error
        odoEdit=false
       }){Text(stringResource(R.string.done))}},
       dismissButton={TextButton(onClick={odoEdit=false}){Text(stringResource(android.R.string.cancel))}})
      restoreTrip?.let{restored->
       AlertDialog(onDismissRequest={restoreTrip=null},title={Text(stringResource(R.string.trip_restore))},
        text={Text(stringResource(R.string.trip_restore_confirm))},
        confirmButton={TextButton(onClick={tripMessage=if(tripSession.restore(restored))R.string.trip_backup_restored else R.string.trip_storage_error;restoreTrip=null}){Text(stringResource(R.string.trip_restore))}},
        dismissButton={TextButton(onClick={restoreTrip=null}){Text(stringResource(android.R.string.cancel))}})
      }
    }
   }
  }
 }
 @Composable private fun SectionTitle(id:Int) { Text(stringResource(id),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=6.dp)) }
 @Composable private fun NavigatorChoice(label:String,selected:Boolean,onClick:()->Unit) {
  Row(Modifier.fillMaxWidth().selectable(selected=selected,role=Role.RadioButton,onClick=onClick).heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
   RadioButton(selected=selected,onClick=null); Spacer(Modifier.width(8.dp)); Text(label)
  }
 }
 @Composable private fun DatePanel(now:LocalDateTime) {
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(now.format(DateTimeFormatter.ofPattern("HH:mm")),fontSize=32.sp,fontWeight=FontWeight.Light); Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.weight(1f)) }
 }
 @Composable private fun AppIcon(app:LaunchApp,modifier:Modifier=Modifier) {
  val icon=remember(app.component) { runCatching {
   val d=packageManager.getActivityIcon(app.component)
   val bitmap=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
   d.setBounds(0,0,96,96);d.draw(android.graphics.Canvas(bitmap));bitmap.asImageBitmap()
  }.getOrNull() }
  if(icon!=null) Image(icon,contentDescription=null,modifier=modifier)
  else Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer,RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){Text(app.label.take(1))}
 }
 @OptIn(ExperimentalFoundationApi::class)
 @Composable private fun AppTile(app:LaunchApp,favorite:Boolean,onLaunch:()->Unit,onFavorite:()->Unit,onHide:()->Unit) {
  val favoriteLabel=stringResource(if(favorite) R.string.remove_favorite else R.string.add_favorite)
  var menu by remember { mutableStateOf(false) }
  Box(Modifier.fillMaxWidth().padding(3.dp)) {
   Column(Modifier.fillMaxWidth().height(100.dp).combinedClickable(onClick=onLaunch,onLongClick={menu=true},onLongClickLabel=stringResource(R.string.app_actions)).padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
    Box {
     AppIcon(app,Modifier.size(48.dp))
     if(favorite) Text("★",color=MaterialTheme.colorScheme.primary,fontSize=15.sp,modifier=Modifier.align(Alignment.TopEnd))
    }
    Spacer(Modifier.height(6.dp))
    Text(app.label,maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelMedium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
   }
   DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
    DropdownMenuItem(text={Text(favoriteLabel)},onClick={menu=false;onFavorite()})
    DropdownMenuItem(text={Text(stringResource(R.string.hide_app))},onClick={menu=false;onHide()})
   }
  }
 }
 @Composable private fun DashboardToggle(label:Int,checked:Boolean,onChange:(Boolean)->Unit){
  Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   Text(stringResource(label),modifier=Modifier.weight(1f))
   Switch(checked=checked,onCheckedChange=onChange)
  }
 }
 @OptIn(ExperimentalFoundationApi::class)
 @Composable private fun HomeFavoriteStrip(favorites:List<LaunchApp>,suggestions:List<LaunchApp>,onAll:()->Unit,onAdd:(LaunchApp)->Unit,onDismissSuggestion:(LaunchApp)->Unit,v6:Boolean=false){
  val scheme=MaterialTheme.colorScheme
  val slots=HomeFavoritesPolicy.slots(favorites,suggestions)
  Column(Modifier.fillMaxWidth().testTag("favorite_strip"),verticalArrangement=Arrangement.spacedBy(3.dp)){
   if(!v6){
   HorizontalDivider(color=scheme.primary.copy(alpha=.55f))
   Row(Modifier.fillMaxWidth().padding(horizontal=3.dp,vertical=2.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
    GtSlashMark(Modifier.size(30.dp,15.dp))
    Text(stringResource(R.string.favorites),fontSize=15.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black)
   }
   }
   BoxWithConstraints(Modifier.fillMaxWidth()){
    val expanded=maxWidth>=600.dp && LocalDensity.current.fontScale<=1.15f
    val columns=if(maxWidth>=260.dp&&LocalDensity.current.fontScale<=1.3f)HomeFavoritesPolicy.LIMIT else 3
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
     slots.chunked(columns).forEachIndexed{row,group->
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
       group.forEachIndexed{col,app->
        val index=row*columns+col
        val suggested=app!=null&&app in suggestions
        var menu by remember{mutableStateOf(false)}
        FiestaPanel(Modifier.weight(1f),corner=11.dp){
         Column(Modifier.fillMaxWidth().heightIn(min=if(v6)76.dp else 64.dp).testTag("favorite_slot_$index")
          .combinedClickable(onClick={if(app!=null)launch(app)else onAll()},onLongClick=if(app!=null)({menu=true})else null,onLongClickLabel=if(app!=null)stringResource(R.string.app_actions)else null).padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
          if(app!=null){
           val v6Icon=if(v6)when(app.pkg){"com.archimede.drivenav"->R.drawable.ic_quick_navigation;"com.archimede.drivewave"->R.drawable.ic_v6_wave;"com.archimede.drivemusic"->R.drawable.ic_quick_music;"com.nwd.android.radio"->R.drawable.ic_audio_fm;else->null}else null
           if(v6Icon!=null)Icon(painterResource(v6Icon),contentDescription=null,tint=scheme.primary,modifier=Modifier.size(38.dp)) else AppIcon(app,Modifier.size(if(expanded||v6)38.dp else 30.dp))
           Spacer(Modifier.height(3.dp))
           Text(app.label,fontSize=if(expanded||v6)14.sp else 10.sp,lineHeight=if(expanded||v6)16.sp else 12.sp,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center)
          }else{
           Text("+",fontSize=25.sp,color=scheme.onSurfaceVariant)
           Text(stringResource(R.string.home_favorite_empty),fontSize=10.sp,maxLines=1,color=scheme.onSurfaceVariant)
          }
         }
         if(app!=null)DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
          DropdownMenuItem(text={Text(stringResource(if(suggested)R.string.add_favorite else R.string.remove_favorite))},onClick={menu=false;onAdd(app)})
          if(suggested)DropdownMenuItem(text={Text(stringResource(R.string.gt_dismiss_suggestion))},onClick={menu=false;onDismissSuggestion(app)})
         }
        }
       }
       repeat(columns-group.size){Spacer(Modifier.weight(1f))}
      }
     }
    }
   }
  }
 }
 @Composable private fun QuickActions(music:()->Unit,phone:()->Unit,vehicle:()->Unit) {
  val actions=listOf(
   Triple(R.drawable.ic_quick_music,R.string.quick_music,music),
   Triple(R.drawable.ic_quick_phone,R.string.quick_phone,phone),
   Triple(R.drawable.ic_quick_vehicle,R.string.quick_vehicle,vehicle)
  )
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
   actions.forEach { action ->
    FiestaPanel(Modifier.weight(1f).heightIn(min=48.dp),corner=14.dp){
     Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable(onClick=action.third).padding(horizontal=4.dp),
      verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
      Icon(painterResource(action.first),contentDescription=null,modifier=Modifier.size(22.dp),tint=MaterialTheme.colorScheme.primary)
      Spacer(Modifier.width(5.dp));Text(stringResource(action.second),fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
     }
    }
   }
  }
 }
 @Composable private fun IntegratedMediaPanel(radio:LaunchApp,session:DriveWaveSession?,onOpen:()->Unit,v6:Boolean=false) {
  val state=session?.state?:RadioState()
  val sourceName=radio.label
  val peer=AudioPeer.entries.firstOrNull{it.pkg==radio.pkg}
  Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
  FiestaPanel((if(v6)Modifier.fillMaxWidth() else Modifier.widthIn(max=520.dp).fillMaxWidth()).testTag("media_panel"),corner=12.dp,emphasized=true) {
   BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=6.dp)){
    val showStop=state.verified&&state.connected&&state.canStop
    // Four 48dp transport controls plus 8dp spacing leave at least 104dp for source info.
    val inline=maxWidth>=(if(v6){if(showStop) 488.dp else 420.dp}else if(showStop) 304.dp else 280.dp)&&LocalDensity.current.fontScale<=1.15f
    val ready=state.verified&&state.connected
    val openEmpty=ready&&state.title.isNullOrBlank()&&!state.canPlay&&!state.canPause
    val openLabel=stringResource(R.string.open_external_app)
    val status=when{
     peer==null&&!ready->stringResource(R.string.gt_audio_external)
     !state.verified->stringResource(R.string.gt_audio_unverified)
     !state.connected->stringResource(R.string.gt_audio_connect)
     else->null
    }
    val info:@Composable (Modifier)->Unit={mod->
     // Open an empty connected source from its existing information tile, not a second row.
     Row(mod.heightIn(min=48.dp).then(if(openEmpty)Modifier.clickable(role=Role.Button,onClickLabel=openLabel,onClick=onOpen)else Modifier),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      val artwork=state.artwork
      if(artwork!=null&&ready)Image(artwork.asImageBitmap(),contentDescription=null,modifier=Modifier.size(if(v6)78.dp else 40.dp))
      else AppIcon(radio,Modifier.size(if(v6)78.dp else 40.dp))
      Column(Modifier.weight(1f)){
       Text(sourceName,fontSize=if(v6)23.sp else 14.sp,fontStyle=if(v6)FontStyle.Normal else FontStyle.Italic,fontWeight=FontWeight.Black,color=MaterialTheme.colorScheme.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis)
       if(ready)Text(state.title?:stringResource(if(peer==AudioPeer.WAVE)R.string.no_station else R.string.gt_no_track),style=if(v6)MaterialTheme.typography.headlineSmall.copy(fontWeight=FontWeight.Bold) else MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
       val secondary=if(openEmpty)state.subtitle?.takeIf{it.isNotBlank()}?:openLabel else if(ready)state.subtitle else status
       if(!secondary.isNullOrBlank())Text(secondary,style=if(v6)MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,maxLines=if(ready)1 else 2,overflow=TextOverflow.Ellipsis,color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
     }
    }
    val controls:@Composable ()->Unit={
     MediaButton(R.drawable.ic_v6_previous,R.string.previous,ready&&state.canPrevious,if(v6)64.dp else 48.dp){session?.previous()}
     val playLabel=stringResource(if(state.playing) R.string.pause else R.string.play)
     CockpitPlayButton(state.playing,ready&&(if(state.playing)state.canPause else state.canPlay),playLabel,if(v6)76.dp else 48.dp){session?.toggle()}
     MediaButton(R.drawable.ic_v6_next,R.string.next,ready&&state.canNext,if(v6)64.dp else 48.dp){session?.next()}
     if(showStop)MediaButton(R.drawable.ic_v6_stop,R.string.stop,true,if(v6)58.dp else 48.dp){session?.stop()}
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
     if(ready&&inline)Row(Modifier.fillMaxWidth().heightIn(min=if(v6)100.dp else 58.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
      if(v6){controls();VerticalDivider(Modifier.height(84.dp));info(Modifier.weight(1f))}else{info(Modifier.weight(1f));controls()}
     }else if(!ready&&inline&&v6){
      Row(Modifier.fillMaxWidth().heightIn(min=100.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
       controls();VerticalDivider(Modifier.height(84.dp));info(Modifier.weight(1f).clickable(role=Role.Button,onClickLabel=openLabel,onClick=onOpen))
      }
     }else if(!ready&&inline){
      Row(Modifier.fillMaxWidth().heightIn(min=if(v6)100.dp else 58.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
       info(Modifier.weight(1f))
       TextButton(onClick=onOpen,modifier=Modifier.heightIn(min=48.dp)){Text(stringResource(R.string.open_external_app),maxLines=1)}
      }
     }else {
      info(Modifier.fillMaxWidth())
      if(ready)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){controls()}
     }
     // The approved compact player has no decorative waveform.
     if(!ready&&!inline)TextButton(onClick=onOpen,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.open_external_app))}
    }
   }
  }
 }
 }
 @Composable private fun MediaButton(icon:Int,label:Int,enabled:Boolean,buttonSize:androidx.compose.ui.unit.Dp=48.dp,onClick:()->Unit) {
  val description=stringResource(label)
  IconButton(onClick=onClick,enabled=enabled,modifier=Modifier.size(buttonSize).then(if(buttonSize>48.dp)Modifier.border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(14.dp))else Modifier).semantics{contentDescription=description}) { Icon(painterResource(icon),contentDescription=null,modifier=Modifier.size(if(buttonSize>48.dp)34.dp else 24.dp)) }
 }
}
