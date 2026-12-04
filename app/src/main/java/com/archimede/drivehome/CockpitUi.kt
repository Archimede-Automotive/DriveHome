package com.archimede.drivehome

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/** Custom Fiesta Night shell. Provider widget pixels remain unmodified. */
@Composable internal fun FiestaPanel(modifier:Modifier=Modifier,corner:Dp=16.dp,content:@Composable ColumnScope.()->Unit){
 val scheme=MaterialTheme.colorScheme
 val shape=RoundedCornerShape(corner)
 val dark=scheme.background.red<0.5f
 val colors=if(dark)listOf(Color(0xFF292C32),Color(0xFF191B20))else listOf(Color(0xFFFFFFFF),Color(0xFFECEFF3))
 Column(modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(colors)).border(1.dp,scheme.outline.copy(alpha=if(dark)0.52f else 0.30f),shape),content=content)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun CockpitSearch(value:String,onChange:(String)->Unit,onSubmit:()->Unit,book:CockpitAddressBook,recent:List<String>,selectedPackage:String?,currentPosition:()->String?,selector:@Composable ()->Unit){
 var places by remember(book){mutableStateOf(book.load().getOrNull())}
 var dialog by remember{mutableStateOf("")}
 var draft by remember{mutableStateOf("")}
 var error by remember{mutableStateOf(false)}
 var positionUnavailable by remember{mutableStateOf(false)}
 var focused by remember{mutableStateOf(false)}
 val focus=LocalFocusManager.current
 val keyboard=LocalSoftwareKeyboardController.current
 val submit:()->Unit={keyboard?.hide();focus.clearFocus();onSubmit()}
 val save:(CockpitPlaces)->Boolean={next->val ok=book.save(next);if(ok)places=next;error=!ok;ok}
 val show:(String)->Unit={type->dialog=type;error=false;positionUnavailable=false;draft=when(type){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->value}}
 val unsupported=selectedPackage!=null&&!DestinationLaunchPolicy.supports(selectedPackage)&&value.isNotBlank()
 val searchLabel=stringResource(R.string.cockpit_where)
 val sendLabel=stringResource(if(value.isBlank())R.string.open_navigation else R.string.cockpit_start)
 FiestaPanel(corner=22.dp){
  Row(Modifier.fillMaxWidth().heightIn(min=52.dp).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
   Icon(painterResource(R.drawable.ic_search_destination),contentDescription=null,tint=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.size(24.dp))
   BasicTextField(value,{onChange(DestinationLaunchPolicy.cleanInput(it))},modifier=Modifier.weight(1f).onFocusChanged{focused=it.isFocused}.semantics{contentDescription=searchLabel},singleLine=true,
    textStyle=TextStyle(color=MaterialTheme.colorScheme.onSurface,fontSize=16.sp),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary),
    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Go),keyboardActions=KeyboardActions(onGo={if(!unsupported)submit()}),
    decorationBox={inner->Box(Modifier.fillMaxWidth()){if(value.isEmpty())Text(searchLabel,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis);inner()}})
   if(value.isNotEmpty())IconButton(onClick={onChange("")},modifier=Modifier.size(48.dp)){Icon(painterResource(R.drawable.ic_search_clear),contentDescription=stringResource(R.string.cockpit_clear))}
   selector()
   IconButton(onClick=submit,enabled=!unsupported,modifier=Modifier.size(48.dp)){
    Icon(painterResource(R.drawable.ic_quick_navigation),contentDescription=sendLabel,tint=if(unsupported)MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary)
   }
  }
 }
 if(focused&&value.trim().length>=2){
  val homeLabel=stringResource(R.string.cockpit_home)
  val workLabel=stringResource(R.string.cockpit_work)
  val savedLabel=stringResource(R.string.cockpit_saved_position)
  val entries=buildList<Pair<String,String>>{
   places?.let{book->add(homeLabel to book.home);add(workLabel to book.work);book.favorites.forEach{add((if(DestinationLaunchPolicy.coordinates(it))savedLabel else it) to it)}}
   recent.forEach{add((if(DestinationLaunchPolicy.coordinates(it))savedLabel else it) to it)}
  }
  val suggestions=DestinationLaunchPolicy.suggestions(value,entries)
  FiestaPanel(corner=12.dp){
   Text(stringResource(if(suggestions.isEmpty())R.string.cockpit_no_local_matches else R.string.cockpit_local_matches),modifier=Modifier.padding(8.dp),style=MaterialTheme.typography.labelSmall)
   suggestions.forEach{(label,address)->
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{onChange(address);keyboard?.hide();focus.clearFocus()}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
     Text(label,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
     if(label!=address&&!DestinationLaunchPolicy.coordinates(address))Text(address,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
    }
   }
  }
 }
 if(unsupported)Text(stringResource(R.string.cockpit_destination_unsupported),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
  val chips=listOf(Triple("home",R.string.cockpit_home,R.drawable.ic_place_home),Triple("work",R.string.cockpit_work,R.drawable.ic_place_work),Triple("recent",R.string.cockpit_recent,R.drawable.ic_cockpit_recent),Triple("favorites",R.string.cockpit_favorites,R.drawable.ic_place_star))
  chips.forEach{(kind,label,icon)->
   val editLabel=stringResource(R.string.cockpit_edit)
   FiestaPanel(Modifier.weight(1f),corner=16.dp){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).combinedClickable(onClick={
     val stored=when(kind){"home"->places?.home.orEmpty();"work"->places?.work.orEmpty();else->""}
     if(stored.isNotBlank())onChange(stored)else show(kind)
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
     recent.forEach{address->Text(address,Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{onChange(address);dialog=""}.padding(8.dp))}
    }else if(places==null){Text(stringResource(R.string.cockpit_book_error))}
    else if(isAddress){
     Text(stringResource(R.string.cockpit_saved_note),style=MaterialTheme.typography.bodySmall)
     OutlinedTextField(draft,{draft=DestinationLaunchPolicy.cleanInput(it)},singleLine=true,label={Text(stringResource(R.string.cockpit_address))},modifier=Modifier.fillMaxWidth())
     TextButton(onClick={val old=places?:return@TextButton;if(save(if(type=="home")old.copy(home="")else old.copy(work="")))dialog=""}){Text(stringResource(R.string.cockpit_remove))}
    }else{
     Text(stringResource(R.string.cockpit_saved_note),style=MaterialTheme.typography.bodySmall)
     places?.favorites.orEmpty().forEach{address->Row(verticalAlignment=Alignment.CenterVertically){
      Text(if(DestinationLaunchPolicy.coordinates(address))stringResource(R.string.cockpit_saved_position)+" · "+address else address,Modifier.weight(1f).heightIn(min=48.dp).clickable{onChange(address);dialog=""}.padding(8.dp),maxLines=2,overflow=TextOverflow.Ellipsis)
      IconButton(onClick={val old=places?:return@IconButton;save(old.copy(favorites=old.favorites.filter{it!=address}))}){Icon(painterResource(R.drawable.ic_search_clear),contentDescription=stringResource(R.string.cockpit_remove))}
     }}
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
    val next=when(type){"home"->old.copy(home=q);"work"->old.copy(work=q);else->old.copy(favorites=(listOf(q)+old.favorites.filter{it!=q}).take(12))}
    if(save(next)){onChange(q);dialog=""}
   },enabled=draft.isNotBlank()){Text(stringResource(R.string.cockpit_save_use))}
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

@Composable internal fun CockpitDock(page:Int,onPage:(Int)->Unit,music:(()->Unit)?=null,phone:(()->Unit)?=null){
 val items=buildList<Triple<Int,Int,Int>>{add(Triple(0,R.string.home,R.drawable.ic_sport_home));if(music!=null)add(Triple(3,R.string.quick_music,R.drawable.ic_quick_music));if(phone!=null)add(Triple(4,R.string.quick_phone,R.drawable.ic_quick_phone));add(Triple(1,R.string.apps,R.drawable.ic_sport_apps));add(Triple(2,R.string.settings,R.drawable.ic_map_settings))}
 val scheme=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth()){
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
