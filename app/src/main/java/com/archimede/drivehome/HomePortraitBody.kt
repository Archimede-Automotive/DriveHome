package com.archimede.drivehome

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/** Disable the stretch/glow on Home only (Compose Foundation 1.7 API). */
@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun HomeWithoutOverscroll(content:@Composable ()->Unit){
 CompositionLocalProvider(LocalOverscrollConfiguration provides null,content=content)
}

/** The same scroll layout always measures the real range, even when gestures are disabled.
 * No range means no drag/fling; short windows and large accessible content retain scrolling.
 */
@Composable internal fun Modifier.homeOverflowScroll(reportPortraitFit:Boolean=false):Modifier{
 val state=rememberScrollState()
 // Debug-only measurement: actual scroll range, independent of accessibility node export.
 // No content, coordinates, identifiers or user data are logged.
 if(reportPortraitFit && BuildConfig.DEBUG){
  LaunchedEffect(state){
   snapshotFlow{state.maxValue}.collect{range->
    android.util.Log.i("DriveHomeLayout", "portraitScrollMaxPx=$range")
   }
  }
 }
 // Report the real measured range for emulator QA, without modifying appearance.
 val tagged=if(reportPortraitFit)testTag(if(state.maxValue==0)"home_portrait_fitted" else "home_portrait_unfitted") else this
 return tagged.verticalScroll(state,enabled=CockpitLayoutPolicy.homeCanScroll(state.maxValue))
}

/** Measure real controls, metadata and optional widget before sizing the instrument.
 * Keep their natural/touch sizes; outer scroll is only a short-window fallback.
 */
@Composable internal fun HomePortraitBody(viewport:Dp,gap:Dp,gps:@Composable (Dp)->Unit,content:@Composable ColumnScope.()->Unit){
 SubcomposeLayout(Modifier.fillMaxWidth()){constraints->
  val loose=constraints.copy(minHeight=0,maxHeight=Constraints.Infinity)
  val rest=subcompose("home_controls"){
   Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(gap),content=content)
  }.single().measure(loose)
  val spacing=gap.roundToPx()
  val available=(viewport.roundToPx()-rest.height-spacing).coerceAtLeast(0).toDp()
  val panel=subcompose("home_gps"){gps(available)}.single().measure(loose)
  val actualGap=if(panel.height>0)spacing else 0
  layout(constraints.maxWidth,panel.height+actualGap+rest.height){
   panel.placeRelative(0,0)
   rest.placeRelative(0,panel.height+actualGap)
  }
 }
}
