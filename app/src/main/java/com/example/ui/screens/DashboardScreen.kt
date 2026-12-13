package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppDatabaseSnapshot
import com.example.model.Customer
import com.example.model.Order
import com.example.model.UserAccount
import com.example.ui.NavSection
import com.example.ui.components.Win98BrandLogo
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98GroupBox
import com.example.ui.components.Win98StatusBadge
import com.example.ui.components.win98Inset
import com.example.ui.components.win98Outset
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
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98Warning
import com.example.ui.theme.Win98WarningBg
import com.example.ui.theme.Win98White
import com.example.ui.theme.Win98YellowNote
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  currentUser: UserAccount,
  snapshot: AppDatabaseSnapshot,
  visibleCustomers: List<Customer>,
  visibleOrders: List<Order>,
  allowedSections: List<NavSection>,
  onNavigate: (NavSection) -> Unit,
) {
  val totalProducts = snapshot.products.size
  val totalCustomers = visibleCustomers.size
  val totalDue =
    if (currentUser.role.isCustomerRole) {
      visibleCustomers.firstOrNull()?.due ?: visibleOrders.filter { it.status != "Cancelled" }.sumOf { it.due }
    } else {
      visibleCustomers.sumOf { it.due }
    }
  val activeOrders = visibleOrders.filter { it.status != "Cancelled" }
  val pendingCount = activeOrders.count { it.status.equals("Pending", ignoreCase = true) }
  val lowStockProducts = snapshot.products.filter { it.stock <= 10 }.sortedBy { it.stock }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Branding Banner
    Row(
      modifier = Modifier.fillMaxWidth().win98Outset(Win98Silver).padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Win98BrandLogo(size = 60.dp)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "RAFI FOOD PRODUCT",
          style = MaterialTheme.typography.headlineSmall,
          color = Win98Navy,
        )
        Text(
          text = "Sales & Distribution Management System",
          style = MaterialTheme.typography.titleSmall,
          color = Win98Black,
        )
        Text(
          text = "Mosjid para Chuadanga, Chuadanga sadar-7200 • +880 1756144900",
          style = MaterialTheme.typography.bodySmall,
          color = Win98DarkGray,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Win98StatusBadge(
            text = "${currentUser.role.code} (${currentUser.userCode.ifBlank { currentUser.username }})",
            textColor = Win98Info,
            bgColor = Win98InfoBg,
          )
          Win98StatusBadge(
            text = if (snapshot.isConnected) "RTDB LIVE" else "OFFLINE",
            textColor = if (snapshot.isConnected) Win98Success else Win98Danger,
            bgColor = if (snapshot.isConnected) Win98SuccessBg else Win98DangerBg,
          )
        }
      }
    }

    // Role-Aware KPI Cards
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      maxItemsInEachRow = 4,
    ) {
      if (currentUser.role.isCustomerRole) {
        KpiCard(
          title = "Your Total Due",
          value = Formatters.formatCurrency(totalDue),
          subtitle = "Active balance payable",
          icon = Icons.Default.AccountBalanceWallet,
          accent = Win98Danger,
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          title = "Your Orders",
          value = activeOrders.size.toString(),
          subtitle = "$pendingCount pending",
          icon = Icons.Default.ReceiptLong,
          accent = Win98Navy,
          modifier = Modifier.weight(1f),
        )
      } else {
        KpiCard(
          title = "Total Products",
          value = totalProducts.toString(),
          subtitle = "${lowStockProducts.size} low stock (≤10)",
          icon = Icons.Default.Inventory2,
          accent = Win98Navy,
          modifier = Modifier.weight(1f),
          onClick =
            if (NavSection.PRODUCTS in allowedSections) {
              { onNavigate(NavSection.PRODUCTS) }
            } else null,
        )
        KpiCard(
          title = "Total Customers",
          value = totalCustomers.toString(),
          subtitle = "Scope: ${currentUser.role.code}",
          icon = Icons.Default.People,
          accent = Win98Success,
          modifier = Modifier.weight(1f),
          onClick =
            if (NavSection.CUSTOMERS in allowedSections) {
              { onNavigate(NavSection.CUSTOMERS) }
            } else null,
        )
        KpiCard(
          title = "Total Due",
          value = Formatters.formatCurrency(totalDue),
          subtitle = "Market outstanding",
          icon = Icons.Default.AccountBalanceWallet,
          accent = Win98Danger,
          modifier = Modifier.weight(1f),
          onClick =
            if (NavSection.SALES_DUE_REPORT in allowedSections) {
              { onNavigate(NavSection.SALES_DUE_REPORT) }
            } else null,
        )
        KpiCard(
          title = "Pending Orders",
          value = pendingCount.toString(),
          subtitle = "Total active: ${activeOrders.size}",
          icon = Icons.Default.LocalShipping,
          accent = Win98Warning,
          modifier = Modifier.weight(1f),
          onClick =
            if (NavSection.ORDER_HISTORY in allowedSections) {
              { onNavigate(NavSection.ORDER_HISTORY) }
            } else null,
        )
      }
    }

    // Quick Actions
    Win98GroupBox(title = "Quick Actions") {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (NavSection.ORDER_ENTRY in allowedSections) {
          Win98Button(
            text = "New Order",
            icon = Icons.Default.ShoppingCart,
            onClick = { onNavigate(NavSection.ORDER_ENTRY) },
            modifier = Modifier.testTag("dash_new_order_btn"),
          )
        }
        if (NavSection.ORDER_HISTORY in allowedSections) {
          Win98Button(
            text = "Order History",
            icon = Icons.Default.ReceiptLong,
            onClick = { onNavigate(NavSection.ORDER_HISTORY) },
            modifier = Modifier.testTag("dash_orders_btn"),
          )
        }
        if (NavSection.CUSTOMERS in allowedSections) {
          Win98Button(
            text = "Customers",
            icon = Icons.Default.People,
            onClick = { onNavigate(NavSection.CUSTOMERS) },
            modifier = Modifier.testTag("dash_customers_btn"),
          )
        }
        if (NavSection.DELIVERY_SUMMARY in allowedSections) {
          Win98Button(
            text = "Delivery Summary",
            icon = Icons.Default.LocalShipping,
            onClick = { onNavigate(NavSection.DELIVERY_SUMMARY) },
            modifier = Modifier.testTag("dash_delivery_btn"),
          )
        }
        if (NavSection.SALES_DUE_REPORT in allowedSections) {
          Win98Button(
            text = "Sales & Due Report",
            icon = Icons.Default.Assessment,
            onClick = { onNavigate(NavSection.SALES_DUE_REPORT) },
            modifier = Modifier.testTag("dash_sales_report_btn"),
          )
        }
        if (NavSection.STOCK_REPORT in allowedSections) {
          Win98Button(
            text = "Stock Report",
            icon = Icons.Default.Inventory2,
            onClick = { onNavigate(NavSection.STOCK_REPORT) },
            modifier = Modifier.testTag("dash_stock_report_btn"),
          )
        }
      }
    }

    // Recent Orders
    Win98GroupBox(title = "Recent Orders (${activeOrders.take(5).size})") {
      if (activeOrders.isEmpty()) {
        Text(
          text = "No active orders in your scope yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = Win98DarkGray,
        )
      } else {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          activeOrders.take(5).forEachIndexed { idx, o ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                  .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${o.invoiceNo} • ${o.customerShopName.ifBlank { o.customerName }}",
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = Win98Black,
                )
                Text(
                  text = "${o.orderDate} • ${o.customerType} • By: ${o.entryByName.ifBlank { o.entryBy }}",
                  fontSize = 11.sp,
                  color = Win98DarkGray,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = Formatters.formatCurrency(o.netTotal),
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = Win98Navy,
                )
                val (tc, bc) =
                  when (o.status) {
                    "Delivered" -> Win98Success to Win98SuccessBg
                    "Accepted" -> Win98Info to Win98InfoBg
                    else -> Win98Warning to Win98WarningBg
                  }
                Win98StatusBadge(text = o.status, textColor = tc, bgColor = bc)
              }
            }
          }
        }
      }
    }

    // Low Stock Alert for Staff
    if (!currentUser.role.isCustomerRole && lowStockProducts.isNotEmpty()) {
      Win98GroupBox(title = "Low Stock Alert (≤ 10 units)") {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(Win98YellowNote)
              .border(1.dp, Win98Warning)
              .padding(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          lowStockProducts.take(6).forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Win98Warning,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "${p.code} ${p.name} (${p.weight})",
                fontSize = 12.sp,
                color = Win98Black,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "Stock: ${p.stock}",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Win98Danger,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Column(
    modifier =
      modifier
        .win98Outset(Win98Silver)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(10.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(28.dp).background(accent).padding(4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = title, tint = Win98White, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.width(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = Win98Black,
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = value,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold,
      color = accent,
    )
    Text(
      text = subtitle,
      fontSize = 11.sp,
      color = Win98DarkGray,
    )
  }
}
