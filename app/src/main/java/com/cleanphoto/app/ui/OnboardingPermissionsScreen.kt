package com.cleanphoto.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cleanphoto.app.R
import com.cleanphoto.app.permissions.PermissionManager

@Composable
fun OnboardingPermissionsScreen(
    permissionManager: PermissionManager,
    onGranted: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current

    val required = remember { permissionManager.requiredMediaReadPermissions() }

    var askedOnce by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    // Navigate automatically if permissions are already granted
    LaunchedEffect(Unit) {
        if (permissionManager.areAllGranted(context, required)) {
            onGranted()
        }
    }

    // When coming back from Settings, check again
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (permissionManager.areAllGranted(context, required)) {
                    onGranted()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(text = stringResource(id = R.string.permission_title)) })
        }
    ) { innerPadding ->
        Content(
            paddingValues = innerPadding,
            denied = denied,
            permanentlyDenied = permanentlyDenied,
            onRequest = {
                askedOnce = true
                // Prefer multiple permissions API for unified handling
                permissionManager.requestPermissions(required) { results ->
                    val allGranted = results.values.all { it }
                    if (allGranted) {
                        onGranted()
                    } else {
                        denied = true
                        // If none requires showing rationale after denial and we've asked already -> permanently denied
                        permanentlyDenied = required.none { permissionManager.shouldShowRationale(activity, it) } && askedOnce
                    }
                }
            },
            onOpenSettings = { openAppSettings(activity) }
        )
    }
}

@Composable
private fun Content(
    paddingValues: PaddingValues,
    denied: Boolean,
    permanentlyDenied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(id = R.string.permission_message),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(24.dp))

        when {
            permanentlyDenied -> {
                Text(text = stringResource(id = R.string.permission_permanently_denied_message))
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onOpenSettings) {
                    Text(text = stringResource(id = R.string.button_settings))
                }
            }
            denied -> {
                Text(text = stringResource(id = R.string.permission_denied_message))
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRequest) {
                    Text(text = stringResource(id = R.string.button_retry))
                }
            }
            else -> {
                Button(onClick = onRequest) {
                    Text(text = stringResource(id = R.string.button_allow))
                }
            }
        }
    }
}

private fun openAppSettings(activity: ComponentActivity) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", activity.packageName, null)
    )
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    activity.startActivity(intent)
}
