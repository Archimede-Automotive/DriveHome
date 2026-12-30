package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import com.archimede.vehicle.ipc.CAN_CERT
import com.archimede.vehicle.ipc.verifiedUid

/** Exact reviewed app-owned endpoint; no namespace/package-only trust. */
internal object DriveCanPeerGate {
    const val PACKAGE = "com.archimede.drivecan"
    const val SERVICE = "com.archimede.drivecan.ipc.DoorStatusService"

    // Public signing certificate SHA-256 verified by the signed DriveCAN v0.2.4 CI gate.
    val approvedSigner: String = CAN_CERT

    fun matches(expectedPin: String?, actualSigner: String?, packagesForUid: List<String>,
        installedUid: Int, resolvedServiceUid: Int, actualComponent: String,
        exported: Boolean, enabled: Boolean): Boolean =
        expectedPin != null && expectedPin.matches(Regex("[0-9a-f]{64}")) &&
        actualSigner == expectedPin && packagesForUid == listOf(PACKAGE) &&
        installedUid >= 0 && installedUid == resolvedServiceUid &&
        actualComponent == SERVICE && exported && enabled

    /** Exact component and current single signer; sharedUserId and ambiguous UID denied. */
    @Suppress("DEPRECATION")
    fun verifiedEndpointUid(context: Context): Int? = runCatching {
        val pm = context.packageManager
        val uid = verifiedUid(context,PACKAGE,approvedSigner) ?: return@runCatching null
        val endpoint = ComponentName(PACKAGE,SERVICE)
        val info = pm.getServiceInfo(endpoint,0)
        if (info.packageName == PACKAGE && info.applicationInfo.uid == uid &&
            info.name == SERVICE && info.exported && info.enabled && info.applicationInfo.enabled) uid else null
    }.getOrNull()

    fun verifiedEndpoint(context: Context): ComponentName? =
        verifiedEndpointUid(context)?.let { ComponentName(PACKAGE,SERVICE) }
}
