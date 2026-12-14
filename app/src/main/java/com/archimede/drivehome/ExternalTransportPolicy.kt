package com.archimede.drivehome

/** External radio sessions may publish transport capabilities without a queue or current item.
 * Commands are never inferred from metadata, an app name, or a displayed station.
 * Ecosystem peers retain their existing current-item gate.
 */
internal enum class NavigationAction { NONE, ITEM, GENERIC }
internal object ExternalTransportPolicy {
 fun navigation(itemAdvertised:Boolean,genericAdvertised:Boolean,timelineAvailable:Boolean,adjacent:Boolean):NavigationAction=when {
  itemAdvertised&&(!timelineAvailable||adjacent)->NavigationAction.ITEM
  genericAdvertised->NavigationAction.GENERIC
  else->NavigationAction.NONE
 }
 fun playPause(external:Boolean,hasItem:Boolean,advertised:Boolean):Boolean=advertised&&(external||hasItem)
 fun stop(external:Boolean,hasItem:Boolean,advertised:Boolean):Boolean=advertised&&(external||hasItem)
}
