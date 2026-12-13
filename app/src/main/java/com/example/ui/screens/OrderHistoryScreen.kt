package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Order
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.print.InvoiceAndReportPrinter
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Dropdown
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
import com.example.ui.theme.Win98Warning
import com.example.ui.theme.Win98WarningBg
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderHistoryScreen(
  currentUser: UserAccount,
  orders: List<Order>,
  onUpdateStatus: (Order, String) -> Unit,
  onCollectPayment: (Order, Double) -> Unit,
  onDeliverWithReturns: (Order, Map<Int, Int>) -> Unit,
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf("Active (Non-Cancelled)") }
  var collectOrder by remember { mutableStateOf<Order?>(null) }
  var returnOrder by remember { mutableStateOf<Order?>(null) }

  val canManageOrders =
    currentUser.role in listOf(UserRole.ADMIN, UserRole.OPERATOR, UserRole.AC, UserRole.DA)

  val filtered =
    remember(orders, searchQuery, statusFilter) {
      val q = searchQuery.trim().lowercase()
      orders.filter { o ->
        val matchesStatus =
          when (statusFilter) {
            "Active (Non-Cancelled)" -> !o.status.equals("Cancelled", ignoreCase = true)
            "ALL" -> true
            else -> o.status.equals(statusFilter, ignoreCase = true)
          }
        val matchesQ =
          q.isEmpty() ||
            o.invoiceNo.lowercase().contains(q) ||
            o.customerShopName.lowercase().contains(q) ||
            o.customerName.lowercase().contains(q) ||
            o.customerMobile.lowercase().contains(q)
        matchesStatus && matchesQ
      }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Order History (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = "Search invoice, shop, customer...",
        modifier = Modifier.weight(1.3f),
      )
      Win98Dropdown(
        label = null,
        selectedText = statusFilter,
        items = listOf("Active (Non-Cancelled)", "Pending", "Accepted", "Delivered", "Cancelled", "ALL"),
        itemLabel = { it },
        onSelect = { statusFilter = it },
        modifier = Modifier.weight(1f),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (filtered.isEmpty()) {
        Text("No orders match your filter.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        filtered.forEachIndexed { idx, o ->
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("${o.invoiceNo} • ${o.customerShopName.ifBlank { o.customerName }}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Black)
              val (tc, bc) =
                when (o.status) {
                  "Delivered" -> Win98Success to Win98SuccessBg
                  "Accepted" -> Win98Info to Win98InfoBg
                  "Cancelled" -> Win98Danger to Win98DangerBg
                  else -> Win98Warning to Win98WarningBg
                }
              Win98StatusBadge(text = o.status, textColor = tc, bgColor = bc)
            }
            Text(
              text = "${o.orderDate} • ${o.customerType} • Items: ${o.items.sumOf { it.qty }} • Entry: ${o.entryByName.ifBlank { o.entryBy }}",
              fontSize = 11.sp,
              color = Win98DarkGray,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Net: ${Formatters.formatCurrency(o.netTotal)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
              Text("Paid: ${Formatters.formatCurrency(o.paid)}", fontSize = 12.sp, color = Win98Success)
              Text("Due: ${Formatters.formatCurrency(o.due)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Danger)
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Win98Button(
                text = "Print Invoice",
                icon = Icons.Default.Print,
                onClick = {
                  InvoiceAndReportPrinter.printHtml(
                    context,
                    "Invoice_${o.invoiceNo}",
                    InvoiceAndReportPrinter.buildInvoiceHtml(o),
                  )
                },
                compact = true,
              )
              if (canManageOrders && o.status == "Pending") {
                Win98Button(
                  text = "Accept",
                  icon = Icons.Default.CheckCircle,
                  tint = Win98Info,
                  onClick = { onUpdateStatus(o, "Accepted") },
                  compact = true,
                )
              }
              if (canManageOrders && (o.status == "Pending" || o.status == "Accepted")) {
                Win98Button(
                  text = "Deliver / Return",
                  icon = Icons.Default.LocalShipping,
                  tint = Win98Success,
                  onClick = { returnOrder = o },
                  compact = true,
                )
              }
              if (canManageOrders && o.due > 0 && o.status != "Cancelled") {
                Win98Button(
                  text = "Collect",
                  icon = Icons.Default.AttachMoney,
                  tint = Win98Navy,
                  onClick = { collectOrder = o },
                  compact = true,
                )
              }
              if (canManageOrders && o.status in listOf("Pending", "Accepted")) {
                Win98Button(
                  text = "Cancel",
                  icon = Icons.Default.Cancel,
                  tint = Win98Danger,
                  onClick = { onUpdateStatus(o, "Cancelled") },
                  compact = true,
                )
              }
            }
          }
        }
      }
    }
  }

  collectOrder?.let { order ->
    var amountText by remember(order) { mutableStateOf(order.due.toString()) }
    Win98Modal(
      title = "Collect Payment: ${order.invoiceNo}",
      onDismiss = { collectOrder = null },
      icon = Icons.Default.AttachMoney,
      footer = {
        Win98Button("Cancel", onClick = { collectOrder = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Record Collection",
          onClick = {
            val amt = Formatters.safeDouble(amountText)
            if (amt > 0) {
              onCollectPayment(order, amt)
              collectOrder = null
            }
          },
          compact = true,
        )
      },
    ) {
      Text("Shop: ${order.customerShopName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      Text("Net Total: ${Formatters.formatCurrency(order.netTotal)} | Paid: ${Formatters.formatCurrency(order.paid)} | Current Due: ${Formatters.formatCurrency(order.due)}", fontSize = 12.sp)
      Spacer(Modifier.height(8.dp))
      Win98TextField(
        value = amountText,
        onValueChange = { amountText = it },
        label = "Collection Amount (৳)",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      )
    }
  }

  returnOrder?.let { order ->
    val returnQtys = remember(order) { mutableStateMapOf<Int, String>() }
    val previewGross =
      order.items.mapIndexed { idx, item ->
        val ret = Formatters.safeInt(returnQtys[idx]).coerceIn(0, item.qty)
        (item.qty - ret) * item.price
      }.sum()
    val previewDisc = if (order.specialDiscountPercent > 0) previewGross * (order.specialDiscountPercent / 100.0) else 0.0
    val previewNet = (previewGross - previewDisc).coerceAtLeast(0.0)
    val previewDue = (previewNet - order.paid).coerceAtLeast(0.0)

    Win98Modal(
      title = "Delivery & Return Adjustment: ${order.invoiceNo}",
      onDismiss = { returnOrder = null },
      icon = Icons.Default.LocalShipping,
      footer = {
        Win98Button("Cancel", onClick = { returnOrder = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Confirm Delivery",
          tint = Win98Success,
          onClick = {
            val map = order.items.indices.associateWith { idx -> Formatters.safeInt(returnQtys[idx]) }
            onDeliverWithReturns(order, map)
            returnOrder = null
          },
          compact = true,
        )
      },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Enter returned quantity (0 if full delivery) for each item:", fontSize = 12.sp)
        order.items.forEachIndexed { idx, item ->
          Row(
            modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1.4f)) {
              Text("${item.name} (${item.weight})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
              Text("Ordered: ${item.qty} × ${Formatters.formatCurrency(item.price)}", fontSize = 11.sp, color = Win98DarkGray)
            }
            Win98TextField(
              value = returnQtys[idx] ?: "0",
              onValueChange = { returnQtys[idx] = it },
              label = "Return Qty",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(0.8f),
            )
          }
        }
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp)) {
          Text("Updated Gross: ${Formatters.formatCurrencyFixed(previewGross)}", fontSize = 12.sp)
          if (previewDisc > 0) Text("Updated Discount: -${Formatters.formatCurrencyFixed(previewDisc)}", fontSize = 12.sp, color = Win98Success)
          Text("Updated Net: ${Formatters.formatCurrencyFixed(previewNet)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
          Text("Updated Due: ${Formatters.formatCurrencyFixed(previewDue)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Danger)
        }
      }
    }
  }
}
