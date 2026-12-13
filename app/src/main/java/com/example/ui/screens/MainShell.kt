package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppDatabaseSnapshot
import com.example.model.PushNotificationItem
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.NavSection
import com.example.ui.RafiFoodViewModel
import com.example.ui.components.Base64OrUrlImage
import com.example.ui.components.Win98BrandLogo
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Modal
import com.example.ui.components.Win98StatusBadge
import com.example.ui.components.Win98Window
import com.example.ui.components.win98Inset
import com.example.ui.components.win98Outset
import com.example.ui.theme.Win98ActiveBlue
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98Danger
import com.example.ui.theme.Win98DangerBg
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Info
import com.example.ui.theme.Win98InfoBg
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Silver
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98SuccessBg
import com.example.ui.theme.Win98Teal
import com.example.ui.theme.Win98Warning
import com.example.ui.theme.Win98WarningBg
import com.example.ui.theme.Win98White
import com.example.ui.theme.Win98YellowNote
import kotlinx.coroutines.launch

@Composable
fun MainShell(
  viewModel: RafiFoodViewModel,
  currentUser: UserAccount,
  snapshot: AppDatabaseSnapshot,
  currentSection: NavSection,
  statusBanner: Pair<String, Boolean>?,
  activePushAlert: PushNotificationItem?,
  seenNotificationIds: Set<String>,
  isBusy: Boolean,
) {
  val allowedSections = remember(currentUser) { viewModel.allowedSectionsForCurrentUser() }
  val visibleNotifications =
    remember(snapshot.notifications, currentUser) { viewModel.visibleNotificationsForCurrentUser() }
  val unreadNotifCount =
    remember(visibleNotifications, seenNotificationIds) {
      visibleNotifications.count { it.id.isNotBlank() && it.id !in seenNotificationIds }
    }
  val visibleCustomers =
    remember(snapshot.customers, snapshot.users, currentUser) { viewModel.visibleCustomers() }
  val visibleOrders =
    remember(snapshot.orders, snapshot.customers, snapshot.users, currentUser) {
      viewModel.visibleOrders()
    }
  val visibleTeamUsers =
    remember(snapshot.users, currentUser) { viewModel.visibleUsersForTeamReports() }

  var showProfileModal by remember { mutableStateOf(false) }
  var showPasswordModal by remember { mutableStateOf(false) }
  var profileMenuOpen by remember { mutableStateOf(false) }

  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  BackHandler(enabled = currentSection != NavSection.DASHBOARD) {
    viewModel.navigateTo(NavSection.DASHBOARD)
  }

  @Composable
  fun SidebarContent(onItemSelected: (NavSection) -> Unit) {
    Column(
      modifier =
        Modifier.fillMaxHeight()
          .width(240.dp)
          .win98Outset(Win98Silver)
          .padding(6.dp)
          .verticalScroll(rememberScrollState()),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Win98BrandLogo(size = 38.dp)
        Spacer(Modifier.width(8.dp))
        Column {
          Text("RAFI FOOD", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Navy)
          Text("Win98 ERP v2.0", fontSize = 10.sp, color = Win98DarkGray)
        }
      }
      Spacer(Modifier.height(8.dp))

      val groups = allowedSections.groupBy { it.group }
      groups.forEach { (groupTitle, items) ->
        Text(
          text = groupTitle.uppercase(),
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = Win98DarkGray,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        items.forEach { section ->
          val selected = section == currentSection
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .then(
                  if (selected) Modifier.background(Win98Navy)
                  else Modifier.background(Win98Silver)
                )
                .clickable { onItemSelected(section) }
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .testTag("nav_${section.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = sectionIcon(section),
              contentDescription = section.title,
              tint = if (selected) Win98White else Win98Navy,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = section.title,
              fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              color = if (selected) Win98White else Win98Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(Modifier.height(4.dp))
      }
    }
  }

  @Composable
  fun MainWorkspace(showMenuButton: Boolean) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(Win98Teal)
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      // Top Win98 Desktop Header Bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Win98Navy, Win98ActiveBlue)))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showMenuButton) {
          Win98Button(
            text = "",
            icon = Icons.Default.Menu,
            onClick = { scope.launch { drawerState.open() } },
            compact = true,
            modifier = Modifier.testTag("mobile_menu_btn"),
          )
          Spacer(Modifier.width(8.dp))
        }
        Text(
          text = "RAFI FOOD — ${currentSection.title}",
          color = Win98White,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Win98Button(
          text = if (unreadNotifCount > 0) "$unreadNotifCount" else "",
          icon =
            if (unreadNotifCount > 0) Icons.Default.NotificationsActive
            else Icons.Default.Notifications,
          tint = if (unreadNotifCount > 0) Win98Danger else Win98Navy,
          onClick = { viewModel.navigateTo(NavSection.NOTIFICATIONS) },
          compact = true,
          modifier = Modifier.testTag("top_notifications_btn"),
        )
        Spacer(Modifier.width(6.dp))
        Win98Button(
          text = "",
          icon = Icons.Default.Refresh,
          onClick = { viewModel.refreshDatabase() },
          compact = true,
          modifier = Modifier.testTag("top_sync_btn"),
        )
        Spacer(Modifier.width(6.dp))
        Box {
          Row(
            modifier =
              Modifier.win98Outset(Win98Silver)
                .clickable { profileMenuOpen = true }
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("profile_menu_btn"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Base64OrUrlImage(
              imageData = currentUser.image,
              contentDescription = "User avatar",
              size = 22.dp,
              fallbackIcon = Icons.Default.Person,
            )
            Spacer(Modifier.width(5.dp))
            Text(
              text = "${currentUser.name.ifBlank { currentUser.username }} (${currentUser.role.code})",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Win98Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          DropdownMenu(
            expanded = profileMenuOpen,
            onDismissRequest = { profileMenuOpen = false },
            modifier = Modifier.background(Win98Silver).border(1.dp, Win98Black),
          ) {
            DropdownMenuItem(
              leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
              text = { Text("Profile Setting", fontSize = 12.sp) },
              onClick = {
                profileMenuOpen = false
                showProfileModal = true
              },
            )
            DropdownMenuItem(
              leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
              text = { Text("Change Password", fontSize = 12.sp) },
              onClick = {
                profileMenuOpen = false
                showPasswordModal = true
              },
            )
            DropdownMenuItem(
              leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Win98Danger) },
              text = { Text("Logout", fontSize = 12.sp, color = Win98Danger, fontWeight = FontWeight.Bold) },
              onClick = {
                profileMenuOpen = false
                viewModel.logout()
              },
            )
          }
        }
      }

      if (isBusy || snapshot.isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
      }

      statusBanner?.let { (msg, isError) ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(if (isError) Win98DangerBg else Win98SuccessBg)
              .border(1.dp, if (isError) Win98Danger else Win98Success)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = msg,
            color = if (isError) Win98Danger else Win98Success,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss notification",
            tint = Win98Black,
            modifier = Modifier.size(16.dp).clickable { viewModel.clearStatusBanner() },
          )
        }
      }

      if (snapshot.appConfig.announcementText.isNotBlank()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Win98YellowNote)
              .border(1.dp, Win98Warning)
              .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = "Announcement",
            tint = Win98Warning,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = snapshot.appConfig.announcementText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Win98Black,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Main MDI Win98 Window Content
      val isMaintenanceLocked =
        snapshot.appConfig.maintenanceMode && currentUser.role != UserRole.ADMIN
      Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)) {
        if (isMaintenanceLocked) {
          Win98Window(
            title = "System Maintenance",
            icon = Icons.Default.Warning,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Maintenance",
                tint = Win98Danger,
                modifier = Modifier.size(48.dp),
              )
              Text(
                text = "Maintenance Mode Active",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Win98Danger,
              )
              Text(
                text = snapshot.appConfig.maintenanceMessage,
                fontSize = 13.sp,
                color = Win98Black,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Win98Button(
                  text = "Check Again",
                  icon = Icons.Default.Refresh,
                  onClick = { viewModel.refreshDatabase() },
                )
                Win98Button(
                  text = "Logout",
                  icon = Icons.AutoMirrored.Filled.Logout,
                  tint = Win98Danger,
                  onClick = { viewModel.logout() },
                )
              }
            }
          }
        } else {
        Win98Window(
          title = currentSection.title,
          icon = sectionIcon(currentSection),
          contentPadding = PaddingValues(0.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          when (currentSection) {
            NavSection.DASHBOARD ->
              DashboardScreen(
                currentUser = currentUser,
                snapshot = snapshot,
                visibleCustomers = visibleCustomers,
                visibleOrders = visibleOrders,
                allowedSections = allowedSections,
                onNavigate = { viewModel.navigateTo(it) },
              )
            NavSection.NOTIFICATIONS ->
              NotificationsAndControlScreen(
                currentUser = currentUser,
                notifications = visibleNotifications,
                seenNotificationIds = seenNotificationIds,
                appConfig = snapshot.appConfig,
                onSendNotification = { t, m, target, prio ->
                  viewModel.sendPushNotification(t, m, target, prio)
                },
                onDeleteNotification = { viewModel.deleteNotification(it) },
                onMarkAllRead = { viewModel.markNotificationsSeen(it) },
                onSaveAppConfig = { viewModel.saveAppControlConfig(it) },
                onTriggerForceSync = { viewModel.triggerRemoteForceSync() },
              )
            NavSection.PRODUCTS ->
              ProductManagementScreen(
                products = snapshot.products,
                stockHistory = snapshot.stockHistory,
                categories = snapshot.categories,
                weights = snapshot.weights,
                onSaveProduct = { viewModel.saveProduct(it) },
                onDeleteProduct = { viewModel.deleteProduct(it) },
                onReceiveStock = { p, qty, src -> viewModel.receiveStock(p, qty, src) },
              )
            NavSection.STOCK_REPORT -> StockReportScreen(products = snapshot.products)
            NavSection.CATEGORIES ->
              CategorySetupScreen(
                categories = snapshot.categories,
                onAdd = { viewModel.addCategory(it) },
                onUpdate = { id, name -> viewModel.updateCategory(id, name) },
                onDelete = { viewModel.deleteCategory(it) },
              )
            NavSection.WEIGHTS ->
              WeightSetupScreen(
                weights = snapshot.weights,
                onAdd = { viewModel.addWeight(it) },
                onUpdate = { id, label -> viewModel.updateWeight(id, label) },
                onDelete = { viewModel.deleteWeight(it) },
              )
            NavSection.USERS ->
              UserManagementScreen(
                users = snapshot.users,
                onSaveUser = { viewModel.saveUser(it) },
                onDeleteUser = { viewModel.deleteUser(it) },
              )
            NavSection.CUSTOMERS ->
              CustomerManagementScreen(
                currentUser = currentUser,
                customers = visibleCustomers,
                allCustomers = snapshot.customers,
                users = snapshot.users,
                onSaveCustomer = { viewModel.saveCustomer(it) },
                onDeleteCustomer = { viewModel.deleteCustomer(it) },
              )
            NavSection.SALARY_TARGET ->
              SalaryAndTargetSetupScreen(
                users = snapshot.users,
                quarterlyIncentive = snapshot.quarterlyIncentive,
                onSaveQuarterlyIncentive = { viewModel.saveQuarterlyIncentiveSettings(it) },
                onSaveUserSalaryAndTargets = { id, t, b, ta, da, q1, q2, q3, q4 ->
                  viewModel.updateUserSalaryAndTargets(id, t, b, ta, da, q1, q2, q3, q4)
                },
              )
            NavSection.SPECIAL_DISCOUNT ->
              SpecialDiscountSetupScreen(
                slabs = snapshot.discountSlabs,
                onSaveSlab = { viewModel.saveDiscountSlab(it) },
                onDeleteSlab = { viewModel.deleteDiscountSlab(it) },
              )
            NavSection.ORDER_ENTRY ->
              OrderEntryScreen(
                currentUser = currentUser,
                products = snapshot.products,
                visibleCustomers = visibleCustomers,
                existingOrders = snapshot.orders,
                discountSlabs = snapshot.discountSlabs,
                allowOrderEntry =
                  snapshot.appConfig.allowOrderEntry || currentUser.role == UserRole.ADMIN,
                onSaveOrder = { order, currDue, done ->
                  viewModel.createOrder(order, currDue, done)
                },
              )
            NavSection.ORDER_HISTORY ->
              OrderHistoryScreen(
                currentUser = currentUser,
                orders = visibleOrders,
                onUpdateStatus = { o, st -> viewModel.updateOrderStatus(o, st) },
                onCollectPayment = { o, amt -> viewModel.collectPayment(o, amt) },
                onDeliverWithReturns = { o, map -> viewModel.deliverWithReturnAdjustment(o, map) },
              )
            NavSection.DELIVERY_SUMMARY ->
              DeliverySummaryReportScreen(orders = visibleOrders, users = snapshot.users)
            NavSection.SALES_DUE_REPORT ->
              SalesAndDueReportScreen(
                orders = visibleOrders,
                onShowMessage = { msg, err -> viewModel.showMessage(msg, err) },
              )
            NavSection.SALESMAN_PERFORMANCE ->
              SalesmanPerformanceReportScreen(
                currentUser = currentUser,
                allUsers = snapshot.users,
                visibleTeamUsers = visibleTeamUsers,
                orders = visibleOrders,
                isSeUnderAsm = { se, asmId -> viewModel.isSeUnderAsm(se, asmId) },
                isSeUnderRsm = { se, rsmId, all -> viewModel.isSeUnderRsm(se, rsmId, all) },
              )
            NavSection.COMMISSION_REPORT ->
              CommissionReportScreen(
                currentUser = currentUser,
                orders = visibleOrders,
                commissionSettings = snapshot.commission,
                onSaveCommissionSettings = { viewModel.saveCommissionSettings(it) },
              )
            NavSection.QUARTERLY_TARGET_REPORT ->
              QuarterlyTargetReportScreen(
                allUsers = snapshot.users,
                visibleTeamUsers = visibleTeamUsers,
                orders = visibleOrders,
                quarterlyIncentive = snapshot.quarterlyIncentive,
                isSeUnderAsm = { se, asmId -> viewModel.isSeUnderAsm(se, asmId) },
                isSeUnderRsm = { se, rsmId, all -> viewModel.isSeUnderRsm(se, rsmId, all) },
              )
            NavSection.ACHIEVEMENT_REPORT ->
              AchievementReportScreen(
                currentUser = currentUser,
                allUsers = snapshot.users,
                visibleTeamUsers = visibleTeamUsers,
                orders = visibleOrders,
                isAsmUnderRsm = { asm, rsmId -> viewModel.isAsmUnderRsm(asm, rsmId) },
                isSeUnderAsm = { se, asmId -> viewModel.isSeUnderAsm(se, asmId) },
              )
          }
        }
        }
      }

      // Bottom Win98 Taskbar / Status Bar
      Row(
        modifier = Modifier.fillMaxWidth().win98Outset(Win98Silver).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (snapshot.isConnected) "● RTDB Live Sync (${snapshot.lastSyncTime})" else "○ Offline",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = if (snapshot.isConnected) Win98Success else Win98Danger,
        )
        Text(
          text = "Rafi Food Product • Chuadanga",
          fontSize = 10.sp,
          color = Win98DarkGray,
        )
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideScreen = maxWidth >= 840.dp
    if (isWideScreen) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
          SidebarContent { section -> viewModel.navigateTo(section) }
        }
        Box(modifier = Modifier.weight(1f)) {
          MainWorkspace(showMenuButton = false)
        }
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(
            drawerShape = RectangleShape,
            drawerContainerColor = Win98Silver,
            modifier = Modifier.width(248.dp),
          ) {
            SidebarContent { section ->
              viewModel.navigateTo(section)
              scope.launch { drawerState.close() }
            }
          }
        },
      ) {
        MainWorkspace(showMenuButton = true)
      }
    }
  }

  if (showProfileModal) {
    ProfileSettingsModal(
      currentUser = currentUser,
      onDismiss = { showProfileModal = false },
      onSaveProfile = { name, mobile, address, img ->
        viewModel.updateCurrentProfile(name, mobile, address, img)
      },
    )
  }

  if (showPasswordModal) {
    ChangePasswordModal(
      onDismiss = { showPasswordModal = false },
      onChangePassword = { oldP, newP -> viewModel.changeCurrentPassword(oldP, newP) },
    )
  }

  activePushAlert?.let { alert ->
    val isUrgent = alert.priority.equals("Urgent", ignoreCase = true)
    Win98Modal(
      title = if (isUrgent) "URGENT Notification" else "New Broadcast Notification",
      onDismiss = { viewModel.dismissPushAlert() },
      icon = Icons.Default.NotificationsActive,
      footer = {
        Win98Button(
          text = "Open Inbox",
          onClick = {
            viewModel.dismissPushAlert()
            viewModel.navigateTo(NavSection.NOTIFICATIONS)
          },
          compact = true,
        )
        Spacer(Modifier.width(8.dp))
        Win98Button(
          text = "OK",
          onClick = { viewModel.dismissPushAlert() },
          compact = true,
        )
      },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Win98StatusBadge(
            text = if (alert.targetRole == "ALL") "ALL USERS" else alert.targetRole,
            textColor = Win98Info,
            bgColor = Win98InfoBg,
          )
          if (isUrgent) {
            Win98StatusBadge("URGENT", Win98Danger, Win98DangerBg)
          }
        }
        Text(
          text = alert.title.ifBlank { "RAFI FOOD Alert" },
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          color = if (isUrgent) Win98Danger else Win98Navy,
        )
        Text(text = alert.message, fontSize = 12.sp, color = Win98Black)
        Text(
          text = "From: ${alert.senderName} • ${alert.createdAt}",
          fontSize = 10.sp,
          color = Win98DarkGray,
        )
      }
    }
  }
}

private fun sectionIcon(section: NavSection): ImageVector =
  when (section) {
    NavSection.DASHBOARD -> Icons.Default.Dashboard
    NavSection.NOTIFICATIONS -> Icons.Default.NotificationsActive
    NavSection.ORDER_ENTRY -> Icons.Default.ShoppingCart
    NavSection.ORDER_HISTORY -> Icons.Default.ReceiptLong
    NavSection.DELIVERY_SUMMARY -> Icons.Default.LocalShipping
    NavSection.PRODUCTS -> Icons.Default.Inventory2
    NavSection.STOCK_REPORT -> Icons.Default.Warehouse
    NavSection.CATEGORIES -> Icons.Default.Category
    NavSection.WEIGHTS -> Icons.Default.Scale
    NavSection.CUSTOMERS -> Icons.Default.People
    NavSection.USERS -> Icons.Default.ManageAccounts
    NavSection.SALARY_TARGET -> Icons.Default.Payments
    NavSection.SPECIAL_DISCOUNT -> Icons.Default.Discount
    NavSection.SALES_DUE_REPORT -> Icons.Default.AccountBalanceWallet
    NavSection.SALESMAN_PERFORMANCE -> Icons.Default.TrendingUp
    NavSection.COMMISSION_REPORT -> Icons.Default.Assessment
    NavSection.QUARTERLY_TARGET_REPORT -> Icons.Default.EmojiEvents
    NavSection.ACHIEVEMENT_REPORT -> Icons.Default.Assessment
  }
