package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppDatabaseSnapshot
import com.example.ui.components.Win98BrandLogo
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Modal
import com.example.ui.components.Win98TextField
import com.example.ui.components.Win98Window
import com.example.ui.components.win98Inset
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98Danger
import com.example.ui.theme.Win98DangerBg
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98Teal
import com.example.ui.theme.Win98YellowNote

@Composable
fun LoginScreen(
  snapshot: AppDatabaseSnapshot,
  rtdbUrl: String,
  loginError: String?,
  onLogin: (String, String) -> Unit,
  onUpdateRtdbUrl: (String) -> Unit,
  onRefresh: () -> Unit,
) {
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showConfigModal by remember { mutableStateOf(false) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Win98Teal)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Win98Window(
        title = "RAFI FOOD - System Login (Win98)",
        icon = Icons.Default.Key,
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Win98BrandLogo(size = 74.dp)
          Spacer(Modifier.height(8.dp))
          Text(
            text = "RAFI FOOD",
            style = MaterialTheme.typography.headlineSmall,
            color = Win98Navy,
          )
          Text(
            text = "Sales & Distribution Management System",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Win98Black,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Rafi Food Product • Mosjid para Chuadanga, Chuadanga sadar-7200",
            style = MaterialTheme.typography.bodySmall,
            color = Win98DarkGray,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(12.dp))

          // Connection bar
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .win98Inset(Win98YellowNote)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector =
                if (snapshot.isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
              contentDescription = "Database status",
              tint = if (snapshot.isConnected) Win98Success else Win98Danger,
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                when {
                  snapshot.isLoading -> "Connecting to Firebase RTDB..."
                  snapshot.isConnected ->
                    "Connected (${snapshot.users.size} staff, ${snapshot.products.size} products)"
                  else -> "Offline / ${snapshot.lastError ?: "Check RTDB connection"}"
                },
              fontSize = 11.sp,
              color = Win98Black,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(Modifier.height(12.dp))

          Win98TextField(
            value = username,
            onValueChange = { username = it },
            label = "Username / User Code",
            placeholder = "Enter username (e.g. admin)",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("login_username_input"),
          )
          Spacer(Modifier.height(10.dp))
          Win98TextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            placeholder = "Enter password",
            isPassword = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onLogin(username, password) }),
            modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
          )

          if (!loginError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(Win98DangerBg)
                  .border(1.dp, Win98Danger)
                  .padding(8.dp)
            ) {
              Text(
                text = loginError,
                color = Win98Danger,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
              )
            }
          }

          Spacer(Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Win98Button(
              text = "Login",
              onClick = { onLogin(username, password) },
              icon = Icons.Default.Key,
              modifier = Modifier.weight(1f).testTag("login_submit_button"),
            )
            Win98Button(
              text = "Sync",
              onClick = onRefresh,
              icon = Icons.Default.Refresh,
              modifier = Modifier.testTag("login_refresh_button"),
            )
            Win98Button(
              text = "DB",
              onClick = { showConfigModal = true },
              icon = Icons.Default.Settings,
              modifier = Modifier.testTag("login_db_config_button"),
            )
          }
        }
      }
    }
  }

  if (showConfigModal) {
    var urlDraft by remember(rtdbUrl) { mutableStateOf(rtdbUrl) }
    Win98Modal(
      title = "Firebase Realtime Database Config",
      onDismiss = { showConfigModal = false },
      icon = Icons.Default.Settings,
      footer = {
        Win98Button(
          text = "Cancel",
          onClick = { showConfigModal = false },
          compact = true,
        )
        Spacer(Modifier.width(8.dp))
        Win98Button(
          text = "Save & Connect",
          onClick = {
            onUpdateRtdbUrl(urlDraft)
            showConfigModal = false
          },
          compact = true,
        )
      },
    ) {
      Text(
        text = "Enter the Firebase Realtime Database URL:",
        style = MaterialTheme.typography.bodySmall,
      )
      Spacer(Modifier.height(6.dp))
      Win98TextField(
        value = urlDraft,
        onValueChange = { urlDraft = it },
        label = "Database URL",
        placeholder = "https://your-project-default-rtdb.firebaseio.com",
      )
    }
  }
}
