package com.cleanphoto.app.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Centralized permission manager based on Activity Result API.
 * Supports both single and multiple permission requests.
 */
class PermissionManager(private val activity: ComponentActivity) {

    private var singleCallback: ((Boolean) -> Unit)? = null
    private var multiCallback: ((Map<String, Boolean>) -> Unit)? = null

    private val singleLauncher: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            singleCallback?.invoke(granted)
        }

    private val multipleLauncher: ActivityResultLauncher<Array<String>> =
        activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            multiCallback?.invoke(results)
        }

    fun requestPermission(permission: String, onResult: (Boolean) -> Unit) {
        singleCallback = onResult
        singleLauncher.launch(permission)
    }

    fun requestPermissions(permissions: Array<String>, onResult: (Map<String, Boolean>) -> Unit) {
        multiCallback = onResult
        multipleLauncher.launch(permissions)
    }

    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun areAllGranted(context: Context, permissions: Array<String>): Boolean =
        permissions.all { isGranted(context, it) }

    fun shouldShowRationale(activity: Activity, permission: String): Boolean =
        ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)

    fun requiredMediaReadPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}
