package com.cleanphoto.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cleanphoto.app.permissions.PermissionManager
import com.cleanphoto.app.ui.OnboardingPermissionsScreen
import com.cleanphoto.app.ui.ReviewScreen
import com.cleanphoto.app.ui.theme.CleanPhotoTheme

class MainActivity : ComponentActivity() {

    private lateinit var permissionManager: PermissionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionManager = PermissionManager(this)

        setContent {
            CleanPhotoTheme {
                Surface {
                    CleanPhotoNav(permissionManager)
                }
            }
        }
    }
}

object Destinations {
    const val Onboarding = "onboarding"
    const val Review = "review"
}

@Composable
fun CleanPhotoNav(permissionManager: PermissionManager) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val required = permissionManager.requiredMediaReadPermissions()

    val start = if (permissionManager.areAllGranted(context, required)) {
        Destinations.Review
    } else Destinations.Onboarding

    NavHost(navController = navController, startDestination = start) {
        composable(Destinations.Onboarding) {
            OnboardingPermissionsScreen(
                permissionManager = permissionManager,
                onGranted = {
                    // Navigate to the review screen once permissions are granted
                    navController.navigate(Destinations.Review) {
                        popUpTo(Destinations.Onboarding) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Destinations.Review) {
            ReviewScreen(
                onBackToOnboarding = {
                    navController.navigate(Destinations.Onboarding) {
                        popUpTo(Destinations.Review) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
