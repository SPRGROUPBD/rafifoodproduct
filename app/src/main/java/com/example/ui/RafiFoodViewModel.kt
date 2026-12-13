package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseRtdbRepository
import com.example.model.AppControlConfig
import com.example.model.AppDatabaseSnapshot
import com.example.model.CommissionSettings
import com.example.model.Customer
import com.example.model.DiscountSlab
import com.example.model.Order
import com.example.model.Product
import com.example.model.PushNotificationItem
import com.example.model.QuarterlyIncentiveSettings
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class NavSection(val title: String, val group: String) {
  DASHBOARD("Dashboard", "Main"),
  NOTIFICATIONS("Notifications & Control", "Main"),
  ORDER_ENTRY("Order Entry", "Sales & Orders"),
  ORDER_HISTORY("Order History", "Sales & Orders"),
  DELIVERY_SUMMARY("Delivery Summary", "Sales & Orders"),
  PRODUCTS("Product Management", "Inventory & Setup"),
  STOCK_REPORT("Stock Report (FIFO)", "Inventory & Setup"),
  CATEGORIES("Category Setup", "Inventory & Setup"),
  WEIGHTS("Weight Setup", "Inventory & Setup"),
  CUSTOMERS("Customer Management", "People & Config"),
  USERS("User Management", "People & Config"),
  SALARY_TARGET("Salary & Target Setup", "People & Config"),
  SPECIAL_DISCOUNT("Special Discount Setup", "People & Config"),
  SALES_DUE_REPORT("Sales & Due Report", "Reports"),
  SALESMAN_PERFORMANCE("Salesman Performance", "Reports"),
  COMMISSION_REPORT("Commission Report", "Reports"),
  QUARTERLY_TARGET_REPORT("Quarterly Target Report", "Reports"),
  ACHIEVEMENT_REPORT("Achievement Report", "Reports"),
}

class RafiFoodViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = FirebaseRtdbRepository(application.applicationContext)

  val snapshot: StateFlow<AppDatabaseSnapshot> = repository.snapshot
  val rtdbUrl: StateFlow<String> = repository.baseUrl
  val seenNotificationIds: StateFlow<Set<String>> = repository.seenNotificationIds
  val prefsLoaded: StateFlow<Boolean> = repository.prefsLoaded

  private val _currentUser = MutableStateFlow<UserAccount?>(null)
  val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

  private val _currentSection = MutableStateFlow(NavSection.DASHBOARD)
  val currentSection: StateFlow<NavSection> = _currentSection.asStateFlow()

  private val _loginError = MutableStateFlow<String?>(null)
  val loginError: StateFlow<String?> = _loginError.asStateFlow()

  private val _statusBanner = MutableStateFlow<Pair<String, Boolean>?>(null)
  val statusBanner: StateFlow<Pair<String, Boolean>?> = _statusBanner.asStateFlow()

  private val _activePushAlert = MutableStateFlow<PushNotificationItem?>(null)
  val activePushAlert: StateFlow<PushNotificationItem?> = _activePushAlert.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun showMessage(msg: String, isError: Boolean = false) {
    _statusBanner.value = msg to isError
  }

  fun updateRtdbUrl(newUrl: String) {
    viewModelScope.launch {
      repository.updateRtdbUrl(newUrl)
      showMessage("Firebase RTDB URL updated and syncing...")
    }
  }

  fun refreshDatabase() {
    viewModelScope.launch {
      _isBusy.value = true
      repository.refreshNow()
      _isBusy.value = false
    }
  }

  fun login(usernameInput: String, passwordInput: String) {
    val username = usernameInput.trim()
    val password = passwordInput
    if (username.isEmpty() || password.isEmpty()) {
      _loginError.value = "Please enter both username and password."
      return
    }
    if (username == "admin" && password == "admin") {
      _loginError.value = null
      _currentUser.value =
        UserAccount(
          id = "admin",
          userCode = "RFPA00",
          username = "admin",
          password = "admin",
          role = UserRole.ADMIN,
          name = "System Administrator",
          designation = "Super Admin",
          status = "Active",
        )
      _currentSection.value = NavSection.DASHBOARD
      return
    }

    val snap = snapshot.value
    val matchedUser =
      snap.users.firstOrNull {
        it.username.equals(username, ignoreCase = false) && it.password == password
      }
    if (matchedUser != null) {
      if (!matchedUser.status.equals("Active", ignoreCase = true)) {
        _loginError.value = "Account is inactive (${matchedUser.status}). Contact Admin."
        return
      }
      _loginError.value = null
      _currentUser.value = matchedUser
      _currentSection.value = NavSection.DASHBOARD
      return
    }

    val matchedCustomer =
      snap.customers.firstOrNull {
        (it.username.isNotBlank() && it.username == username && it.password == password) ||
          (it.userCode.equals(username, ignoreCase = true) && it.mobile == password)
      }
    if (matchedCustomer != null) {
      if (!matchedCustomer.status.equals("Active", ignoreCase = true)) {
        _loginError.value = "Customer account is inactive."
        return
      }
      _loginError.value = null
      _currentUser.value =
        UserAccount(
          id = matchedCustomer.id,
          userCode = matchedCustomer.userCode,
          username = matchedCustomer.username.ifBlank { matchedCustomer.userCode },
          password = password,
          role = UserRole.fromString(matchedCustomer.role),
          name = matchedCustomer.shopName.ifBlank { matchedCustomer.name },
          mobile = matchedCustomer.mobile,
          address = matchedCustomer.address,
          status = matchedCustomer.status,
          image = matchedCustomer.image,
        )
      _currentSection.value = NavSection.DASHBOARD
      return
    }

    _loginError.value = "Invalid username or password."
  }

  fun logout() {
    _currentUser.value = null
    _loginError.value = null
    _currentSection.value = NavSection.DASHBOARD
  }

  fun navigateTo(section: NavSection) {
    if (section in allowedSectionsForCurrentUser()) {
      _currentSection.value = section
    }
  }

  fun allowedSectionsForCurrentUser(): List<NavSection> {
    val user = _currentUser.value ?: return emptyList()
    return when (user.role) {
      UserRole.ADMIN -> NavSection.entries
      UserRole.OPERATOR ->
        listOf(
          NavSection.DASHBOARD,
          NavSection.NOTIFICATIONS,
          NavSection.ORDER_ENTRY,
          NavSection.ORDER_HISTORY,
          NavSection.DELIVERY_SUMMARY,
          NavSection.PRODUCTS,
          NavSection.STOCK_REPORT,
          NavSection.CATEGORIES,
          NavSection.WEIGHTS,
          NavSection.CUSTOMERS,
          NavSection.SALES_DUE_REPORT,
        )
      UserRole.AC ->
        listOf(
          NavSection.DASHBOARD,
          NavSection.NOTIFICATIONS,
          NavSection.ORDER_HISTORY,
          NavSection.DELIVERY_SUMMARY,
          NavSection.STOCK_REPORT,
          NavSection.CUSTOMERS,
          NavSection.SALES_DUE_REPORT,
          NavSection.SALESMAN_PERFORMANCE,
          NavSection.COMMISSION_REPORT,
          NavSection.QUARTERLY_TARGET_REPORT,
          NavSection.ACHIEVEMENT_REPORT,
        )
      UserRole.RSM, UserRole.ASM ->
        listOf(
          NavSection.DASHBOARD,
          NavSection.NOTIFICATIONS,
          NavSection.ORDER_ENTRY,
          NavSection.ORDER_HISTORY,
          NavSection.DELIVERY_SUMMARY,
          NavSection.STOCK_REPORT,
          NavSection.CUSTOMERS,
          NavSection.SALES_DUE_REPORT,
          NavSection.SALESMAN_PERFORMANCE,
          NavSection.QUARTERLY_TARGET_REPORT,
          NavSection.ACHIEVEMENT_REPORT,
        )
      UserRole.SE ->
        listOf(
          NavSection.DASHBOARD,
          NavSection.NOTIFICATIONS,
          NavSection.ORDER_ENTRY,
          NavSection.CUSTOMERS,
          NavSection.ORDER_HISTORY,
          NavSection.SALES_DUE_REPORT,
          NavSection.STOCK_REPORT,
        )
      UserRole.DA ->
        listOf(
          NavSection.DASHBOARD,
          NavSection.NOTIFICATIONS,
          NavSection.ORDER_HISTORY,
          NavSection.DELIVERY_SUMMARY,
          NavSection.STOCK_REPORT,
        )
      UserRole.DEALER, UserRole.RETAILER, UserRole.HOCKER ->
        listOf(NavSection.DASHBOARD, NavSection.NOTIFICATIONS, NavSection.ORDER_HISTORY)
    }
  }

  fun isAsmUnderRsm(asm: UserAccount, rsmId: String): Boolean =
    asm.role == UserRole.ASM && (asm.isAllRsm || asm.assignedRsmIds.contains(rsmId))

  fun isSeUnderAsm(se: UserAccount, asmId: String): Boolean =
    se.role == UserRole.SE && se.assignedAsmId == asmId

  fun isSeUnderRsm(se: UserAccount, rsmId: String, allUsers: List<UserAccount>): Boolean {
    if (se.role != UserRole.SE) return false
    if (se.isAllRsm || se.assignedRsmIds.contains(rsmId)) return true
    if (se.assignedAsmId.isNotBlank()) {
      return allUsers.any { it.id == se.assignedAsmId && isAsmUnderRsm(it, rsmId) }
    }
    return false
  }

  fun visibleUsersForTeamReports(): List<UserAccount> {
    val user = _currentUser.value ?: return emptyList()
    val allUsers = snapshot.value.users
    return when (user.role) {
      UserRole.ADMIN, UserRole.AC, UserRole.OPERATOR -> allUsers
      UserRole.RSM ->
        allUsers.filter {
          it.id == user.id || isAsmUnderRsm(it, user.id) || isSeUnderRsm(it, user.id, allUsers)
        }
      UserRole.ASM ->
        allUsers.filter { it.id == user.id || isSeUnderAsm(it, user.id) }
      UserRole.SE -> allUsers.filter { it.id == user.id }
      else -> emptyList()
    }
  }

  fun visibleCustomers(): List<Customer> {
    val user = _currentUser.value ?: return emptyList()
    val snap = snapshot.value
    val allCustomers = snap.customers
    val allUsers = snap.users
    return when (user.role) {
      UserRole.ADMIN, UserRole.OPERATOR, UserRole.AC, UserRole.DA -> allCustomers
      UserRole.SE -> allCustomers.filter { it.assignedSE == user.id }
      UserRole.ASM -> {
        val teamSeIds = allUsers.filter { isSeUnderAsm(it, user.id) }.map { it.id }.toSet()
        allCustomers.filter { it.assignedASM == user.id || it.assignedSE in teamSeIds }
      }
      UserRole.RSM -> {
        val teamAsmIds = allUsers.filter { isAsmUnderRsm(it, user.id) }.map { it.id }.toSet()
        val teamSeIds = allUsers.filter { isSeUnderRsm(it, user.id, allUsers) }.map { it.id }.toSet()
        allCustomers.filter {
          it.assignedRSM == user.id || it.assignedASM in teamAsmIds || it.assignedSE in teamSeIds
        }
      }
      UserRole.DEALER, UserRole.RETAILER, UserRole.HOCKER ->
        allCustomers.filter { it.id == user.id || it.userCode == user.userCode }
    }
  }

  fun visibleOrders(): List<Order> {
    val user = _currentUser.value ?: return emptyList()
    val snap = snapshot.value
    val allOrders = snap.orders
    val allUsers = snap.users
    val visibleCustIds = visibleCustomers().map { it.id }.toSet()
    return when (user.role) {
      UserRole.ADMIN, UserRole.OPERATOR, UserRole.AC, UserRole.DA -> allOrders
      UserRole.SE ->
        allOrders.filter { it.entryBy == user.id || it.customerId in visibleCustIds }
      UserRole.ASM -> {
        val teamIds =
          allUsers.filter { isSeUnderAsm(it, user.id) }.map { it.id }.toSet() + user.id
        allOrders.filter { it.entryBy in teamIds || it.customerId in visibleCustIds }
      }
      UserRole.RSM -> {
        val teamIds =
          allUsers
            .filter { isAsmUnderRsm(it, user.id) || isSeUnderRsm(it, user.id, allUsers) }
            .map { it.id }
            .toSet() + user.id
        allOrders.filter { it.entryBy in teamIds || it.customerId in visibleCustIds }
      }
      UserRole.DEALER, UserRole.RETAILER, UserRole.HOCKER ->
        allOrders.filter { it.customerId == user.id || it.customerCode == user.userCode }
    }
  }

  // ---- Action Helpers ----

  private fun runRepoAction(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = block()
      _isBusy.value = false
      res.onSuccess { showMessage(successMessage) }
      res.onFailure { showMessage(it.message ?: "Operation failed", isError = true) }
    }
  }

  fun saveProduct(product: Product) =
    runRepoAction(if (product.id.isBlank()) "Product added." else "Product updated.") {
      repository.saveProduct(product)
    }

  fun deleteProduct(productId: String) =
    runRepoAction("Product deleted.") { repository.deleteProduct(productId) }

  fun receiveStock(product: Product, qty: Int, source: String) =
    runRepoAction("Stock updated (+$qty).") { repository.receiveStock(product, qty, source) }

  fun addCategory(name: String) =
    runRepoAction("Category added.") { repository.addCategory(name) }

  fun updateCategory(id: String, name: String) =
    runRepoAction("Category updated.") { repository.updateCategory(id, name) }

  fun deleteCategory(id: String) =
    runRepoAction("Category deleted.") { repository.deleteCategory(id) }

  fun addWeight(label: String) =
    runRepoAction("Weight added.") { repository.addWeight(label) }

  fun updateWeight(id: String, label: String) =
    runRepoAction("Weight updated.") { repository.updateWeight(id, label) }

  fun deleteWeight(id: String) =
    runRepoAction("Weight deleted.") { repository.deleteWeight(id) }

  fun saveDiscountSlab(slab: DiscountSlab) =
    runRepoAction("Discount slab saved.") { repository.saveDiscountSlab(slab) }

  fun deleteDiscountSlab(id: String) =
    runRepoAction("Discount slab deleted.") { repository.deleteDiscountSlab(id) }

  fun saveCommissionSettings(settings: CommissionSettings) =
    runRepoAction("Commission settings saved.") { repository.saveCommissionSettings(settings) }

  fun saveQuarterlyIncentiveSettings(settings: QuarterlyIncentiveSettings) =
    runRepoAction("Quarterly incentive amounts saved.") {
      repository.saveQuarterlyIncentiveSettings(settings)
    }

  fun saveUser(user: UserAccount) =
    runRepoAction(if (user.id.isBlank()) "User created." else "User updated.") {
      repository.saveUser(user)
    }

  fun deleteUser(userId: String) =
    runRepoAction("User deleted.") { repository.deleteUser(userId) }

  fun updateUserSalaryAndTargets(
    userId: String,
    target: Double,
    basicSalary: Double,
    ta: Double,
    da: Double,
    q1: Double,
    q2: Double,
    q3: Double,
    q4: Double,
  ) =
    runRepoAction("Salary & target updated.") {
      repository.updateUserSalaryAndTargets(userId, target, basicSalary, ta, da, q1, q2, q3, q4)
    }

  fun updateCurrentProfile(name: String, mobile: String, address: String, image: String) {
    val curr = _currentUser.value ?: return
    if (curr.id == "admin") {
      _currentUser.value = curr.copy(name = name, mobile = mobile, address = address, image = image)
      showMessage("Admin session profile updated.")
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.updateUserProfile(curr.id, name, mobile, address, image)
      _isBusy.value = false
      res.onSuccess {
        _currentUser.value = curr.copy(name = name, mobile = mobile, address = address, image = image)
        showMessage("Profile updated.")
      }
      res.onFailure { showMessage(it.message ?: "Profile update failed", isError = true) }
    }
  }

  fun changeCurrentPassword(oldPassword: String, newPassword: String): Boolean {
    val curr = _currentUser.value ?: return false
    if (curr.password != oldPassword) {
      showMessage("Current password does not match.", isError = true)
      return false
    }
    if (curr.id == "admin") {
      showMessage("Default superadmin password cannot be changed here.", isError = true)
      return false
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.updateUserPassword(curr.id, newPassword)
      _isBusy.value = false
      res.onSuccess {
        _currentUser.value = curr.copy(password = newPassword)
        showMessage("Password changed successfully.")
      }
      res.onFailure { showMessage(it.message ?: "Password update failed", isError = true) }
    }
    return true
  }

  fun saveCustomer(customer: Customer) =
    runRepoAction(if (customer.id.isBlank()) "Customer added." else "Customer updated.") {
      repository.saveCustomer(customer)
    }

  fun deleteCustomer(customerId: String) =
    runRepoAction("Customer deleted.") { repository.deleteCustomer(customerId) }

  fun createOrder(order: Order, customerCurrentDue: Double, onDone: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.createOrder(order, customerCurrentDue)
      _isBusy.value = false
      res.onSuccess {
        showMessage("Order ${order.invoiceNo} saved successfully.")
        onDone()
      }
      res.onFailure { showMessage(it.message ?: "Order save failed", isError = true) }
    }
  }

  fun updateOrderStatus(order: Order, newStatus: String) =
    runRepoAction("Order ${order.invoiceNo} marked $newStatus.") {
      repository.updateOrderStatus(order, newStatus)
    }

  fun collectPayment(order: Order, amount: Double) =
    runRepoAction("Payment collected for ${order.invoiceNo}.") {
      repository.collectOrderPayment(order, amount)
    }

  fun deliverWithReturnAdjustment(order: Order, returnsByIndex: Map<Int, Int>) =
    runRepoAction("Order ${order.invoiceNo} delivered with return adjustments.") {
      repository.deliverWithReturnAdjustment(order, returnsByIndex)
    }

  fun visibleNotificationsForCurrentUser(): List<PushNotificationItem> {
    val user = _currentUser.value ?: return emptyList()
    val all = snapshot.value.notifications
    return if (user.role == UserRole.ADMIN) all else all.filter { it.matchesUser(user) }
  }

  fun showPushAlert(item: PushNotificationItem) {
    _activePushAlert.value = item
  }

  fun dismissPushAlert() {
    _activePushAlert.value = null
  }

  fun markNotificationsSeen(ids: Collection<String>) {
    viewModelScope.launch { repository.markNotificationsSeen(ids) }
  }

  fun sendPushNotification(
    title: String,
    message: String,
    targetRole: String,
    priority: String,
  ) {
    val sender = _currentUser.value?.name?.ifBlank { _currentUser.value?.username } ?: "Admin"
    val item =
      PushNotificationItem(
        title = title.trim(),
        message = message.trim(),
        targetRole = targetRole.trim().ifBlank { "ALL" }.uppercase(),
        priority = priority.trim().ifBlank { "Normal" },
        senderName = sender,
        createdAt = Formatters.nowTimestamp(),
      )
    runRepoAction("Push notification sent to $targetRole users.") {
      repository.sendPushNotification(item)
    }
  }

  fun deleteNotification(notificationId: String) =
    runRepoAction("Notification removed.") { repository.deleteNotification(notificationId) }

  fun saveAppControlConfig(config: AppControlConfig) =
    runRepoAction("App control settings saved & pushed to all users.") {
      repository.saveAppControlConfig(config)
    }

  fun triggerRemoteForceSync() {
    val current = snapshot.value.appConfig
    val updated = current.copy(forceRefreshAt = Formatters.nowTimestamp())
    runRepoAction("Force sync broadcast sent to all devices.") {
      repository.saveAppControlConfig(updated)
    }
  }
}
