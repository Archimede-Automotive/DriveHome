package com.archimede.drivehome

import android.os.Bundle
import android.content.Intent
import android.content.ComponentName
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

data class LaunchApp(val label: String, val component: ComponentName) { val id get() = component.flattenToString() }
class MainActivity : ComponentActivity() {
 private val prefs by lazy { getSharedPreferences("drivehome", MODE_PRIVATE) }
 private var apps by mutableStateOf(emptyList<LaunchApp>())
 private var page by mutableStateOf(0)
 override fun onResume() { super.onResume(); apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).map { LaunchApp(it.loadLabel(packageManager).toString(), ComponentName(it.activityInfo.packageName,it.activityInfo.name)) }.filter { it.component.packageName != packageName }.distinctBy { it.id }.sortedBy { it.label.lowercase() } }
 override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); page = 0 }
 private fun open(intent: Intent, error: Int = R.string.not_installed) { try { startActivity(intent) } catch (_: Exception) { Toast.makeText(this,error,Toast.LENGTH_SHORT).show() } }
 private fun launch(app: LaunchApp) = open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component))
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { Dashboard() } }
 @Composable private fun Dashboard() {
 var mode by remember { mutableStateOf(runCatching { ThemeMode.valueOf(prefs.getString("theme","AUTOMATIC")!!) }.getOrDefault(ThemeMode.AUTOMATIC)) }
 var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
 var now by remember { mutableStateOf(LocalDateTime.now()) }
 LaunchedEffect(Unit) { while(true) { now=LocalDateTime.now(); delay(1000) } }
 val dark = darkAt(mode,now.hour)
 val accent = if(dark) Color(0xFFFF6473) else Color(0xFFB91C30)
 val colors = if(dark) darkColorScheme(primary=accent, background=Color(0xFF0E0E10), surface=Color(0xFF1B1C20), onSurface=Color(0xFFF1F1F4)) else lightColorScheme(primary=accent, background=Color(0xFFECEEF0),surface=Color.White,onSurface=Color(0xFF202126))
 BackHandler(page != 0) { page=0 }
 MaterialTheme(colorScheme=colors) {
 Surface(modifier=Modifier.fillMaxSize()) {
 Column(Modifier.fillMaxSize().systemBarsPadding().background(colors.background).padding(16.dp)) {
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
 Text("DriveHome",style=MaterialTheme.typography.titleLarge)
 Text(now.format(DateTimeFormatter.ofPattern("HH:mm")),style=MaterialTheme.typography.titleMedium)
 }
 Spacer(Modifier.height(12.dp))
 when(page) {
 0 -> BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
 val wide=maxWidth>maxHeight
 if(wide) Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
  NavigationPanel(Modifier.weight(1.25f).fillMaxHeight(),accent)
  LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)) { item { DatePanel(now) }; item { RadioPanel() }; item { Text(stringResource(R.string.favorites)) }; if(favorites.isEmpty()) item { Text(stringResource(R.string.empty)) }; items(apps.filter{it.id in favorites}) { app -> OutlinedButton(onClick={launch(app)},modifier=Modifier.fillMaxWidth()){Text(app.label)} } }
 } else LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
 item { DatePanel(now) }; item { NavigationPanel(Modifier.fillMaxWidth().height(220.dp),accent) }; item { RadioPanel() }; item { Text(stringResource(R.string.favorites)) }; if(favorites.isEmpty()) item { Text(stringResource(R.string.empty)) }; items(apps.filter{it.id in favorites}) { app -> OutlinedButton(onClick={launch(app)},modifier=Modifier.fillMaxWidth()){Text(app.label)} }
 }
 }
 1 -> { var query by remember { mutableStateOf("") }; OutlinedTextField(query,{query=it},label={Text(stringResource(R.string.search))},modifier=Modifier.fillMaxWidth(),singleLine=true); LazyColumn(Modifier.weight(1f)) { items(apps.filter{it.label.contains(query,true)},key={it.id}) { app -> Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { TextButton(onClick={launch(app)},modifier=Modifier.weight(1f)){Text(app.label)}; TextButton(onClick={ favorites=if(app.id in favorites) favorites-app.id else favorites+app.id; prefs.edit().putStringSet("favorites",favorites).apply() }){Text(if(app.id in favorites) "★" else "☆") } } } } }
 else -> LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
 item { Text(stringResource(R.string.theme),style=MaterialTheme.typography.titleLarge) }
 items(ThemeMode.entries.toList()) { option -> Row(verticalAlignment=Alignment.CenterVertically){ RadioButton(selected=mode==option,onClick={mode=option;prefs.edit().putString("theme",mode.name).apply()}); Text(stringResource(when(option){ThemeMode.AUTOMATIC->R.string.automatic;ThemeMode.LIGHT->R.string.light;ThemeMode.DARK->R.string.dark})) } }
 item { OutlinedButton(onClick={open(Intent(Settings.ACTION_HOME_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.default_home))} }
 item { OutlinedButton(onClick={open(Intent(Settings.ACTION_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.android_settings))} }
 item { Text("0.1.0") }
 }
 }
 NavigationBar(containerColor=colors.surface) {
 listOf(R.string.home,R.string.apps,R.string.settings).forEachIndexed { index, label -> NavigationBarItem(selected=page==index,onClick={page=index},icon={Text(listOf("⌂","▦","⚙")[index],fontSize=24.sp)},label={Text(stringResource(label))}) }
 }
 }
 }
 }
 }
 @Composable private fun DatePanel(now: LocalDateTime) { Text(now.format(DateTimeFormatter.ofPattern("HH:mm")),fontSize=38.sp); Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))) }
 @Composable private fun RadioPanel() { val radio=apps.firstOrNull{it.component.packageName=="com.archimede.drivewave"}; if(radio!=null) OutlinedButton(onClick={launch(radio)},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.radio))} }
 @Composable private fun NavigationPanel(modifier: Modifier,accent:Color) {
 Card(modifier,shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
 Box(Modifier.fillMaxSize().padding(20.dp)) {
 Canvas(Modifier.fillMaxSize()) {
 val p=Path().apply { moveTo(size.width*.1f,size.height*.8f); cubicTo(size.width*.5f,size.height*.9f,size.width*.2f,size.height*.2f,size.width*.9f,size.height*.15f) }
 drawPath(p,accent.copy(alpha=.22f),style=Stroke(width=3.dp.toPx()))
 }
 Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {
 Text("➤",color=accent,fontSize=48.sp); Text(stringResource(R.string.navigation),style=MaterialTheme.typography.headlineSmall)
 Button(onClick={open(Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q=")),R.string.no_nav)}){Text(stringResource(R.string.open_navigation))}
 }
 }
 }
 }
}
