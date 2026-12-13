package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Customer
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.Base64OrUrlImage
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Dropdown
import com.example.ui.components.Win98GroupBox
import com.example.ui.components.Win98Modal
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
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@Composable
fun UserManagementScreen(
  users: List<UserAccount>,
  onSaveUser: (UserAccount) -> Unit,
  onDeleteUser: (String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var roleFilter by remember { mutableStateOf("ALL") }
  var editingUser by remember { mutableStateOf<UserAccount?>(null) }
  var deletingUser by remember { mutableStateOf<UserAccount?>(null) }

  val filtered =
    remember(users, searchQuery, roleFilter) {
      users.filter { u ->
        val matchesRole = roleFilter == "ALL" || u.role.code == roleFilter
        val q = searchQuery.trim().lowercase()
        val matchesQ =
          q.isEmpty() ||
            u.name.lowercase().contains(q) ||
            u.username.lowercase().contains(q) ||
            u.userCode.lowercase().contains(q) ||
            u.mobile.lowercase().contains(q)
        matchesRole && matchesQ
      }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Staff & User Management (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      Win98Button(
        text = "Add User",
        icon = Icons.Default.Add,
        onClick = {
          val defaultRole = UserRole.SE
          editingUser =
            UserAccount(
              role = defaultRole,
              userCode = Formatters.generateNextUserCode(defaultRole, users),
              joinDate = Formatters.todayIso(),
              status = "Active",
              empStatus = "Permanent",
            )
        },
        modifier = Modifier.testTag("add_user_btn"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = "Search code, name, username, mobile...",
        modifier = Modifier.weight(1.4f),
      )
      Win98Dropdown(
        label = null,
        selectedText = roleFilter,
        items = listOf("ALL") + UserRole.staffRoles.map { it.code },
        itemLabel = { it },
        onSelect = { roleFilter = it },
        modifier = Modifier.weight(1f),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (filtered.isEmpty()) {
        Text("No users found.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        filtered.forEachIndexed { idx, u ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Base64OrUrlImage(
              imageData = u.image,
              contentDescription = u.name,
              size = 42.dp,
              fallbackIcon = Icons.Default.Person,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${u.userCode} • ${u.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Black)
                Win98StatusBadge(text = u.role.code, textColor = Win98Info, bgColor = Win98InfoBg)
                Win98StatusBadge(
                  text = u.status,
                  textColor = if (u.status == "Active") Win98Success else Win98Danger,
                  bgColor = if (u.status == "Active") Win98SuccessBg else Win98DangerBg,
                )
              }
              Text(
                text = "User: ${u.username} • Mob: ${u.mobile} • ${u.designation.ifBlank { u.role.displayName }}",
                fontSize = 11.sp,
                color = Win98DarkGray,
              )
              if (u.region.isNotBlank() || u.area.isNotBlank() || u.territory.isNotBlank()) {
                Text(
                  text = listOfNotNull(
                    u.region.takeIf { it.isNotBlank() }?.let { "Region: $it" },
                    u.area.takeIf { it.isNotBlank() }?.let { "Area: $it" },
                    u.territory.takeIf { it.isNotBlank() }?.let { "Territory: $it" },
                  ).joinToString(" | "),
                  fontSize = 11.sp,
                  color = Win98Navy,
                )
              }
            }
            Win98Button(
              text = "",
              icon = Icons.Default.Edit,
              onClick = { editingUser = u },
              compact = true,
            )
            Spacer(Modifier.width(4.dp))
            Win98Button(
              text = "",
              icon = Icons.Default.Delete,
              tint = Win98Danger,
              onClick = { deletingUser = u },
              compact = true,
            )
          }
        }
      }
    }
  }

  editingUser?.let { draft ->
    UserEditModal(
      initial = draft,
      allUsers = users,
      onDismiss = { editingUser = null },
      onSave = {
        onSaveUser(it)
        editingUser = null
      },
    )
  }

  deletingUser?.let { target ->
    Win98Modal(
      title = "Confirm Delete User",
      onDismiss = { deletingUser = null },
      footer = {
        Win98Button("Cancel", onClick = { deletingUser = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Delete",
          tint = Win98Danger,
          onClick = {
            onDeleteUser(target.id)
            deletingUser = null
          },
          compact = true,
        )
      },
    ) {
      Text("Delete user ${target.name} (${target.userCode})? This cannot be undone.")
    }
  }
}

@Composable
private fun UserEditModal(
  initial: UserAccount,
  allUsers: List<UserAccount>,
  onDismiss: () -> Unit,
  onSave: (UserAccount) -> Unit,
) {
  val context = LocalContext.current
  val isNew = initial.id.isBlank()
  var role by remember { mutableStateOf(initial.role) }
  var userCode by remember { mutableStateOf(initial.userCode) }
  var username by remember { mutableStateOf(initial.username) }
  var password by remember { mutableStateOf(initial.password) }
  var name by remember { mutableStateOf(initial.name) }
  var mobile by remember { mutableStateOf(initial.mobile) }
  var designation by remember { mutableStateOf(initial.designation) }
  var joinDate by remember { mutableStateOf(initial.joinDate.ifBlank { Formatters.todayIso() }) }
  var empStatus by remember { mutableStateOf(initial.empStatus.ifBlank { "Permanent" }) }
  var status by remember { mutableStateOf(initial.status.ifBlank { "Active" }) }
  var region by remember { mutableStateOf(initial.region) }
  var area by remember { mutableStateOf(initial.area) }
  var territory by remember { mutableStateOf(initial.territory) }
  var isAllRsm by remember { mutableStateOf(initial.isAllRsm) }
  var assignedRsmIds by remember { mutableStateOf(initial.assignedRsmIds) }
  var assignedAsmId by remember { mutableStateOf(initial.assignedAsmId) }
  var image by remember { mutableStateOf(initial.image) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val rsmList = remember(allUsers) { allUsers.filter { it.role == UserRole.RSM } }
  val asmList = remember(allUsers) { allUsers.filter { it.role == UserRole.ASM } }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        Formatters.uriToBase64DataUri(context, uri)?.let { image = it }
      }
    }

  Win98Modal(
    title = if (isNew) "Add Staff User" else "Edit User (${initial.userCode})",
    onDismiss = onDismiss,
    icon = Icons.Default.Person,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        text = "Save User",
        onClick = {
          if (name.isBlank() || username.isBlank() || password.isBlank()) {
            errorMsg = "Name, Username, and Password are required."
            return@Win98Button
          }
          onSave(
            initial.copy(
              role = role,
              userCode = userCode.trim(),
              username = username.trim(),
              password = password,
              name = name.trim(),
              mobile = mobile.trim(),
              designation = designation.trim(),
              joinDate = joinDate.trim(),
              empStatus = empStatus,
              status = status,
              region = region.trim(),
              area = area.trim(),
              territory = territory.trim(),
              isAllRsm = isAllRsm,
              assignedRsmIds = if (isAllRsm) emptyList() else assignedRsmIds,
              assignedAsmId = assignedAsmId,
              image = image,
            )
          )
        },
        compact = true,
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (!errorMsg.isNullOrBlank()) {
        Text(errorMsg!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Base64OrUrlImage(imageData = image, contentDescription = "Photo", size = 56.dp)
        Win98Button(
          text = "Select Photo",
          icon = Icons.Default.Image,
          onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          compact = true,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98Dropdown(
          label = "Role",
          selectedText = "${role.code} - ${role.displayName}",
          items = UserRole.staffRoles,
          itemLabel = { "${it.code} - ${it.displayName}" },
          onSelect = { newRole ->
            role = newRole
            if (isNew) userCode = Formatters.generateNextUserCode(newRole, allUsers)
          },
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = userCode,
          onValueChange = { userCode = it },
          label = "User Code",
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = username,
          onValueChange = { username = it },
          label = "Username *",
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = password,
          onValueChange = { password = it },
          label = "Password *",
          isPassword = true,
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = name,
          onValueChange = { name = it },
          label = "Full Name *",
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = mobile,
          onValueChange = { mobile = it },
          label = "Mobile",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = designation,
          onValueChange = { designation = it },
          label = "Designation",
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = joinDate,
          onValueChange = { joinDate = it },
          label = "Join Date (YYYY-MM-DD)",
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98Dropdown(
          label = "Employment Status",
          selectedText = empStatus,
          items = listOf("Permanent", "Probation", "Contract"),
          itemLabel = { it },
          onSelect = { empStatus = it },
          modifier = Modifier.weight(1f),
        )
        Win98Dropdown(
          label = "Account Status",
          selectedText = status,
          items = listOf("Active", "Inactive"),
          itemLabel = { it },
          onSelect = { status = it },
          modifier = Modifier.weight(1f),
        )
      }

      if (role in listOf(UserRole.RSM, UserRole.ASM, UserRole.SE)) {
        Win98GroupBox(title = "Hierarchy & Territory Assignment") {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Win98TextField(
              value = region,
              onValueChange = { region = it },
              label = "Region",
              modifier = Modifier.weight(1f),
            )
            Win98TextField(
              value = area,
              onValueChange = { area = it },
              label = "Area",
              modifier = Modifier.weight(1f),
            )
            Win98TextField(
              value = territory,
              onValueChange = { territory = it },
              label = "Territory",
              modifier = Modifier.weight(1f),
            )
          }
          if (role == UserRole.ASM || role == UserRole.SE) {
            Spacer(Modifier.height(6.dp))
            Text("Assigned RSM(s):", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = isAllRsm, onCheckedChange = { isAllRsm = it })
              Text("ALL_RSM (Visible to all RSMs)", fontSize = 12.sp)
            }
            if (!isAllRsm && rsmList.isNotEmpty()) {
              rsmList.forEach { rsm ->
                val checked = rsm.id in assignedRsmIds
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier =
                    Modifier.fillMaxWidth().clickable {
                      assignedRsmIds =
                        if (checked) assignedRsmIds - rsm.id else assignedRsmIds + rsm.id
                    },
                ) {
                  Checkbox(
                    checked = checked,
                    onCheckedChange = {
                      assignedRsmIds =
                        if (it) assignedRsmIds + rsm.id else assignedRsmIds - rsm.id
                    },
                  )
                  Text("${rsm.userCode} - ${rsm.name} (${rsm.region})", fontSize = 12.sp)
                }
              }
            }
          }
          if (role == UserRole.SE) {
            Spacer(Modifier.height(6.dp))
            val selectedAsmName =
              asmList.firstOrNull { it.id == assignedAsmId }?.let { "${it.userCode} - ${it.name}" }
                ?: "-- None --"
            Win98Dropdown(
              label = "Assigned ASM",
              selectedText = selectedAsmName,
              items = listOf(UserAccount(id = "", name = "-- None --")) + asmList,
              itemLabel = { if (it.id.isBlank()) "-- None --" else "${it.userCode} - ${it.name} (${it.area})" },
              onSelect = { assignedAsmId = it.id },
            )
          }
        }
      }
    }
  }
}

@Composable
fun CustomerManagementScreen(
  currentUser: UserAccount,
  customers: List<Customer>,
  allCustomers: List<Customer>,
  users: List<UserAccount>,
  onSaveCustomer: (Customer) -> Unit,
  onDeleteCustomer: (String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var typeFilter by remember { mutableStateOf("ALL") }
  var editingCustomer by remember { mutableStateOf<Customer?>(null) }
  var deletingCustomer by remember { mutableStateOf<Customer?>(null) }

  val filtered =
    remember(customers, searchQuery, typeFilter) {
      customers.filter { c ->
        val matchesType = typeFilter == "ALL" || c.role.equals(typeFilter, ignoreCase = true)
        val q = searchQuery.trim().lowercase()
        val matchesQ =
          q.isEmpty() ||
            c.shopName.lowercase().contains(q) ||
            c.name.lowercase().contains(q) ||
            c.userCode.lowercase().contains(q) ||
            c.mobile.lowercase().contains(q) ||
            c.address.lowercase().contains(q)
        matchesType && matchesQ
      }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Customer Management (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      Win98Button(
        text = "Add Customer",
        icon = Icons.Default.Add,
        onClick = {
          editingCustomer =
            Customer(
              role = "RETAILER",
              userCode = Formatters.generateNextCustomerCode("RETAILER", allCustomers),
              assignedSE = if (currentUser.role == UserRole.SE) currentUser.id else "",
              assignedASM = if (currentUser.role == UserRole.ASM) currentUser.id else "",
              assignedRSM = if (currentUser.role == UserRole.RSM) currentUser.id else "",
              status = "Active",
              createdDate = Formatters.todayIso(),
            )
        },
        modifier = Modifier.testTag("add_customer_btn"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = "Search code, shop, proprietor, mobile...",
        modifier = Modifier.weight(1.4f),
      )
      Win98Dropdown(
        label = null,
        selectedText = typeFilter,
        items = listOf("ALL", "RETAILER", "DEALER", "HOCKER"),
        itemLabel = { it },
        onSelect = { typeFilter = it },
        modifier = Modifier.weight(1f),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (filtered.isEmpty()) {
        Text("No customers found.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        filtered.forEachIndexed { idx, c ->
          val seName = users.firstOrNull { it.id == c.assignedSE }?.name ?: c.assignedSE
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Base64OrUrlImage(
              imageData = c.image,
              contentDescription = c.shopName,
              size = 42.dp,
              fallbackIcon = Icons.Default.Store,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${c.userCode} • ${c.shopName.ifBlank { c.name }}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Win98StatusBadge(text = c.role, textColor = Win98Info, bgColor = Win98InfoBg)
                if (c.isSpecial.equals("Yes", ignoreCase = true)) {
                  Win98StatusBadge(text = "SPECIAL", textColor = Win98Success, bgColor = Win98SuccessBg)
                }
              }
              Text(
                text = "Prop: ${c.name} • Mob: ${c.mobile} • Due: ${Formatters.formatCurrency(c.due)}",
                fontSize = 11.sp,
                color = Win98Black,
              )
              Text(
                text = "${c.address}${if (seName.isNotBlank()) " • SE: $seName" else ""}",
                fontSize = 11.sp,
                color = Win98DarkGray,
              )
            }
            Win98Button(text = "", icon = Icons.Default.Edit, onClick = { editingCustomer = c }, compact = true)
            if (currentUser.role == UserRole.ADMIN || currentUser.role == UserRole.OPERATOR) {
              Spacer(Modifier.width(4.dp))
              Win98Button(
                text = "",
                icon = Icons.Default.Delete,
                tint = Win98Danger,
                onClick = { deletingCustomer = c },
                compact = true,
              )
            }
          }
        }
      }
    }
  }

  editingCustomer?.let { draft ->
    CustomerEditModal(
      initial = draft,
      allCustomers = allCustomers,
      users = users,
      onDismiss = { editingCustomer = null },
      onSave = {
        onSaveCustomer(it)
        editingCustomer = null
      },
    )
  }

  deletingCustomer?.let { target ->
    Win98Modal(
      title = "Confirm Delete Customer",
      onDismiss = { deletingCustomer = null },
      footer = {
        Win98Button("Cancel", onClick = { deletingCustomer = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Delete",
          tint = Win98Danger,
          onClick = {
            onDeleteCustomer(target.id)
            deletingCustomer = null
          },
          compact = true,
        )
      },
    ) {
      Text("Delete ${target.shopName.ifBlank { target.name }} (${target.userCode})?")
    }
  }
}

@Composable
private fun CustomerEditModal(
  initial: Customer,
  allCustomers: List<Customer>,
  users: List<UserAccount>,
  onDismiss: () -> Unit,
  onSave: (Customer) -> Unit,
) {
  val context = LocalContext.current
  val isNew = initial.id.isBlank()
  var role by remember { mutableStateOf(initial.role) }
  var userCode by remember { mutableStateOf(initial.userCode) }
  var shopName by remember { mutableStateOf(initial.shopName) }
  var name by remember { mutableStateOf(initial.name) }
  var mobile by remember { mutableStateOf(initial.mobile) }
  var tradeLicense by remember { mutableStateOf(initial.tradeLicense) }
  var address by remember { mutableStateOf(initial.address) }
  var dueText by remember { mutableStateOf(if (initial.due == 0.0) "0" else initial.due.toString()) }
  var isSpecial by remember { mutableStateOf(initial.isSpecial.ifBlank { "No" }) }
  var assignedSE by remember { mutableStateOf(initial.assignedSE) }
  var status by remember { mutableStateOf(initial.status.ifBlank { "Active" }) }
  var image by remember { mutableStateOf(initial.image) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val seList = remember(users) { users.filter { it.role == UserRole.SE } }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) Formatters.uriToBase64DataUri(context, uri)?.let { image = it }
    }

  Win98Modal(
    title = if (isNew) "Add Customer" else "Edit Customer (${initial.userCode})",
    onDismiss = onDismiss,
    icon = Icons.Default.Store,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        text = "Save Customer",
        onClick = {
          if (shopName.isBlank() && name.isBlank()) {
            errorMsg = "Shop Name or Proprietor Name is required."
            return@Win98Button
          }
          val seUser = seList.firstOrNull { it.id == assignedSE }
          val resolvedAsm = seUser?.assignedAsmId?.ifBlank { initial.assignedASM } ?: initial.assignedASM
          val resolvedRsm =
            seUser?.assignedRsmIds?.firstOrNull()?.ifBlank { initial.assignedRSM } ?: initial.assignedRSM
          onSave(
            initial.copy(
              role = role,
              userCode = userCode.trim(),
              shopName = shopName.trim(),
              name = name.trim(),
              mobile = mobile.trim(),
              tradeLicense = tradeLicense.trim(),
              address = address.trim(),
              due = Formatters.safeDouble(dueText),
              isSpecial = isSpecial,
              assignedSE = assignedSE,
              assignedASM = resolvedAsm,
              assignedRSM = resolvedRsm,
              status = status,
              image = image,
            )
          )
        },
        compact = true,
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (!errorMsg.isNullOrBlank()) {
        Text(errorMsg!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Base64OrUrlImage(imageData = image, contentDescription = "Shop photo", size = 54.dp, fallbackIcon = Icons.Default.Store)
        Win98Button(
          text = "Select Photo",
          icon = Icons.Default.Image,
          onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          compact = true,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98Dropdown(
          label = "Customer Type",
          selectedText = role,
          items = listOf("RETAILER", "DEALER", "HOCKER"),
          itemLabel = { it },
          onSelect = { newType ->
            role = newType
            if (isNew) userCode = Formatters.generateNextCustomerCode(newType, allCustomers)
          },
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = userCode,
          onValueChange = { userCode = it },
          label = "Customer Code",
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = shopName,
          onValueChange = { shopName = it },
          label = "Shop Name *",
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = name,
          onValueChange = { name = it },
          label = "Proprietor Name",
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = mobile,
          onValueChange = { mobile = it },
          label = "Mobile",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = tradeLicense,
          onValueChange = { tradeLicense = it },
          label = "Trade License",
          modifier = Modifier.weight(1f),
        )
      }
      Win98TextField(
        value = address,
        onValueChange = { address = it },
        label = "Address",
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = dueText,
          onValueChange = { dueText = it },
          label = "Opening / Current Due",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Win98Dropdown(
          label = "Special Retailer?",
          selectedText = isSpecial,
          items = listOf("No", "Yes"),
          itemLabel = { it },
          onSelect = { isSpecial = it },
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val seLabel =
          seList.firstOrNull { it.id == assignedSE }?.let { "${it.userCode} - ${it.name}" } ?: "-- Unassigned --"
        Win98Dropdown(
          label = "Assigned SE",
          selectedText = seLabel,
          items = listOf(UserAccount(id = "", name = "-- Unassigned --")) + seList,
          itemLabel = { if (it.id.isBlank()) "-- Unassigned --" else "${it.userCode} - ${it.name}" },
          onSelect = { assignedSE = it.id },
          modifier = Modifier.weight(1.3f),
        )
        Win98Dropdown(
          label = "Status",
          selectedText = status,
          items = listOf("Active", "Inactive"),
          itemLabel = { it },
          onSelect = { status = it },
          modifier = Modifier.weight(0.7f),
        )
      }
    }
  }
}

@Composable
fun ProfileSettingsModal(
  currentUser: UserAccount,
  onDismiss: () -> Unit,
  onSaveProfile: (name: String, mobile: String, address: String, image: String) -> Unit,
) {
  val context = LocalContext.current
  var name by remember { mutableStateOf(currentUser.name) }
  var mobile by remember { mutableStateOf(currentUser.mobile) }
  var address by remember { mutableStateOf(currentUser.address) }
  var image by remember { mutableStateOf(currentUser.image) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) Formatters.uriToBase64DataUri(context, uri)?.let { image = it }
    }

  Win98Modal(
    title = "Profile Settings",
    onDismiss = onDismiss,
    icon = Icons.Default.Person,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        "Save Profile",
        onClick = {
          onSaveProfile(name.trim(), mobile.trim(), address.trim(), image)
          onDismiss()
        },
        compact = true,
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Base64OrUrlImage(imageData = image, contentDescription = "Avatar", size = 60.dp, fallbackIcon = Icons.Default.Person)
        Column {
          Text("${currentUser.userCode} • ${currentUser.role.displayName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          Spacer(Modifier.height(4.dp))
          Win98Button(
            text = "Upload Avatar",
            icon = Icons.Default.Image,
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            compact = true,
          )
        }
      }
      Win98TextField(value = name, onValueChange = { name = it }, label = "Full Name")
      Win98TextField(
        value = mobile,
        onValueChange = { mobile = it },
        label = "Mobile",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      )
      Win98TextField(value = address, onValueChange = { address = it }, label = "Address", singleLine = false)
    }
  }
}

@Composable
fun ChangePasswordModal(
  onDismiss: () -> Unit,
  onChangePassword: (oldPass: String, newPass: String) -> Boolean,
) {
  var oldPass by remember { mutableStateOf("") }
  var newPass by remember { mutableStateOf("") }
  var confirmPass by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Win98Modal(
    title = "Change Password",
    onDismiss = onDismiss,
    icon = Icons.Default.Lock,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        "Update Password",
        onClick = {
          if (newPass.length < 3) {
            errorMsg = "New password must be at least 3 characters."
            return@Win98Button
          }
          if (newPass != confirmPass) {
            errorMsg = "Confirm password does not match."
            return@Win98Button
          }
          if (onChangePassword(oldPass, newPass)) {
            onDismiss()
          }
        },
        compact = true,
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (!errorMsg.isNullOrBlank()) {
        Text(errorMsg!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
      Win98TextField(value = oldPass, onValueChange = { oldPass = it }, label = "Current Password", isPassword = true)
      Win98TextField(value = newPass, onValueChange = { newPass = it }, label = "New Password", isPassword = true)
      Win98TextField(value = confirmPass, onValueChange = { confirmPass = it }, label = "Confirm New Password", isPassword = true)
    }
  }
}
