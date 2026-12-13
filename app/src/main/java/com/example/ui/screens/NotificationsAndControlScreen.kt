package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppControlConfig
import com.example.model.PushNotificationItem
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Dropdown
import com.example.ui.components.Win98GroupBox
import com.example.ui.components.Win98StatusBadge
import com.example.ui.components.Win98TextField
import com.example.ui.components.win98Inset
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98Danger
import com.example.ui.theme.Win98DangerBg
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Info
import com.example.ui.theme.Win98InfoBg
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98SuccessBg
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98Warning
import com.example.ui.theme.Win98WarningBg
import com.example.ui.theme.Win98White
import com.example.ui.theme.Win98YellowNote

@Composable
fun NotificationsAndControlScreen(
  currentUser: UserAccount,
  notifications: List<PushNotificationItem>,
  seenNotificationIds: Set<String>,
  appConfig: AppControlConfig,
  onSendNotification: (title: String, message: String, targetRole: String, priority: String) -> Unit,
  onDeleteNotification: (String) -> Unit,
  onMarkAllRead: (List<String>) -> Unit,
  onSaveAppConfig: (AppControlConfig) -> Unit,
  onTriggerForceSync: () -> Unit,
) {
  val isAdmin = currentUser.role == UserRole.ADMIN
  val roleOptions = listOf("ALL", "SE", "ASM", "RSM", "DA", "OPERATOR", "AC", "DEALER", "RETAILER", "HOCKER")

  var notifTitle by remember { mutableStateOf("") }
  var notifMessage by remember { mutableStateOf("") }
  var notifTarget by remember { mutableStateOf("ALL") }
  var notifPriority by remember { mutableStateOf("Normal") }
  var notifError by remember { mutableStateOf<String?>(null) }

  var maintenanceMode by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }
  var maintenanceMessage by remember(appConfig) { mutableStateOf(appConfig.maintenanceMessage) }
  var allowOrderEntry by remember(appConfig) { mutableStateOf(appConfig.allowOrderEntry) }
  var announcementText by remember(appConfig) { mutableStateOf(appConfig.announcementText) }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (isAdmin) {
      Text(
        text = "Admin Push Notification & Remote Control Center",
        style = MaterialTheme.typography.titleMedium,
        color = Win98Navy,
      )

      // 1. Send Push Notification to All Users
      Win98GroupBox(title = "Send Push Notification to Users") {
        Win98TextField(
          value = notifTitle,
          onValueChange = {
            notifTitle = it
            notifError = null
          },
          label = "Notification Title *",
          placeholder = "e.g., Monthly Target Reminder / New Price Update",
          modifier = Modifier.testTag("push_title_input"),
        )
        Spacer(Modifier.height(8.dp))
        Win98TextField(
          value = notifMessage,
          onValueChange = {
            notifMessage = it
            notifError = null
          },
          label = "Message Body *",
          placeholder = "Write message to send to mobile & web users...",
          singleLine = false,
          modifier = Modifier.testTag("push_message_input"),
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98Dropdown(
            label = "Target Audience",
            selectedText = notifTarget,
            items = roleOptions,
            itemLabel = { if (it == "ALL") "ALL USERS" else it },
            onSelect = { notifTarget = it },
            modifier = Modifier.weight(1f),
          )
          Win98Dropdown(
            label = "Priority",
            selectedText = notifPriority,
            items = listOf("Normal", "Urgent"),
            itemLabel = { it },
            onSelect = { notifPriority = it },
            modifier = Modifier.weight(1f),
          )
        }
        if (!notifError.isNullOrBlank()) {
          Spacer(Modifier.height(6.dp))
          Text(notifError!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Win98Button(
          text = "Send Push Notification",
          icon = Icons.Default.Send,
          onClick = {
            if (notifTitle.isBlank() || notifMessage.isBlank()) {
              notifError = "Please enter both notification title and message."
            } else {
              onSendNotification(notifTitle, notifMessage, notifTarget, notifPriority)
              notifTitle = ""
              notifMessage = ""
              notifError = null
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("send_push_btn"),
        )
      }

      // 2. App Remote Control (/appConfig)
      Win98GroupBox(title = "Remote App Control (All Users)") {
        Row(
          modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Maintenance Mode", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Black)
            Text(
              "When ON, non-admin users see a maintenance lock screen.",
              fontSize = 10.sp,
              color = Win98DarkGray,
            )
          }
          Switch(
            checked = maintenanceMode,
            onCheckedChange = { maintenanceMode = it },
            modifier = Modifier.testTag("switch_maintenance_mode"),
          )
        }
        Spacer(Modifier.height(6.dp))
        Win98TextField(
          value = maintenanceMessage,
          onValueChange = { maintenanceMessage = it },
          label = "Maintenance Notice Message",
          singleLine = false,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Allow New Order Entry", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Black)
            Text(
              "Disable to pause order entry by SE/staff remotely.",
              fontSize = 10.sp,
              color = Win98DarkGray,
            )
          }
          Switch(
            checked = allowOrderEntry,
            onCheckedChange = { allowOrderEntry = it },
            modifier = Modifier.testTag("switch_allow_orders"),
          )
        }
        Spacer(Modifier.height(8.dp))
        Win98TextField(
          value = announcementText,
          onValueChange = { announcementText = it },
          label = "Global Announcement Banner (shown at top of all apps)",
          placeholder = "Leave empty to hide banner",
          singleLine = false,
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98Button(
            text = "Save App Controls",
            icon = Icons.Default.Save,
            onClick = {
              onSaveAppConfig(
                appConfig.copy(
                  maintenanceMode = maintenanceMode,
                  maintenanceMessage = maintenanceMessage.trim().ifBlank {
                    "System is currently under scheduled maintenance."
                  },
                  allowOrderEntry = allowOrderEntry,
                  announcementText = announcementText.trim(),
                )
              )
            },
            modifier = Modifier.weight(1f).testTag("save_app_control_btn"),
          )
          Win98Button(
            text = "Force Sync All",
            icon = Icons.Default.Sync,
            onClick = onTriggerForceSync,
            modifier = Modifier.weight(1f).testTag("force_sync_btn"),
          )
        }
      }
    }

    // 3. Notifications Inbox (Visible to all roles)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "Push Notification Inbox (${notifications.size})",
          style = MaterialTheme.typography.titleMedium,
          color = Win98Navy,
        )
      }
      val unreadIds = notifications.map { it.id }.filter { it.isNotBlank() && it !in seenNotificationIds }
      if (unreadIds.isNotEmpty()) {
        Win98Button(
          text = "Mark Read (${unreadIds.size})",
          icon = Icons.Default.DoneAll,
          onClick = { onMarkAllRead(unreadIds) },
          compact = true,
        )
      }
    }

    if (appConfig.announcementText.isNotBlank()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(Win98YellowNote)
            .border(1.dp, Win98Warning)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        androidx.compose.material3.Icon(
          imageVector = Icons.Default.Campaign,
          contentDescription = null,
          tint = Win98Warning,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = appConfig.announcementText,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = Win98Black,
        )
      }
    }

    Win98GroupBox(title = "Recent Broadcasts") {
      if (notifications.isEmpty()) {
        Text(
          text = "No push notifications yet.",
          fontSize = 12.sp,
          color = Win98DarkGray,
          modifier = Modifier.padding(8.dp),
        )
      } else {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          notifications.forEachIndexed { idx, item ->
            val isUrgent = item.priority.equals("Urgent", ignoreCase = true)
            val isUnread = item.id.isNotBlank() && item.id !in seenNotificationIds
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    when {
                      isUrgent -> Win98DangerBg
                      idx % 2 == 0 -> Win98White
                      else -> Win98TableAlt
                    }
                  )
                  .padding(8.dp),
              verticalAlignment = Alignment.Top,
            ) {
              androidx.compose.material3.Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = if (isUrgent) Win98Danger else Win98Navy,
              )
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = item.title.ifBlank { "RAFI FOOD Alert" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isUrgent) Win98Danger else Win98Navy,
                  )
                  if (isUnread) {
                    Win98StatusBadge("NEW", Win98Success, Win98SuccessBg)
                  }
                  Win98StatusBadge(
                    text = if (item.targetRole == "ALL") "ALL USERS" else item.targetRole,
                    textColor = Win98Info,
                    bgColor = Win98InfoBg,
                  )
                  if (isUrgent) {
                    Win98StatusBadge("URGENT", Win98Danger, Win98DangerBg)
                  }
                }
                Spacer(Modifier.height(3.dp))
                Text(item.message, fontSize = 12.sp, color = Win98Black)
                Spacer(Modifier.height(3.dp))
                Text(
                  text = "From: ${item.senderName} • ${item.createdAt}",
                  fontSize = 10.sp,
                  color = Win98DarkGray,
                )
              }
              if (isAdmin && item.id.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Win98Button(
                  text = "",
                  icon = Icons.Default.Delete,
                  tint = Win98Danger,
                  onClick = { onDeleteNotification(item.id) },
                  compact = true,
                )
              }
            }
          }
        }
      }
    }
  }
}
