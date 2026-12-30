package com.archimede.drivehome

/** User-assigned launcher shortcuts, not a trust grant for IPC or media control. */
internal enum class EcosystemRole(val label: String) {
    FILES("File"), LOCAL_MUSIC("Musica locale"),
    BLUETOOTH_MUSIC("Musica Bluetooth"), VIDEO("Video")
}
internal object EcosystemLinks {
    fun eligible(packageName: String): Boolean =
        packageName.startsWith("com.archimede.") && packageName != "com.archimede.drivehome"
    fun <T> resolve(id: String?, apps: List<T>, idOf: (T) -> String, packageOf: (T) -> String): T? =
        id?.let { configured -> apps.singleOrNull { idOf(it) == configured && eligible(packageOf(it)) } }
}
