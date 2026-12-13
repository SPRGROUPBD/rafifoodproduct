package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CommissionSettings
import com.example.model.Order
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.print.InvoiceAndReportPrinter
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98Dropdown
import com.example.ui.components.Win98GroupBox
import com.example.ui.components.Win98Modal
import com.example.ui.components.Win98StatusBadge
import com.example.ui.components.Win98TextField
import com.example.ui.components.win98Inset
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98Danger
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98Warning
import com.example.ui.theme.Win98WarningBg
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@Composable
fun DeliverySummaryReportScreen(
  orders: List<Order>,
  users: List<UserAccount>,
) {
  val context = LocalContext.current
  var fromDate by remember { mutableStateOf("") }
  var toDate by remember { mutableStateOf("") }
  var selectedSeId by remember { mutableStateOf("ALL") }
  var pickupModalDate by remember { mutableStateOf<Pair<String, List<Order>>?>(null) }

  val seList = remember(users) { users.filter { it.role == UserRole.SE } }

  val dateFiltered =
    remember(orders, fromDate, toDate, selectedSeId) {
      orders.filter { o ->
        !o.status.equals("Cancelled", ignoreCase = true) &&
          (fromDate.isBlank() && toDate.isBlank() ||
            Formatters.isDateInRange(o.orderDate, fromDate, toDate)) &&
          (selectedSeId == "ALL" || o.entryBy == selectedSeId)
      }
    }

  val nonPendingByDate =
    remember(dateFiltered) {
      dateFiltered
        .filter { !it.status.equals("Pending", ignoreCase = true) }
        .groupBy { Formatters.normalizeDateYmd(it.orderDate).ifBlank { oDateFallback(it.orderDate) } }
        .toSortedMap(compareByDescending { it })
    }

  val pendingOrders =
    remember(dateFiltered) {
      dateFiltered.filter { it.status.equals("Pending", ignoreCase = true) }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Delivery Summary Report", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    Win98GroupBox(title = "Filter") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = fromDate, onValueChange = { fromDate = it }, label = "From (YYYY-MM-DD)", modifier = Modifier.weight(1f))
        Win98TextField(value = toDate, onValueChange = { toDate = it }, label = "To (YYYY-MM-DD)", modifier = Modifier.weight(1f))
      }
      Spacer(Modifier.height(6.dp))
      val seName =
        if (selectedSeId == "ALL") "ALL SEs"
        else seList.firstOrNull { it.id == selectedSeId }?.name ?: selectedSeId
      Win98Dropdown(
        label = "Sales Executive",
        selectedText = seName,
        items = listOf(UserAccount(id = "ALL", name = "ALL SEs")) + seList,
        itemLabel = { if (it.id == "ALL") "ALL SEs" else "${it.userCode} - ${it.name}" },
        onSelect = { selectedSeId = it.id },
      )
    }

    Win98GroupBox(title = "Dispatched / Accepted & Delivered by Date") {
      if (nonPendingByDate.isEmpty()) {
        Text("No accepted/delivered orders for this filter.", color = Win98DarkGray)
      } else {
        nonPendingByDate.forEach { (dateKey, dayOrders) ->
          val dayTotal = dayOrders.sumOf { it.netTotal }
          Column(
            modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column {
                Text("Date: $dateKey (${dayOrders.size} invoices)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Navy)
                Text("Total Value: ${Formatters.formatCurrency(dayTotal)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win98Button(
                  text = "Pickup Summary",
                  icon = Icons.Default.Inventory,
                  onClick = { pickupModalDate = dateKey to dayOrders },
                  compact = true,
                )
                Win98Button(
                  text = "Print",
                  icon = Icons.Default.Print,
                  onClick = {
                    val html = buildDeliveryDatePrintHtml(dateKey, dayOrders)
                    InvoiceAndReportPrinter.printHtml(context, "Delivery_$dateKey", html)
                  },
                  compact = true,
                )
              }
            }
            dayOrders.forEachIndexed { idx, o ->
              Row(
                modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98TableAlt else Win98White).padding(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("${o.invoiceNo} • ${o.customerShopName}", fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("${o.status} • ${Formatters.formatCurrency(o.netTotal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          Spacer(Modifier.height(6.dp))
        }
      }
    }

    Win98GroupBox(title = "Pending Invoices (${pendingOrders.size})") {
      if (pendingOrders.isEmpty()) {
        Text("No pending invoices.", color = Win98DarkGray)
      } else {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          pendingOrders.forEachIndexed { idx, o ->
            Row(
              modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${o.invoiceNo} • ${o.customerShopName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("${o.orderDate} • ${o.entryByName}", fontSize = 11.sp, color = Win98DarkGray)
              }
              Win98StatusBadge("Pending", Win98Warning, Win98WarningBg)
              Spacer(Modifier.width(8.dp))
              Text(Formatters.formatCurrency(o.netTotal), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
            }
          }
        }
      }
    }
  }

  pickupModalDate?.let { (dateKey, dayOrders) ->
    val productTotals =
      remember(dayOrders) {
        dayOrders
          .flatMap { it.items }
          .groupBy { "${it.name} (${it.weight})" }
          .mapValues { (_, list) -> list.sumOf { it.qty } }
          .toList()
          .sortedBy { it.first }
      }
    Win98Modal(
      title = "Pickup Product Summary ($dateKey)",
      onDismiss = { pickupModalDate = null },
      icon = Icons.Default.Inventory,
      footer = {
        Win98Button(
          text = "Print Pickup",
          icon = Icons.Default.Print,
          onClick = {
            InvoiceAndReportPrinter.printHtml(
              context,
              "Pickup_$dateKey",
              buildDeliveryDatePrintHtml(dateKey, dayOrders),
            )
          },
          compact = true,
        )
        Spacer(Modifier.width(8.dp))
        Win98Button("Close", onClick = { pickupModalDate = null }, compact = true)
      },
    ) {
      Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
        productTotals.forEachIndexed { idx, (label, qty) ->
          Row(
            modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("$qty pcs", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
          }
        }
      }
    }
  }
}

private fun oDateFallback(raw: String): String = raw.ifBlank { "Unknown" }

private fun buildDeliveryDatePrintHtml(dateKey: String, dayOrders: List<Order>): String {
  val pickupRows =
    dayOrders
      .flatMap { it.items }
      .groupBy { "${it.name} (${it.weight})" }
      .mapValues { (_, list) -> list.sumOf { it.qty } }
      .entries
      .sortedBy { it.key }
      .mapIndexed { idx, (name, qty) ->
        "<tr><td>${idx + 1}</td><td>${Formatters.escapeHtml(name)}</td><td style='text-align:center;font-weight:bold;'>$qty</td></tr>"
      }.joinToString("\n")

  val deliveryRows =
    dayOrders.mapIndexed { idx, o ->
      """
      <tr>
        <td>${idx + 1}</td>
        <td>${Formatters.escapeHtml(o.invoiceNo)}</td>
        <td>${Formatters.escapeHtml(o.customerShopName)}</td>
        <td>${Formatters.escapeHtml(o.customerAddress)}</td>
        <td>${Formatters.escapeHtml(o.customerMobile)}</td>
        <td>${Formatters.escapeHtml(o.status)}</td>
        <td style="text-align:right;">${String.format("%.2f", o.netTotal)}</td>
        <td style="text-align:right;">${String.format("%.2f", o.due)}</td>
      </tr>
      """
    }.joinToString("\n")

  return InvoiceAndReportPrinter.wrapReportHtml(
    title = "Delivery & Pickup Summary ($dateKey)",
    subtitle = "Invoices: ${dayOrders.size}",
    landscape = false,
    bodyHtml =
      """
      <h3>Pickup Product Summary</h3>
      <table><thead><tr><th>#</th><th>Product</th><th>Total Qty</th></tr></thead><tbody>$pickupRows</tbody></table>
      <h3>Delivery List</h3>
      <table>
        <thead><tr><th>#</th><th>Invoice</th><th>Shop</th><th>Address</th><th>Mobile</th><th>Status</th><th>Net (৳)</th><th>Due (৳)</th></tr></thead>
        <tbody>$deliveryRows</tbody>
      </table>
      """,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalesAndDueReportScreen(
  orders: List<Order>,
  onShowMessage: (String, Boolean) -> Unit,
) {
  val context = LocalContext.current
  var shopFilter by remember { mutableStateOf("ALL") }
  var searchQuery by remember { mutableStateOf("") }

  val deliveredOrders = remember(orders) { orders.filter { it.status.equals("Delivered", ignoreCase = true) } }
  val shopNames =
    remember(deliveredOrders) {
      listOf("ALL") + deliveredOrders.map { it.customerShopName.ifBlank { it.customerName } }.distinct().sorted()
    }

  val filtered =
    remember(deliveredOrders, shopFilter, searchQuery) {
      val q = searchQuery.trim().lowercase()
      deliveredOrders.filter { o ->
        val shop = o.customerShopName.ifBlank { o.customerName }
        val matchesShop = shopFilter == "ALL" || shop == shopFilter
        val matchesQ =
          q.isEmpty() ||
            o.invoiceNo.lowercase().contains(q) ||
            shop.lowercase().contains(q) ||
            o.customerMobile.lowercase().contains(q)
        matchesShop && matchesQ
      }
    }

  val groupedByCategory =
    remember(filtered) {
      listOf("DEALER", "RETAILER", "HOCKER").map { cat ->
        cat to filtered.filter { it.customerType.equals(cat, ignoreCase = true) }
      }.filter { it.second.isNotEmpty() }
    }

  val grandNet = filtered.sumOf { it.netTotal }
  val grandPaid = filtered.sumOf { it.paid }
  val grandDue = filtered.sumOf { it.due }

  val csvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        try {
          val sb = StringBuilder("\uFEFF")
          sb.append("Category,Invoice No,Date,Shop Name,Customer,Mobile,Net Total,Paid,Due\n")
          filtered.forEach { o ->
            sb.append(
              listOf(
                o.customerType,
                o.invoiceNo,
                o.orderDate,
                o.customerShopName,
                o.customerName,
                o.customerMobile,
                String.format("%.2f", o.netTotal),
                String.format("%.2f", o.paid),
                String.format("%.2f", o.due),
              ).joinToString(",") { Formatters.escapeCsv(it) }
            ).append('\n')
          }
          context.contentResolver.openOutputStream(uri)?.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
          onShowMessage("CSV exported successfully.", false)
        } catch (e: Exception) {
          onShowMessage(e.message ?: "CSV export failed", true)
        }
      }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Sales & Due Report (Delivered)", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98Button(
        text = "Print Report",
        icon = Icons.Default.Print,
        onClick = {
          InvoiceAndReportPrinter.printHtml(
            context,
            "Sales_Due_Report",
            buildSalesDuePrintHtml(groupedByCategory, grandNet, grandPaid, grandDue),
          )
        },
      )
      Win98Button(
        text = "Export CSV (UTF-8)",
        icon = Icons.Default.Download,
        onClick = { csvLauncher.launch("RafiFood_Sales_Due_${Formatters.todayIso()}.csv") },
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = "Search invoice, shop, mobile...", modifier = Modifier.weight(1.2f))
      Win98Dropdown(
        label = null,
        selectedText = shopFilter,
        items = shopNames,
        itemLabel = { it },
        onSelect = { shopFilter = it },
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Grand Net: ${Formatters.formatCurrency(grandNet)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
      Text("Paid: ${Formatters.formatCurrency(grandPaid)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Success)
      Text("Due: ${Formatters.formatCurrency(grandDue)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Danger)
    }

    if (groupedByCategory.isEmpty()) {
      Text("No delivered orders match your filter.", color = Win98DarkGray)
    } else {
      groupedByCategory.forEach { (cat, list) ->
        Win98GroupBox(
          title = "$cat (${list.size}) — Net: ${Formatters.formatCurrency(list.sumOf { it.netTotal })} | Due: ${Formatters.formatCurrency(list.sumOf { it.due })}"
        ) {
          Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
            list.forEachIndexed { idx, o ->
              Row(
                modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${o.invoiceNo} • ${o.customerShopName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  Text("${o.orderDate} • ${o.customerMobile}", fontSize = 10.sp, color = Win98DarkGray)
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("Net: ${Formatters.formatCurrency(o.netTotal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Win98Navy)
                  Text("Paid: ${Formatters.formatCurrency(o.paid)} | Due: ${Formatters.formatCurrency(o.due)}", fontSize = 10.sp, color = if (o.due > 0) Win98Danger else Win98Success)
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun buildSalesDuePrintHtml(
  groups: List<Pair<String, List<Order>>>,
  grandNet: Double,
  grandPaid: Double,
  grandDue: Double,
): String {
  val sections =
    groups.joinToString("\n") { (cat, list) ->
      val rows =
        list.mapIndexed { idx, o ->
          """
          <tr>
            <td>${idx + 1}</td>
            <td>${Formatters.escapeHtml(o.invoiceNo)}</td>
            <td>${Formatters.escapeHtml(o.orderDate)}</td>
            <td>${Formatters.escapeHtml(o.customerShopName)}</td>
            <td style="text-align:right;">${String.format("%.2f", o.netTotal)}</td>
            <td style="text-align:right;">${String.format("%.2f", o.paid)}</td>
            <td style="text-align:right;">${String.format("%.2f", o.due)}</td>
          </tr>
          """
        }.joinToString("\n")
      """
      <h3>$cat</h3>
      <table>
        <thead><tr><th>#</th><th>Invoice</th><th>Date</th><th>Shop</th><th>Net (৳)</th><th>Paid (৳)</th><th>Due (৳)</th></tr></thead>
        <tbody>$rows</tbody>
        <tfoot>
          <tr>
            <th colspan="4" style="text-align:right;">$cat Subtotal:</th>
            <th style="text-align:right;">${String.format("%.2f", list.sumOf { it.netTotal })}</th>
            <th style="text-align:right;">${String.format("%.2f", list.sumOf { it.paid })}</th>
            <th style="text-align:right;">${String.format("%.2f", list.sumOf { it.due })}</th>
          </tr>
        </tfoot>
      </table>
      """
    }
  return InvoiceAndReportPrinter.wrapReportHtml(
    title = "Sales & Due Report",
    subtitle = "Grand Net: ৳${String.format("%.2f", grandNet)} | Paid: ৳${String.format("%.2f", grandPaid)} | Due: ৳${String.format("%.2f", grandDue)}",
    landscape = false,
    bodyHtml = sections,
  )
}

@Composable
fun CommissionReportScreen(
  currentUser: UserAccount,
  orders: List<Order>,
  commissionSettings: CommissionSettings,
  onSaveCommissionSettings: (CommissionSettings) -> Unit,
) {
  var hMin by remember(commissionSettings) { mutableStateOf(commissionSettings.hockerMinVal.toString()) }
  var hPct by remember(commissionSettings) { mutableStateOf(commissionSettings.hockerPct.toString()) }
  var dMin by remember(commissionSettings) { mutableStateOf(commissionSettings.dealerMinVal.toString()) }
  var dPct by remember(commissionSettings) { mutableStateOf(commissionSettings.dealerPct.toString()) }
  var aPct by remember(commissionSettings) { mutableStateOf(commissionSettings.adminPct.toString()) }

  var fromDate by remember { mutableStateOf("") }
  var toDate by remember { mutableStateOf("") }
  var typeFilter by remember { mutableStateOf("ALL") }

  val deliveredInRange =
    remember(orders, fromDate, toDate) {
      orders.filter { o ->
        o.status.equals("Delivered", ignoreCase = true) &&
          (fromDate.isBlank() && toDate.isBlank() || Formatters.isDateInRange(o.orderDate, fromDate, toDate))
      }
    }

  data class CommissionRow(val order: Order, val category: String, val ratePct: Double, val commissionAmt: Double)

  val rows =
    remember(deliveredInRange, commissionSettings, typeFilter) {
      val list = mutableListOf<CommissionRow>()
      deliveredInRange.forEach { o ->
        if (o.customerType == "HOCKER" && o.netTotal >= commissionSettings.hockerMinVal && commissionSettings.hockerPct > 0) {
          list.add(CommissionRow(o, "HOCKER", commissionSettings.hockerPct, o.netTotal * commissionSettings.hockerPct / 100.0))
        }
        if (o.customerType == "DEALER" && o.netTotal >= commissionSettings.dealerMinVal && commissionSettings.dealerPct > 0) {
          list.add(CommissionRow(o, "DEALER", commissionSettings.dealerPct, o.netTotal * commissionSettings.dealerPct / 100.0))
        }
        if ((o.entryBy == "admin" || o.entryBy == "superadmin" || o.salesRole.equals("ADMIN", ignoreCase = true)) && commissionSettings.adminPct > 0) {
          list.add(CommissionRow(o, "ADMIN_SALES", commissionSettings.adminPct, o.netTotal * commissionSettings.adminPct / 100.0))
        }
      }
      if (typeFilter == "ALL") list else list.filter { it.category == typeFilter }
    }

  val totalCommission = rows.sumOf { it.commissionAmt }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Commission Report", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    if (currentUser.role == UserRole.ADMIN || currentUser.role == UserRole.AC) {
      Win98GroupBox(title = "Commission Rules Configuration") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = hMin, onValueChange = { hMin = it }, label = "Hocker Min (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = hPct, onValueChange = { hPct = it }, label = "Hocker %", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = dMin, onValueChange = { dMin = it }, label = "Dealer Min (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = dPct, onValueChange = { dPct = it }, label = "Dealer %", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f))
          Win98TextField(value = aPct, onValueChange = { aPct = it }, label = "Admin Sales %", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.9f))
        }
        Spacer(Modifier.height(8.dp))
        Win98Button(
          text = "Save Rules",
          icon = Icons.Default.Save,
          onClick = {
            onSaveCommissionSettings(
              CommissionSettings(
                hockerMinVal = Formatters.safeDouble(hMin),
                hockerPct = Formatters.safeDouble(hPct),
                dealerMinVal = Formatters.safeDouble(dMin),
                dealerPct = Formatters.safeDouble(dPct),
                adminPct = Formatters.safeDouble(aPct),
              )
            )
          },
          compact = true,
        )
      }
    }

    Win98GroupBox(title = "Filter") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = fromDate, onValueChange = { fromDate = it }, label = "From (YYYY-MM-DD)", modifier = Modifier.weight(1f))
        Win98TextField(value = toDate, onValueChange = { toDate = it }, label = "To (YYYY-MM-DD)", modifier = Modifier.weight(1f))
        Win98Dropdown(
          label = "Type",
          selectedText = typeFilter,
          items = listOf("ALL", "HOCKER", "DEALER", "ADMIN_SALES"),
          itemLabel = { it },
          onSelect = { typeFilter = it },
          modifier = Modifier.weight(1f),
        )
      }
    }

    Text(
      "Eligible Commission Entries: ${rows.size} | Total Commission: ${Formatters.formatCurrencyFixed(totalCommission)}",
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = Win98Navy,
    )

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (rows.isEmpty()) {
        Text("No eligible commission orders for the selected criteria.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        rows.forEachIndexed { idx, r ->
          Row(
            modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${r.order.invoiceNo} • ${r.order.customerShopName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
              Text("${r.order.orderDate} • ${r.category} (${r.ratePct}%)", fontSize = 11.sp, color = Win98DarkGray)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Bill: ${Formatters.formatCurrency(r.order.netTotal)}", fontSize = 11.sp)
              Text("Comm: ${Formatters.formatCurrencyFixed(r.commissionAmt)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Success)
            }
          }
        }
      }
    }
  }
}
