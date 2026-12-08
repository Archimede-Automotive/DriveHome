package com.archimede.drivehome

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/** Custom Fiesta Night shell. Provider widget pixels remain unmodified. */
@Composable internal fun FiestaPanel(modifier:Modifier=Modifier,corner:Dp=16.dp,emphasized:Boolean=false,content:@Composable ColumnScope.()->Unit){
 val scheme=MaterialTheme.colorScheme
 val shape=RoundedCornerShape(corner)
 val dark=scheme.background.red<0.5f
 val colors=if(dark)if(emphasized)listOf(Color(0xFF292D35),Color(0xFF211A22),Color(0xFF181A1F))else listOf(Color(0xFF292D35),Color(0xFF1B1E24))else listOf(Color.White,Color(0xFFECEFF3))
 val edge=if(emphasized)Brush.horizontalGradient(listOf(scheme.outline.copy(alpha=.45f),scheme.primary.copy(alpha=.85f)))else Brush.verticalGradient(listOf(scheme.outline.copy(alpha=.50f),scheme.outline.copy(alpha=.18f)))
 Column(modifier.fillMaxWidth().clip(shape).background(Brush.horizontalGradient(colors)).border(1.dp,edge,shape),content=content)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun CockpitPlacesPanel(onNavigate:(String)->Unit,book:CockpitAddressBook,recent:List<String>,currentPosition:()->String?){
 var places by remember(book){mutableStateOf(book.load().getOrNull())}
 var dialog by remember{mutableStateOf("")}
 var draft by remember{mutableStateOf("")}
 var nameDraft by remember{mutableStateOf("")}
 var editingFavorite by remember{mutableStateOf<String?>(null)}
 var error by remember{mutableStateOf(false)}
 var positionUnavailable by remember{mutableStateOf(false)}
 val save:(CockpitPlaces)->Boolean={next->val ok=book.save(next);if(ok)places=next;error=!ok;ok}
 val show:(String)->Unit={type->dialog=type;error=false;positionUnavailable=false;nameDraft="";editingFavorite=null;draft=when(type){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->""}}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
  val chips=listOf(Triple("home",R.string.cockpit_home,R.drawable.ic_place_home),Triple("work",R.string.cockpit_work,R.drawable.ic_place_work),Triple("favorites",R.string.cockpit_favorites,R.drawable.ic_place_star))
  chips.forEach{(kind,label,icon)->
   val editLabel=stringResource(R.string.cockpit_edit)
   FiestaPanel(Modifier.weight(1f),corner=16.dp){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).combinedClickable(onClick={
     val stored=when(kind){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->""}
     if(stored.isNotBlank())onNavigate(stored)else show(kind)
    },onLongClick=if(kind=="home"||kind=="work")({show(kind)})else null,onLongClickLabel=if(kind=="home"||kind=="work")editLabel else null).padding(horizontal=3.dp),
     verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
     Icon(painterResource(icon),contentDescription=null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(18.dp))
     Spacer(Modifier.width(3.dp));Text(stringResource(label),fontSize=11.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
   }
  }
 }
 if(dialog.isNotEmpty()){
  val type=dialog
  val isAddress=type=="home"||type=="work"
  val title=when(type){"home"->R.string.cockpit_home;"work"->R.string.cockpit_work;"recent"->R.string.cockpit_recent;else->R.string.cockpit_favorites}
  AlertDialog(onDismissRequest={dialog=""},title={Text(stringResource(title))},text={
   Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
    if(type=="recent"){
     Text(stringResource(R.string.cockpit_recent_note),style=MaterialTheme.typography.bodySmall)
     if(recent.isEmpty())Text(stringResource(R.string.cockpit_no_addresses))
     recent.forEach{address->Text(address,Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{dialog="";onNavigate(address)}.padding(8.dp))}
    }else if(places==null){Text(stringResource(R.string.cockpit_book_error))}
    else if(isAddress){
     Text(stringResource(R.string.cockpit_saved_note),style=MaterialTheme.typography.bodySmall)
     OutlinedTextField(draft,{draft=DestinationLaunchPolicy.cleanInput(it)},singleLine=true,label={Text(stringResource(R.string.cockpit_address))},modifier=Modifier.fillMaxWidth())
     TextButton(onClick={val old=places?:return@TextButton;if(save(if(type=="home")old.copy(home="")else old.copy(work="")))dialog=""}){Text(stringResource(R.string.cockpit_remove))}
    }else{
     Text(stringResource(R.string.cockpit_saved_note),style=MaterialTheme.typography.bodySmall)
     places?.favorites.orEmpty().forEachIndexed{index,address->Row(verticalAlignment=Alignment.CenterVertically){
      Column(Modifier.weight(1f).heightIn(min=48.dp).clickable{dialog="";onNavigate(address)}.padding(8.dp)){
       Text(places?.names?.get(address)?:if(DestinationLaunchPolicy.coordinates(address))stringResource(R.string.gt_saved_number,index+1)else address,maxLines=2,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium)
       Text(if(DestinationLaunchPolicy.coordinates(address))stringResource(R.string.cockpit_saved_position)else address,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
      }
      TextButton(onClick={editingFavorite=address;draft=address;nameDraft=places?.names?.get(address).orEmpty();positionUnavailable=false}){Text(stringResource(R.string.cockpit_edit))}
      IconButton(onClick={val old=places?:return@IconButton;if(save(old.copy(favorites=old.favorites.filter{it!=address},names=old.names-address))&&editingFavorite==address){editingFavorite=null;draft="";nameDraft=""}}){Icon(painterResource(R.drawable.ic_search_clear),contentDescription=stringResource(R.string.cockpit_remove))}
     }}
     Text(stringResource(if(editingFavorite!=null)R.string.gt_edit_place else R.string.gt_new_place),style=MaterialTheme.typography.labelMedium)
     OutlinedTextField(nameDraft,{nameDraft=it.take(80)},singleLine=true,label={Text(stringResource(R.string.gt_place_name))},modifier=Modifier.fillMaxWidth())
     if(recent.isNotEmpty()){
      HorizontalDivider();Text(stringResource(R.string.cockpit_recent),style=MaterialTheme.typography.labelMedium)
      recent.forEach{address->Text(address,Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{dialog="";onNavigate(address)}.padding(8.dp))}
     }
     OutlinedTextField(draft,{draft=DestinationLaunchPolicy.cleanInput(it)},singleLine=true,label={Text(stringResource(R.string.cockpit_address))},modifier=Modifier.fillMaxWidth())
    }
    if(type!="recent"&&places!=null){
     OutlinedButton(onClick={val snapshot=currentPosition();if(snapshot==null)positionUnavailable=true else{draft=snapshot;positionUnavailable=false}},modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.cockpit_use_position))}
     if(positionUnavailable)Text(stringResource(R.string.cockpit_position_unavailable),style=MaterialTheme.typography.bodySmall)
     else if(DestinationLaunchPolicy.coordinates(draft))Text(stringResource(R.string.cockpit_position_confirm),style=MaterialTheme.typography.bodySmall)
    }
    if(error)Text(stringResource(R.string.cockpit_book_error),color=MaterialTheme.colorScheme.error)
   }
  },confirmButton={
   if(type!="recent"&&places!=null)TextButton(onClick={
    val old=places?:return@TextButton
    val q=DestinationLaunchPolicy.clean(draft)
    if(q.isBlank())return@TextButton
    val next=when(type){"home"->old.copy(home=q);"work"->old.copy(work=q);else->{
     if(nameDraft.isBlank())return@TextButton
     val previous=editingFavorite
     val updated=if(previous!=null)old.favorites.map{if(it==previous)q else it}.distinct()else (listOf(q)+old.favorites.filter{it!=q}).take(12)
     old.copy(favorites=updated,names=(old.names-(previous?:q))+(q to nameDraft.trim()))
    }}
    if(save(next)){dialog=""}
   },enabled=draft.isNotBlank()&&(type!="favorites"||nameDraft.isNotBlank())){Text(stringResource(R.string.cockpit_save_only))}
  },dismissButton={TextButton(onClick={dialog=""}){Text(stringResource(android.R.string.cancel))}})
 }
}

@Composable internal fun CockpitPlayButton(playing:Boolean,enabled:Boolean,label:String,onClick:()->Unit){
 val shape=RoundedCornerShape(28.dp)
 val accent=MaterialTheme.colorScheme.primary
 Box(Modifier.size(48.dp).clip(shape).background(accent.copy(alpha=if(enabled)0.12f else 0.04f))
  .border(1.dp,accent.copy(alpha=if(enabled)0.9f else 0.22f),shape).clickable(enabled=enabled,role=Role.Button,onClick=onClick).semantics{contentDescription=label},contentAlignment=Alignment.Center){
  Text(if(playing)"Ⅱ" else "▶",fontSize=22.sp,color=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f))
 }
}

@Composable internal fun CockpitDock(page:Int,onPage:(Int)->Unit,music:(()->Unit)?=null,phone:(()->Unit)?=null,musicLabel:Int=R.string.quick_music){
 val items=buildList<Triple<Int,Int,Int>>{add(Triple(0,R.string.home,R.drawable.ic_sport_home));if(music!=null)add(Triple(3,musicLabel,R.drawable.ic_quick_music));if(phone!=null)add(Triple(4,R.string.quick_phone,R.drawable.ic_quick_phone));add(Triple(1,R.string.apps,R.drawable.ic_sport_apps));add(Triple(2,R.string.settings,R.drawable.ic_map_settings))}
 val scheme=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().testTag("cockpit_dock")){
  HorizontalDivider(color=scheme.outline.copy(alpha=0.45f))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   items.forEach{(index,label,drawable)->
    val selected=index==page
    val action:()->Unit={when(index){3->music?.invoke();4->phone?.invoke();else->onPage(index)};Unit}
    Column(Modifier.weight(1f).heightIn(min=64.dp).then(if(index<=2)Modifier.selectable(selected,role=Role.Tab,onClick=action)else Modifier.clickable(role=Role.Button,onClick=action)),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
     Box(Modifier.width(40.dp).height(2.dp).background(if(selected)scheme.primary else Color.Transparent,RoundedCornerShape(2.dp)))
     Spacer(Modifier.height(7.dp))
     Icon(painterResource(drawable),contentDescription=null,modifier=Modifier.size(25.dp),tint=if(selected)scheme.primary else scheme.onSurfaceVariant)
     Spacer(Modifier.height(3.dp));Text(stringResource(label),fontSize=if(items.size>3)10.sp else 12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,color=if(selected)scheme.primary else scheme.onSurfaceVariant)
    }
   }
  }
 }
}

/** Playback activity illustration, not audio spectrum or equalizer. No audio capture. */
@Composable internal fun PlaybackPulse(audible:Boolean,modifier:Modifier=Modifier){
 val color=MaterialTheme.colorScheme.primary
 var phase by remember { mutableIntStateOf(0) }
 LaunchedEffect(audible){phase=0;if(audible)while(true){kotlinx.coroutines.delay(100);phase=(phase+1)%120}}
 Canvas(modifier){
  val n=48;val step=size.width/n
  for(i in 0 until n){
   val envelope=0.2f+0.8f*kotlin.math.sin(Math.PI*i/(n-1)).toFloat()
   val amplitude=if(audible)(.22f+.78f*kotlin.math.abs(kotlin.math.sin(i*.48+phase*.21)).toFloat())*envelope else .12f
   val half=size.height*.44f*amplitude
   val x=step*(i+.5f)
   drawLine(color.copy(alpha=if(audible).85f else .24f),Offset(x,size.height/2-half),Offset(x,size.height/2+half),strokeWidth=(step*.48f).coerceAtLeast(1f),cap=StrokeCap.Round)
  }
 }
}
