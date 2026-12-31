package com.archimede.drivehome
import android.content.Context
import android.content.Intent
/** Separate ordinary launches from HOME; result-bearing system and widget flows retain their result contracts. */
internal fun Context.launchExternalActivity(intent:Intent) { startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
