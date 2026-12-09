package com.alxnophis.simpleradio.core.extensions

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.alxnophis.simpleradio.kotlin.constants.EMPTY
import com.alxnophis.simpleradio.kotlin.constants.ZERO_INT

fun Context.getVersionName(): String =
    try {
        val packageInfo: PackageInfo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                packageManager.getPackageInfo(packageName, ZERO_INT)
            }
        packageInfo.versionName ?: EMPTY
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        EMPTY
    }

fun Context.getVersion(): String = StringBuilder().append(this.getVersionName()).toString()
