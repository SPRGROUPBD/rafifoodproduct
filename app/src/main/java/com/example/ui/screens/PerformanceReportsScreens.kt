package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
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
import com.example.model.Order
import com.example.model.QuarterlyIncentiveSettings
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.print.InvoiceAndReportPrinter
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
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@Composable
fun SalesmanPerformanceReportScreen(
  currentUser: UserAccount,
  allUsers: List<UserAccount>,
  visibleTeamUsers: List<UserAccount>,
  orders: List<Order>,
  isSeUnderAsm: (UserAccount, String) -> Boolean,
  isSeUnderRsm: (UserAccount, String, List<UserAccount>) -> Boolean,
) {
  val context = LocalContext.current
  var selectedMonth by remember { mutableStateOf(Formatters.currentMonthIso()) }

  val selectableStaff =
    remember(visibleTeamUsers, currentUser) {
      val salesPeople =
        visibleTeamUsers.filter { it.role in listOf(UserRole.SE, UserRole.ASM, UserRole.RSM) }
      if (currentUser.role in listOf(UserRole.ADMIN, UserRole.AC)) {
        salesPeople +
          UserAccount(
            id = "admin",
            userCode = "RFPA00",
            name = "Admin Sales",
            role = UserRole.ADMIN,
          )
      } else {
        salesPeople
      }
    }

  var selectedPersonId by remember(selectableStaff) {
    mutableStateOf(selectableStaff.firstOrNull()?.id ?: "")
  }
  val selectedPerson = selectableStaff.firstOrNull { it.id == selectedPersonId }

  val matchingOrders =
    remember(orders, selectedPerson, selectedMonth, allUsers) {
      if (selectedPerson == null) emptyList()
      else {
        val monthDelivered =
          orders.filter {
            it.status.equals("Delivered", ignoreCase = true) &&
              Formatters.isDateInMonth(it.orderDate, selectedMonth)
          }
        val scopeIds: Set<String> =
          when (selectedPerson.role) {
            UserRole.ADMIN -> setOf("admin", "superadmin")
            UserRole.SE -> setOf(selectedPerson.id)
            UserRole.ASM ->
              allUsers.filter { isSeUnderAsm(it, selectedPerson.id) }.map { it.id }.toSet() +
                selectedPerson.id
            UserRole.RSM ->
              allUsers.filter { isSeUnderRsm(it, selectedPerson.id, allUsers) }.map { it.id }.toSet() +
                selectedPerson.id
            else -> emptySet()
          }
        monthDelivered.filter { o ->
          if (selectedPerson.role == UserRole.ADMIN) {
            o.entryBy == "admin" || o.entryBy == "superadmin" || o.salesRole.equals("ADMIN", ignoreCase = true)
          } else {
            o.entryBy in scopeIds
          }
        }
      }
    }

  val target = selectedPerson?.target ?: 0.0
  val achieved = matchingOrders.sumOf { it.netTotal }
  val collection = matchingOrders.sumOf { it.paid }
  val achPct = if (target > 0) (achieved / target) * 100.0 else 0.0
  val basic = selectedPerson?.basicSalary ?: 0.0
  val ta = selectedPerson?.ta ?: 0.0
  val da = selectedPerson?.da ?: 0.0
  val factor = if (selectedPerson?.role == UserRole.ADMIN) 0.0 else Formatters.calculateSalaryPayoutFactor(achPct)
  val payableSalary = (basic + ta + da) * factor
  val incentive5Pct = if (target > 0 && achPct >= 100.0) achieved * 0.05 else 0.0
  val totalPayout = payableSalary + incentive5Pct

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Salesman Performance & Salary", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      if (selectedPerson != null) {
        Win98Button(
          text = "Print",
          icon = Icons.Default.Print,
          onClick = {
            val orderRows =
              matchingOrders.mapIndexed { idx, o ->
                "<tr><td>${idx + 1}</td><td>${Formatters.escapeHtml(o.invoiceNo)}</td><td>${Formatters.escapeHtml(o.orderDate)}</td><td>${Formatters.escapeHtml(o.customerShopName)}</td><td style='text-align:right;'>${String.format("%.2f", o.netTotal)}</td><td style='text-align:right;'>${String.format("%.2f", o.paid)}</td></tr>"
              }.joinToString("\n")
            val html =
              InvoiceAndReportPrinter.wrapReportHtml(
                title = "Salesman Performance & Salary (${selectedPerson.name})",
                subtitle = "Month: $selectedMonth | Role: ${selectedPerson.role.code}",
                landscape = false,
                bodyHtml =
                  """
                  <table>
                    <tr><th>Target</th><td>৳ ${String.format("%.2f", target)}</td><th>Achieved Sales</th><td>৳ ${String.format("%.2f", achieved)} (${Formatters.formatPercent(achPct)})</td></tr>
                    <tr><th>Total Collection</th><td>৳ ${String.format("%.2f", collection)}</td><th>Basic / TA / DA</th><td>${String.format("%.0f", basic)} / ${String.format("%.0f", ta)} / ${String.format("%.0f", da)}</td></tr>
                    <tr><th>Payout Factor</th><td>${(factor * 100).toInt()}%</td><th>Payable Salary</th><td>৳ ${String.format("%.2f", payableSalary)}</td></tr>
                    <tr><th>5% Target Incentive</th><td>৳ ${String.format("%.2f", incentive5Pct)}</td><th>Total Payout</th><td><strong>৳ ${String.format("%.2f", totalPayout)}</strong></td></tr>
                  </table>
                  <h3>Delivered Orders (${matchingOrders.size})</h3>
                  <table><thead><tr><th>#</th><th>Invoice</th><th>Date</th><th>Shop</th><th>Net (৳)</th><th>Paid (৳)</th></tr></thead><tbody>$orderRows</tbody></table>
                  """,
              )
            InvoiceAndReportPrinter.printHtml(context, "Performance_${selectedPerson.userCode}", html)
          },
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(
        value = selectedMonth,
        onValueChange = { selectedMonth = it },
        label = "Month (YYYY-MM)",
        modifier = Modifier.weight(0.9f),
      )
      Win98Dropdown(
        label = "Salesperson / Manager",
        selectedText = selectedPerson?.let { "${it.userCode} - ${it.name} (${it.role.code})" } ?: "-- None --",
        items = selectableStaff,
        itemLabel = { "${it.userCode} - ${it.name} (${it.role.code})" },
        onSelect = { selectedPersonId = it.id },
        modifier = Modifier.weight(1.4f),
      )
    }

    if (selectedPerson != null) {
      Win98GroupBox(title = "Performance & Salary Summary (${selectedPerson.name})") {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          MetricRow("Monthly Target:", Formatters.formatCurrencyFixed(target))
          MetricRow("Achieved Sales:", "${Formatters.formatCurrencyFixed(achieved)} (${Formatters.formatPercent(achPct)})")
          MetricRow("Total Collection:", Formatters.formatCurrencyFixed(collection))
          MetricRow("Basic / TA / DA:", "${Formatters.formatCurrency(basic)} / ${Formatters.formatCurrency(ta)} / ${Formatters.formatCurrency(da)}")
          MetricRow("Salary Payout Slab:", "${(factor * 100).toInt()}% (≥80%:100%, ≥70%:75%, ≥60%:65%, ≥50%:50%)")
          MetricRow("Payable Salary:", Formatters.formatCurrencyFixed(payableSalary))
          MetricRow("5% Target Incentive (≥100%):", Formatters.formatCurrencyFixed(incentive5Pct))
          MetricRow("Total Payout:", Formatters.formatCurrencyFixed(totalPayout), bold = true)
        }
      }

      Win98GroupBox(title = "Delivered Orders (${matchingOrders.size})") {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          if (matchingOrders.isEmpty()) {
            Text("No delivered orders in $selectedMonth.", color = Win98DarkGray, modifier = Modifier.padding(10.dp))
          } else {
            matchingOrders.forEachIndexed { idx, o ->
              Row(
                modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("${o.invoiceNo} • ${o.customerShopName} (${o.orderDate})", fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("${Formatters.formatCurrency(o.netTotal)} / Paid ${Formatters.formatCurrency(o.paid)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Win98Navy)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun QuarterlyTargetReportScreen(
  allUsers: List<UserAccount>,
  visibleTeamUsers: List<UserAccount>,
  orders: List<Order>,
  quarterlyIncentive: QuarterlyIncentiveSettings,
  isSeUnderAsm: (UserAccount, String) -> Boolean,
  isSeUnderRsm: (UserAccount, String, List<UserAccount>) -> Boolean,
) {
  val context = LocalContext.current
  var yearText by remember { mutableStateOf(Formatters.currentYear().toString()) }
  var selectedQuarter by remember { mutableStateOf(1) }
  val year = yearText.toIntOrNull() ?: Formatters.currentYear()

  data class QRow(
    val user: UserAccount,
    val target: Double,
    val achieved: Double,
    val pct: Double,
    val eligible: Boolean,
    val incentive: Double,
  )

  val rows =
    remember(visibleTeamUsers, allUsers, orders, year, selectedQuarter, quarterlyIncentive) {
      val qOrders =
        orders.filter {
          it.status.equals("Delivered", ignoreCase = true) &&
            Formatters.isDateInQuarter(it.orderDate, year, selectedQuarter)
        }
      visibleTeamUsers
        .filter { it.role in listOf(UserRole.RSM, UserRole.ASM, UserRole.SE) }
        .map { u ->
          val qTarget =
            when (selectedQuarter) {
              1 -> u.q1Target
              2 -> u.q2Target
              3 -> u.q3Target
              else -> u.q4Target
            }
          val scopeIds: Set<String> =
            when (u.role) {
              UserRole.SE -> setOf(u.id)
              UserRole.ASM -> allUsers.filter { isSeUnderAsm(it, u.id) }.map { it.id }.toSet() + u.id
              UserRole.RSM -> allUsers.filter { isSeUnderRsm(it, u.id, allUsers) }.map { it.id }.toSet() + u.id
              else -> emptySet()
            }
          val achieved = qOrders.filter { it.entryBy in scopeIds }.sumOf { it.netTotal }
          val pct = if (qTarget > 0) (achieved / qTarget) * 100.0 else 0.0
          val eligible = qTarget > 0 && pct >= 100.0
          val baseInc =
            when (u.role) {
              UserRole.SE -> quarterlyIncentive.se
              UserRole.ASM -> quarterlyIncentive.asm
              UserRole.RSM -> quarterlyIncentive.rsm
              else -> 0.0
            }
          QRow(u, qTarget, achieved, pct, eligible, if (eligible) baseInc else 0.0)
        }
    }

  val totalTarget = rows.sumOf { it.target }
  val totalAchieved = rows.sumOf { it.achieved }
  val totalIncentive = rows.sumOf { it.incentive }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Quarterly Target Achievement Report", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      Win98Button(
        text = "Print",
        icon = Icons.Default.Print,
        onClick = {
          val htmlRows =
            rows.mapIndexed { idx, r ->
              "<tr><td>${idx + 1}</td><td>${Formatters.escapeHtml(r.user.userCode)}</td><td>${Formatters.escapeHtml(r.user.name)}</td><td>${r.user.role.code}</td><td style='text-align:right;'>${String.format("%.2f", r.target)}</td><td style='text-align:right;'>${String.format("%.2f", r.achieved)}</td><td style='text-align:right;'>${Formatters.formatPercent(r.pct)}</td><td>${if (r.eligible) "Eligible" else "Not Eligible"}</td><td style='text-align:right;'>${String.format("%.2f", r.incentive)}</td></tr>"
            }.joinToString("\n")
          val html =
            InvoiceAndReportPrinter.wrapReportHtml(
              title = "Quarterly Target Report ($year Q$selectedQuarter)",
              subtitle = "Total Target: ৳${String.format("%.2f", totalTarget)} | Achieved: ৳${String.format("%.2f", totalAchieved)} | Incentive: ৳${String.format("%.2f", totalIncentive)}",
              landscape = false,
              bodyHtml =
                """
                <table>
                  <thead><tr><th>#</th><th>Code</th><th>Name</th><th>Role</th><th>Q$selectedQuarter Target</th><th>Achieved</th><th>%</th><th>Status</th><th>Incentive</th></tr></thead>
                  <tbody>$htmlRows</tbody>
                  <tfoot><tr><th colspan="4">Totals</th><th style="text-align:right;">${String.format("%.2f", totalTarget)}</th><th style="text-align:right;">${String.format("%.2f", totalAchieved)}</th><th></th><th></th><th style="text-align:right;">${String.format("%.2f", totalIncentive)}</th></tr></tfoot>
                </table>
                """,
            )
          InvoiceAndReportPrinter.printHtml(context, "Quarterly_Q${selectedQuarter}_$year", html)
        },
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Win98TextField(
        value = yearText,
        onValueChange = { yearText = it },
        label = "Year",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.8f),
      )
      Win98Dropdown(
        label = "Quarter",
        selectedText = "Q$selectedQuarter",
        items = listOf(1 to "Q1 (Jan-Mar)", 2 to "Q2 (Apr-Jun)", 3 to "Q3 (Jul-Sep)", 4 to "Q4 (Oct-Dec)"),
        itemLabel = { it.second },
        onSelect = { selectedQuarter = it.first },
        modifier = Modifier.weight(1.3f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Target: ${Formatters.formatCurrency(totalTarget)}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
      Text("Achieved: ${Formatters.formatCurrency(totalAchieved)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Win98Navy)
      Text("Incentive: ${Formatters.formatCurrency(totalIncentive)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Win98Success)
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      rows.forEachIndexed { idx, r ->
        Row(
          modifier = Modifier.fillMaxWidth().background(if (idx % 2 == 0) Win98White else Win98TableAlt).padding(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text("${r.user.userCode} • ${r.user.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
              Win98StatusBadge(r.user.role.code, Win98Info, Win98InfoBg)
            }
            Text("Target: ${Formatters.formatCurrency(r.target)} | Achieved: ${Formatters.formatCurrency(r.achieved)} (${Formatters.formatPercent(r.pct)})", fontSize = 11.sp, color = Win98DarkGray)
          }
          Column(horizontalAlignment = Alignment.End) {
            Win98StatusBadge(
              text = if (r.eligible) "ELIGIBLE" else "INELIGIBLE",
              textColor = if (r.eligible) Win98Success else Win98Danger,
              bgColor = if (r.eligible) Win98SuccessBg else Win98DangerBg,
            )
            Text("Incentive: ${Formatters.formatCurrency(r.incentive)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Win98Navy)
          }
        }
      }
    }
  }
}

@Composable
fun AchievementReportScreen(
  currentUser: UserAccount,
  allUsers: List<UserAccount>,
  visibleTeamUsers: List<UserAccount>,
  orders: List<Order>,
  isAsmUnderRsm: (UserAccount, String) -> Boolean,
  isSeUnderAsm: (UserAccount, String) -> Boolean,
) {
  val context = LocalContext.current
  var selectedMonth by remember { mutableStateOf(Formatters.currentMonthIso()) }

  val monthDelivered =
    remember(orders, selectedMonth) {
      orders.filter {
        it.status.equals("Delivered", ignoreCase = true) &&
          Formatters.isDateInMonth(it.orderDate, selectedMonth)
      }
    }

  val rsms = remember(visibleTeamUsers) { visibleTeamUsers.filter { it.role == UserRole.RSM } }
  val asms = remember(visibleTeamUsers) { visibleTeamUsers.filter { it.role == UserRole.ASM } }
  val ses = remember(visibleTeamUsers) { visibleTeamUsers.filter { it.role == UserRole.SE } }

  fun statsForIds(ids: Set<String>): Pair<Double, Double> {
    val list = monthDelivered.filter { it.entryBy in ids }
    return list.sumOf { it.netTotal } to list.sumOf { it.paid }
  }

  val adminOrders =
    remember(monthDelivered) {
      monthDelivered.filter { it.entryBy == "admin" || it.entryBy == "superadmin" || it.salesRole.equals("ADMIN", ignoreCase = true) }
    }

  val grandNet = monthDelivered.sumOf { it.netTotal }
  val grandCollection = monthDelivered.sumOf { it.paid }
  val grandTarget =
    ses.sumOf { it.target }.let { seSum ->
      if (seSum > 0) seSum else visibleTeamUsers.sumOf { it.target }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Hierarchical Achievement Report", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      Win98Button(
        text = "Print Landscape",
        icon = Icons.Default.Print,
        onClick = {
          val rowsHtml = StringBuilder()
          rsms.forEach { rsm ->
            val rsmAsms = asms.filter { isAsmUnderRsm(it, rsm.id) }
            val rsmSeIds = rsmAsms.flatMap { asm -> ses.filter { isSeUnderAsm(it, asm.id) }.map { it.id } }.toSet() + rsm.id
            val (rNet, rCol) = statsForIds(rsmSeIds)
            val rPct = if (rsm.target > 0) rNet / rsm.target * 100 else 0.0
            rowsHtml.append("<tr style='background:#dceefb;font-weight:bold;'><td>RSM: ${Formatters.escapeHtml(rsm.name)}</td><td>${Formatters.escapeHtml(rsm.region)}</td><td style='text-align:right;'>${String.format("%.2f", rsm.target)}</td><td style='text-align:right;'>${String.format("%.2f", rNet)}</td><td style='text-align:right;'>${Formatters.formatPercent(rPct)}</td><td style='text-align:right;'>${String.format("%.2f", rCol)}</td></tr>")
            rsmAsms.forEach { asm ->
              val asmSes = ses.filter { isSeUnderAsm(it, asm.id) }
              val (aNet, aCol) = statsForIds(asmSes.map { it.id }.toSet() + asm.id)
              val aPct = if (asm.target > 0) aNet / asm.target * 100 else 0.0
              rowsHtml.append("<tr style='background:#f3f3f3;font-weight:bold;'><td>&nbsp;&nbsp;ASM: ${Formatters.escapeHtml(asm.name)}</td><td>${Formatters.escapeHtml(asm.area)}</td><td style='text-align:right;'>${String.format("%.2f", asm.target)}</td><td style='text-align:right;'>${String.format("%.2f", aNet)}</td><td style='text-align:right;'>${Formatters.formatPercent(aPct)}</td><td style='text-align:right;'>${String.format("%.2f", aCol)}</td></tr>")
              asmSes.forEach { se ->
                val (sNet, sCol) = statsForIds(setOf(se.id))
                val sPct = if (se.target > 0) sNet / se.target * 100 else 0.0
                rowsHtml.append("<tr><td>&nbsp;&nbsp;&nbsp;&nbsp;SE: ${Formatters.escapeHtml(se.name)}</td><td>${Formatters.escapeHtml(se.territory)}</td><td style='text-align:right;'>${String.format("%.2f", se.target)}</td><td style='text-align:right;'>${String.format("%.2f", sNet)}</td><td style='text-align:right;'>${Formatters.formatPercent(sPct)}</td><td style='text-align:right;'>${String.format("%.2f", sCol)}</td></tr>")
              }
            }
          }
          if (currentUser.role in listOf(UserRole.ADMIN, UserRole.AC)) {
            rowsHtml.append("<tr style='background:#fff4ce;font-weight:bold;'><td>Admin Direct Sales</td><td>HQ</td><td style='text-align:right;'>0.00</td><td style='text-align:right;'>${String.format("%.2f", adminOrders.sumOf { it.netTotal })}</td><td style='text-align:right;'>-</td><td style='text-align:right;'>${String.format("%.2f", adminOrders.sumOf { it.paid })}</td></tr>")
          }
          val html =
            InvoiceAndReportPrinter.wrapReportHtml(
              title = "Monthly Hierarchical Achievement Report ($selectedMonth)",
              subtitle = "Grand Target: ৳${String.format("%.2f", grandTarget)} | Grand Net Sales: ৳${String.format("%.2f", grandNet)} | Collection: ৳${String.format("%.2f", grandCollection)}",
              landscape = true,
              bodyHtml =
                """
                <table>
                  <thead><tr><th>Hierarchy / Name</th><th>Zone</th><th>Target (৳)</th><th>Net Sales (৳)</th><th>Achievement %</th><th>Collection (৳)</th></tr></thead>
                  <tbody>$rowsHtml</tbody>
                </table>
                """,
            )
          InvoiceAndReportPrinter.printHtml(context, "Achievement_$selectedMonth", html, landscape = true)
        },
      )
    }

    Win98TextField(
      value = selectedMonth,
      onValueChange = { selectedMonth = it },
      label = "Month (YYYY-MM)",
    )

    Row(
      modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Target: ${Formatters.formatCurrency(grandTarget)}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
      Text("Net Sales: ${Formatters.formatCurrency(grandNet)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Win98Navy)
      Text("Collection: ${Formatters.formatCurrency(grandCollection)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Win98Success)
    }

    if (rsms.isEmpty() && asms.isEmpty() && ses.isEmpty()) {
      Text("No hierarchy staff available in your scope.", color = Win98DarkGray)
    } else {
      rsms.forEach { rsm ->
        val rsmAsms = asms.filter { isAsmUnderRsm(it, rsm.id) }
        val rsmIds = rsmAsms.flatMap { a -> ses.filter { isSeUnderAsm(it, a.id) }.map { it.id } }.toSet() + rsm.id
        val (rNet, rCol) = statsForIds(rsmIds)
        val rPct = if (rsm.target > 0) rNet / rsm.target * 100 else 0.0
        Win98GroupBox(
          title = "RSM: ${rsm.name} (${rsm.region}) — Sales: ${Formatters.formatCurrency(rNet)} (${Formatters.formatPercent(rPct)}) | Coll: ${Formatters.formatCurrency(rCol)}"
        ) {
          rsmAsms.forEach { asm ->
            val asmSes = ses.filter { isSeUnderAsm(it, asm.id) }
            val (aNet, aCol) = statsForIds(asmSes.map { it.id }.toSet() + asm.id)
            val aPct = if (asm.target > 0) aNet / asm.target * 100 else 0.0
            Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White).padding(6.dp)) {
              Text(
                "ASM: ${asm.name} (${asm.area}) • Target: ${Formatters.formatCurrency(asm.target)} • Sales: ${Formatters.formatCurrency(aNet)} (${Formatters.formatPercent(aPct)}) • Coll: ${Formatters.formatCurrency(aCol)}",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Win98Navy,
              )
              asmSes.forEach { se ->
                val (sNet, sCol) = statsForIds(setOf(se.id))
                val sPct = if (se.target > 0) sNet / se.target * 100 else 0.0
                Row(
                  modifier = Modifier.fillMaxWidth().background(Win98TableAlt).padding(horizontal = 8.dp, vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("└ SE: ${se.name} (${se.territory})", fontSize = 11.sp, modifier = Modifier.weight(1f))
                  Text(
                    "T: ${Formatters.formatCurrency(se.target)} | S: ${Formatters.formatCurrency(sNet)} (${Formatters.formatPercent(sPct)}) | C: ${Formatters.formatCurrency(sCol)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
            Spacer(Modifier.height(6.dp))
          }
        }
      }

      if (currentUser.role in listOf(UserRole.ADMIN, UserRole.AC)) {
        Win98GroupBox(title = "Admin Direct Sales") {
          Text(
            "Orders: ${adminOrders.size} • Net Sales: ${Formatters.formatCurrency(adminOrders.sumOf { it.netTotal })} • Collection: ${Formatters.formatCurrency(adminOrders.sumOf { it.paid })}",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun MetricRow(label: String, value: String, bold: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, fontSize = 12.sp, color = Win98Black, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    Text(value, fontSize = 12.sp, color = if (bold) Win98Navy else Win98Black, fontWeight = FontWeight.Bold)
  }
}
