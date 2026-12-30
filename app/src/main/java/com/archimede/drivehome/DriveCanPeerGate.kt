package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context

/** Exact reviewed app-owned endpoint; no namespace/package-only trust. */
internal object DriveCanPeerGate {
    const val PACKAGE = "com.archimede.drivecan"
    const val SERVICE = "com.archimede.drivecan.ipc.DoorStatusService"

    // Intentionally absent: release APK digest is not a certificate pin.
    // Provision only after independent verification of the signed certificate.
    val approvedSigner: String? = null

    fun matches(expectedPin: String?, actualSigner: String?, packagesForUid: List<String>,
        installedUid: Int, resolvedServiceUid: Int, actualComponent: String,
        exported: Boolean, enabled: Boolean): Boolean =
        expectedPin != null && expectedPin.matches(Regex("[0-9a-f]{64}")) &&
        actualSigner == expectedPin && packagesForUid == listOf(PACKAGE) &&
        installedUid >= 0 && installedUid == resolvedServiceUid &&
        actualComponent == SERVICE && exported && enabled

    /** Run before binding and again on connection/package updates; reject shared UID. */
    fun verifiedEndpoint(context: Context): ComponentName? {
        val pin = approvedSigner ?: return null
        return runCatching {
            val pm = context.packageManager
            val endpoint = ComponentName(PACKAGE,SERVICE)
            val app = pm.getApplicationInfo(PACKAGE,0)
            val info = pm.getServiceInfo(endpoint,0)
            if (info.packageName != PACKAGE || !matches(pin,installedSigner(context,PACKAGE),
                    pm.getPackagesForUid(app.uid)?.toList().orEmpty(),app.uid,info.applicationInfo.uid,
                    info.name,info.exported,info.enabled && app.enabled)) null else endpoint
        }.getOrNull()
    }
}
