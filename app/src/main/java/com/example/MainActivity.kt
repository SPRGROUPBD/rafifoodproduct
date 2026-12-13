package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RafiFoodViewModel
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainShell
import com.example.ui.theme.RafiFoodWin98Theme
import com.example.util.NotificationHelper

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    NotificationHelper.ensureChannel(this)
    enableEdgeToEdge()
    setContent {
      RafiFoodWin98Theme {
        val context = LocalContext.current
        val vm: RafiFoodViewModel = viewModel()
        val snapshot by vm.snapshot.collectAsStateWithLifecycle()
        val currentUser by vm.currentUser.collectAsStateWithLifecycle()
        val currentSection by vm.currentSection.collectAsStateWithLifecycle()
        val loginError by vm.loginError.collectAsStateWithLifecycle()
        val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
        val activePushAlert by vm.activePushAlert.collectAsStateWithLifecycle()
        val seenIds by vm.seenNotificationIds.collectAsStateWithLifecycle()
        val prefsLoaded by vm.prefsLoaded.collectAsStateWithLifecycle()
        val isBusy by vm.isBusy.collectAsStateWithLifecycle()

        var permissionRequested by remember { mutableStateOf(false) }
        val notifPermissionLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

        val user = currentUser
        LaunchedEffect(user?.id) {
          if (user != null && !permissionRequested && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!NotificationHelper.hasNotificationPermission(context)) {
              permissionRequested = true
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
        }

        // Observe incoming push notifications from Firebase RTDB /notifications
        LaunchedEffect(user?.id, snapshot.notifications, seenIds, prefsLoaded, snapshot.isLoading) {
          if (user != null && prefsLoaded && !snapshot.isLoading) {
            val matching = snapshot.notifications.filter { it.matchesUser(user) }
            val unseen = matching.filter { it.id.isNotBlank() && it.id !in seenIds }
            if (unseen.isNotEmpty()) {
              unseen.take(3).forEach { notif ->
                NotificationHelper.showPushNotification(context, notif)
              }
              vm.showPushAlert(unseen.first())
              vm.markNotificationsSeen(unseen.map { it.id })
            }
          }
        }

        // Observe remote force-sync command from Admin (/appConfig/forceRefreshAt)
        var lastObservedForceRefresh by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(snapshot.appConfig.forceRefreshAt, snapshot.isLoading) {
          if (!snapshot.isLoading) {
            val stamp = snapshot.appConfig.forceRefreshAt
            if (lastObservedForceRefresh == null) {
              lastObservedForceRefresh = stamp
            } else if (stamp.isNotBlank() && stamp != lastObservedForceRefresh) {
              lastObservedForceRefresh = stamp
              vm.refreshDatabase()
              if (user != null) {
                vm.showMessage("Remote sync triggered by Admin.")
              }
            }
          }
        }

        if (user == null) {
          LoginScreen(
            snapshot = snapshot,
            loginError = loginError,
            onLogin = { u, p -> vm.login(u, p) },
          )
        } else {
          MainShell(
            viewModel = vm,
            currentUser = user,
            snapshot = snapshot,
            currentSection = currentSection,
            statusBanner = statusBanner,
            activePushAlert = activePushAlert,
            seenNotificationIds = seenIds,
            isBusy = isBusy,
          )
        }
      }
    }
  }
}
