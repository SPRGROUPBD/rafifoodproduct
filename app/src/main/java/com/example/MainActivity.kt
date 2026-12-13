package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RafiFoodViewModel
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainShell
import com.example.ui.theme.RafiFoodWin98Theme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RafiFoodWin98Theme {
        val vm: RafiFoodViewModel = viewModel()
        val snapshot by vm.snapshot.collectAsStateWithLifecycle()
        val rtdbUrl by vm.rtdbUrl.collectAsStateWithLifecycle()
        val currentUser by vm.currentUser.collectAsStateWithLifecycle()
        val currentSection by vm.currentSection.collectAsStateWithLifecycle()
        val loginError by vm.loginError.collectAsStateWithLifecycle()
        val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
        val isBusy by vm.isBusy.collectAsStateWithLifecycle()

        val user = currentUser
        if (user == null) {
          LoginScreen(
            snapshot = snapshot,
            rtdbUrl = rtdbUrl,
            loginError = loginError,
            onLogin = { u, p -> vm.login(u, p) },
            onUpdateRtdbUrl = { vm.updateRtdbUrl(it) },
            onRefresh = { vm.refreshDatabase() },
          )
        } else {
          MainShell(
            viewModel = vm,
            currentUser = user,
            snapshot = snapshot,
            currentSection = currentSection,
            statusBanner = statusBanner,
            isBusy = isBusy,
          )
        }
      }
    }
  }
}
