package com.archimede.vehicle.ipc

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

internal const val CAN_PACKAGE = "com.archimede.drivecan"
internal const val HOME_PACKAGE = "com.archimede.drivehome"
internal const val CAN_SERVICE = "com.archimede.drivecan.ipc.DoorStatusService"
// Public certificate fingerprints independently compared against the successful signed release gates.
// Not APK digests or secrets. No TOFU, alternate debug pin or automatic rotation.
internal const val CAN_CERT = "90ea0b9da7b63975314244e2d0c14b679e8a86ece890552a375740c147b04111"
internal const val HOME_CERT = "a75e87839f49a5def15ae0b6ead62c6c631bba1b4be4d084d48e4422f887ab24"

internal fun matchesPeer(uid: Int, installedUid: Int, packages: List<String>, sharedUser: Boolean,
                         pkg: String, signers: List<String>, expected: String): Boolean =
    uid >= 0 && uid == installedUid && !sharedUser && packages == listOf(pkg) &&
        expected.matches(Regex("[0-9a-f]{64}")) && signers == listOf(expected)

@Suppress("DEPRECATION")
internal fun verifiedUid(context: Context, pkg: String, expected: String, callerUid: Int? = null): Int? =
    runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        else pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
        val uid = info.applicationInfo?.uid ?: return@runCatching null
        val signatures = if (Build.VERSION.SDK_INT >= 28)
            info.signingInfo?.apkContentsSigners else info.signatures
        val hashes = signatures?.map {
            MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).joinToString("") { b ->
                "%02x".format(b.toInt() and 255)
            }
        } ?: return@runCatching null
        if (info.packageName == pkg && matchesPeer(callerUid ?: uid, uid,
                pm.getPackagesForUid(uid)?.toList() ?: emptyList(), info.sharedUserId != null,
                pkg, hashes, expected)) uid else null
    }.getOrNull()
