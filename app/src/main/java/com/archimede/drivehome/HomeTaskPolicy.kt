package com.archimede.drivehome
internal enum class HomeBackAction { SHOW_HOME, STAY_HOME, EXIT_NON_DEFAULT }
internal fun homeBackAction(page:Int,defaultHome:Boolean):HomeBackAction =
    if(page!=0) HomeBackAction.SHOW_HOME else if(defaultHome) HomeBackAction.STAY_HOME else HomeBackAction.EXIT_NON_DEFAULT
