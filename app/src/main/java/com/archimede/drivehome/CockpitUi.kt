package com.archimede.drivehome

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.font.FontStyle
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
 val face=if(dark)Brush.verticalGradient(0f to Color(0xFF202126),.13f to Color(0xFF101114),.50f to Color.Black,1f to Color(0xFF0C0D10))
  else Brush.verticalGradient(0f to Color.White,.72f to Color(0xFFF3F5F7),1f to Color(0xFFDDE1E6))
 val edge=if(emphasized&&dark)Brush.linearGradient(listOf(Color(0xFF707278),Color(0xFF4A4D52),scheme.primary,scheme.primary))
  else if(emphasized)Brush.horizontalGradient(listOf(scheme.outline.copy(alpha=.55f),scheme.primary))
  else Brush.verticalGradient(listOf(scheme.outline.copy(alpha=.8f),scheme.outline.copy(alpha=.22f)))
 val glow=if(dark&&emphasized)Modifier.drawWithContent{
  drawContent()
  val r=CornerRadius(corner.toPx(),corner.toPx())
  for(i in 3 downTo 1)drawRoundRect(scheme.primary.copy(alpha=.025f*i),cornerRadius=r,style=Stroke((i*2).dp.toPx()))
 }else Modifier
 Column(modifier.fillMaxWidth().clip(shape).background(face).then(glow).border(if(emphasized)1.4.dp else 1.dp,edge,shape),content=content)
}

/** Brand and red trim, no duplicate status-bar clock or fabricated system indicators. */
@Composable internal fun GtBrandStrip(vehicleName:String,showVehicle:Boolean){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 Box(Modifier.fillMaxWidth().heightIn(min=30.dp)){
  Canvas(Modifier.matchParentSize()){
   val y=size.height-1.dp.toPx()
   if(dark)for(i in 3 downTo 1)drawLine(scheme.primary.copy(alpha=.05f*i),Offset(0f,y),Offset(size.width,y),(i*2).dp.toPx())
   drawLine(scheme.primary,Offset(0f,y),Offset(size.width,y),1.dp.toPx())
  }
  Row(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
   GtSlashMark(Modifier.size(27.dp,16.dp))
   Spacer(Modifier.width(4.dp))
   Text("Drive",fontSize=17.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,color=scheme.onSurface)
   Text("Home",fontSize=17.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,color=scheme.primary)
   Spacer(Modifier.width(10.dp))
   if(showVehicle&&vehicleName.isNotBlank()){
    Text(vehicleName,fontSize=13.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,color=scheme.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f),textAlign=androidx.compose.ui.text.style.TextAlign.End)
    Spacer(Modifier.width(4.dp));GtSlashMark(Modifier.size(22.dp,13.dp))
   }else Spacer(Modifier.weight(1f))
  }
 }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun CockpitPlacesPanel(onNavigate:(String)->Unit,book:CockpitAddressBook,recent:List<String>,modifier:Modifier=Modifier.fillMaxWidth(),savedDestinationsOnly:Boolean=false,v6Places:Boolean=false,currentPosition:()->String?){
 var places by remember(book){mutableStateOf(book.load().getOrNull())}
 var dialog by remember{mutableStateOf("")}
 var draft by remember{mutableStateOf("")}
 var nameDraft by remember{mutableStateOf("")}
 var editingFavorite by remember{mutableStateOf<String?>(null)}
 var error by remember{mutableStateOf(false)}
 var positionUnavailable by remember{mutableStateOf(false)}
 val save:(CockpitPlaces)->Boolean={next->val ok=book.save(next);if(ok)places=next;error=!ok;ok}
 val show:(String)->Unit={type->dialog=type;error=false;positionUnavailable=false;nameDraft="";editingFavorite=null;draft=when(type){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->""}}
 val content:@Composable (Modifier)->Unit={slot->
  val chips=if(savedDestinationsOnly)listOf(Triple("favorites",R.string.cockpit_favorites,R.drawable.ic_place_star)) else listOf(Triple("home",R.string.cockpit_home,R.drawable.ic_place_home),Triple("work",R.string.cockpit_work,R.drawable.ic_place_work)) + if(v6Places)listOf(Triple("go",R.string.quick_navigation,R.drawable.ic_quick_navigation))else emptyList()
  chips.forEach{(kind,label,icon)->
   val editLabel=stringResource(R.string.cockpit_edit)
   val select:()->Unit={
    val stored=when(kind){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->""}
    if(kind=="go")onNavigate("")else if(stored.isNotBlank())onNavigate(stored)else show(kind)
   }
   val edit:(()->Unit)?=if(kind=="home"||kind=="work")({show(kind)})else null
   if(v6Places){
    val scheme=MaterialTheme.colorScheme
    Surface(slot.testTag("v6_"+kind+"_action"),shape=RoundedCornerShape(12.dp),
        color=scheme.surface.copy(alpha=.96f),contentColor=scheme.onSurface,
        border=androidx.compose.foundation.BorderStroke(1.dp,scheme.outline)){
     Column(Modifier.fillMaxSize().heightIn(min=48.dp)
         .combinedClickable(onClick=select,onLongClick=edit,onLongClickLabel=if(edit!=null)editLabel else null)
         .padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
      Icon(painterResource(icon),contentDescription=null,tint=scheme.onSurface,modifier=Modifier.size(if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=600)40.dp else 30.dp))
      Spacer(Modifier.height(3.dp))
      Text(if(kind=="go")"Vai" else stringResource(label),fontSize=if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=600)21.sp else 15.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
     }
    }
   }else{
    FiestaPanel(slot,corner=16.dp){
     Row(Modifier.fillMaxWidth().heightIn(min=48.dp)
         .combinedClickable(onClick=select,onLongClick=edit,onLongClickLabel=if(edit!=null)editLabel else null).padding(horizontal=3.dp),
         verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
      Icon(painterResource(icon),contentDescription=null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(18.dp))
      Spacer(Modifier.width(3.dp));Text(stringResource(label),fontSize=11.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
     }
    }
   }
  }
 }
 if(v6Places)Column(modifier,verticalArrangement=Arrangement.spacedBy(8.dp)){content(Modifier.weight(1f).fillMaxWidth())}
 else Row(modifier,horizontalArrangement=Arrangement.spacedBy(4.dp)){content(Modifier.weight(1f))}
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

@Composable internal fun CockpitPlayButton(playing:Boolean,enabled:Boolean,label:String,buttonSize:androidx.compose.ui.unit.Dp=48.dp,onClick:()->Unit){
 val shape=RoundedCornerShape(50)
 val accent=MaterialTheme.colorScheme.primary
 val dark=MaterialTheme.colorScheme.background.red<.5f
 val fill=if(dark&&enabled)Brush.radialGradient(listOf(Color(0xFF08090B),Color(0xFF17090D),accent.copy(alpha=.55f)))else Brush.verticalGradient(listOf(accent.copy(alpha=if(enabled).12f else .04f),Color.Transparent))
 Box(Modifier.size(buttonSize).clip(shape).background(fill)
  .border(if(enabled)2.dp else 1.dp,accent.copy(alpha=if(enabled)1f else 0.22f),shape).clickable(enabled=enabled,role=Role.Button,onClick=onClick).semantics{contentDescription=label},contentAlignment=Alignment.Center){
  val ink=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f)
  Canvas(Modifier.size(if(buttonSize>48.dp)38.dp else 24.dp)){
   val w=size.width;val h=size.height
   if(playing){
    drawRect(ink,Offset(w*.25f,h*.20f),androidx.compose.ui.geometry.Size(w*.18f,h*.60f))
    drawRect(ink,Offset(w*.57f,h*.20f),androidx.compose.ui.geometry.Size(w*.18f,h*.60f))
   }else{
    drawPath(Path().apply{moveTo(w*.34f,h*.20f);lineTo(w*.82f,h*.50f);lineTo(w*.34f,h*.80f);close()},ink)
   }
  }
 }
}

@Composable internal fun CockpitDock(page:Int,onPage:(Int)->Unit,music:(()->Unit)?=null,phone:(()->Unit)?=null,musicLabel:Int=R.string.quick_music,v6:Boolean=false){
 val items=buildList<Triple<Int,Int,Int>>{add(Triple(0,R.string.home,R.drawable.ic_sport_home));if(music!=null)add(Triple(3,musicLabel,R.drawable.ic_quick_music));if(phone!=null)add(Triple(4,R.string.quick_phone,R.drawable.ic_quick_phone));add(Triple(1,R.string.apps,R.drawable.ic_sport_apps));add(Triple(2,R.string.settings,R.drawable.ic_map_settings))}
 val scheme=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().testTag("cockpit_dock").background(if(scheme.background.red<.5f)Brush.verticalGradient(listOf(Color(0xFF17191D),Color.Black))else Brush.verticalGradient(listOf(Color(0xFFF5F6F8),Color(0xFFE0E3E7))),RoundedCornerShape(14.dp)).border(1.dp,scheme.outline.copy(alpha=.6f),RoundedCornerShape(14.dp)).padding(3.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   items.forEach{(index,label,drawable)->
    val selected=index==page
    val action:()->Unit={when(index){3->music?.invoke();4->phone?.invoke();else->onPage(index)};Unit}
    val dark=scheme.background.red<.5f
    val shape=RoundedCornerShape(10.dp)
    val highlight=if(selected&&!v6)Modifier.background(Brush.verticalGradient(if(v6)listOf(scheme.primary.copy(alpha=.22f),scheme.primary.copy(alpha=.08f)) else if(dark)listOf(Color(0xFFFF2744),Color(0xFF45000B),Color(0xFF080004),Color(0xFFBA001F))else listOf(Color(0xFFFFE6E9),Color(0xFFFFCED4))),shape).border(1.dp,scheme.primary,shape).drawWithContent{
     drawContent()
     if(dark)for(i in 3 downTo 1)drawRoundRect(scheme.primary.copy(alpha=.035f*i),cornerRadius=CornerRadius(10.dp.toPx()),style=Stroke((i*2).dp.toPx()))
    }else Modifier
    Column(Modifier.weight(1f).testTag("dock_"+index).heightIn(min=if(v6)70.dp else 64.dp).then(highlight).then(if(index<=3)Modifier.selectable(selected,role=Role.Tab,onClick=action)else Modifier.clickable(role=Role.Button,onClick=action)),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
     Spacer(Modifier.height(3.dp))
     val itemColor=if(selected&&dark&&!v6)Color.White else if(selected)scheme.primary else scheme.onSurface
     Icon(painterResource(drawable),contentDescription=if(v6)stringResource(label)else null,modifier=Modifier.size(if(v6)42.dp else 25.dp),tint=itemColor)
     Spacer(Modifier.height(3.dp));if(v6){Box(Modifier.width(64.dp).height(5.dp).background(if(selected)scheme.primary else Color.Transparent,RoundedCornerShape(3.dp)))}else Text(stringResource(label),fontSize=if(items.size>3)11.sp else 12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,color=itemColor)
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
   drawLine(color.copy(alpha=if(audible)1f else .24f),Offset(x,size.height/2-half),Offset(x,size.height/2+half),strokeWidth=(step*.48f).coerceAtLeast(1f),cap=StrokeCap.Round)
  }
 }
}
