package com.archimede.drivehome

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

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
