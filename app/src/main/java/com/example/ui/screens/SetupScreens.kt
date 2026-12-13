package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DiscountSlab
import com.example.model.NamedSettingItem
import com.example.model.QuarterlyIncentiveSettings
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.Win98Button
import com.example.ui.components.Win98GroupBox
import com.example.ui.components.Win98Modal
import com.example.ui.components.Win98StatusBadge
import com.example.ui.components.Win98TextField
import com.example.ui.components.win98Inset
import com.example.ui.theme.Win98Black
import com.example.ui.theme.Win98Danger
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Info
import com.example.ui.theme.Win98InfoBg
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@Composable
fun CategorySetupScreen(
  categories: List<NamedSettingItem>,
  onAdd: (String) -> Unit,
  onUpdate: (String, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  var newName by remember { mutableStateOf("") }
  var editing by remember { mutableStateOf<NamedSettingItem?>(null) }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Category Setup", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    Win98GroupBox(title = "Add New Category") {
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = newName,
          onValueChange = { newName = it },
          label = "Category Name",
          placeholder = "e.g. Chanachur, Biscuit, Chips",
          modifier = Modifier.weight(1f),
        )
        Win98Button(
          text = "Add",
          icon = Icons.Default.Add,
          onClick = {
            if (newName.isNotBlank()) {
              onAdd(newName.trim())
              newName = ""
            }
          },
          modifier = Modifier.testTag("add_category_btn"),
        )
      }
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (categories.isEmpty()) {
        Text("No categories configured.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        categories.forEachIndexed { idx, item ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${idx + 1}. ${item.name}", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Win98Button("", icon = Icons.Default.Edit, onClick = { editing = item }, compact = true)
            Spacer(Modifier.width(4.dp))
            Win98Button("", icon = Icons.Default.Delete, tint = Win98Danger, onClick = { onDelete(item.id) }, compact = true)
          }
        }
      }
    }
  }

  editing?.let { item ->
    var draft by remember(item) { mutableStateOf(item.name) }
    Win98Modal(
      title = "Edit Category",
      onDismiss = { editing = null },
      footer = {
        Win98Button("Cancel", onClick = { editing = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Save",
          onClick = {
            if (draft.isNotBlank()) {
              onUpdate(item.id, draft.trim())
              editing = null
            }
          },
          compact = true,
        )
      },
    ) {
      Win98TextField(value = draft, onValueChange = { draft = it }, label = "Category Name")
    }
  }
}

@Composable
fun WeightSetupScreen(
  weights: List<NamedSettingItem>,
  onAdd: (String) -> Unit,
  onUpdate: (String, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  var rawInput by remember { mutableStateOf("") }
  var editing by remember { mutableStateOf<NamedSettingItem?>(null) }

  val previewLabel = remember(rawInput) { Formatters.formatWeightLabel(rawInput) }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Weight Setup (Bengali Format Helper)", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    Win98GroupBox(title = "Add Weight Option") {
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = rawInput,
          onValueChange = { rawInput = it },
          label = "Weight (e.g. 500gm, 1kg, ১০০ গ্রাম)",
          placeholder = "Type 100g, 500gm, 1kg...",
          modifier = Modifier.weight(1f),
        )
        Win98Button(
          text = "Add",
          icon = Icons.Default.Add,
          onClick = {
            if (previewLabel.isNotBlank()) {
              onAdd(previewLabel)
              rawInput = ""
            }
          },
          modifier = Modifier.testTag("add_weight_btn"),
        )
      }
      if (previewLabel.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text("Formatted Preview: $previewLabel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Win98Navy)
      }
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (weights.isEmpty()) {
        Text("No weights configured.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        weights.forEachIndexed { idx, item ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${idx + 1}. ${item.name}", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Win98Button("", icon = Icons.Default.Edit, onClick = { editing = item }, compact = true)
            Spacer(Modifier.width(4.dp))
            Win98Button("", icon = Icons.Default.Delete, tint = Win98Danger, onClick = { onDelete(item.id) }, compact = true)
          }
        }
      }
    }
  }

  editing?.let { item ->
    var draft by remember(item) { mutableStateOf(item.name) }
    Win98Modal(
      title = "Edit Weight",
      onDismiss = { editing = null },
      footer = {
        Win98Button("Cancel", onClick = { editing = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Save",
          onClick = {
            val formatted = Formatters.formatWeightLabel(draft)
            if (formatted.isNotBlank()) {
              onUpdate(item.id, formatted)
              editing = null
            }
          },
          compact = true,
        )
      },
    ) {
      Win98TextField(value = draft, onValueChange = { draft = it }, label = "Weight Label")
    }
  }
}

@Composable
fun SpecialDiscountSetupScreen(
  slabs: List<DiscountSlab>,
  onSaveSlab: (DiscountSlab) -> Unit,
  onDeleteSlab: (String) -> Unit,
) {
  var minText by remember { mutableStateOf("") }
  var maxText by remember { mutableStateOf("") }
  var pctText by remember { mutableStateOf("") }
  var editing by remember { mutableStateOf<DiscountSlab?>(null) }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("Special Retailer Discount Setup", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
    Text(
      "Applies automatically on Order Entry when Retailer has Special = Yes.",
      fontSize = 12.sp,
      color = Win98DarkGray,
    )

    Win98GroupBox(title = "Add Discount Slab") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = minText,
          onValueChange = { minText = it },
          label = "Min Amount (৳)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = maxText,
          onValueChange = { maxText = it },
          label = "Max Amount (0=∞)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = pctText,
          onValueChange = { pctText = it },
          label = "Discount %",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(Modifier.height(8.dp))
      Win98Button(
        text = "Add Slab",
        icon = Icons.Default.Add,
        onClick = {
          val min = Formatters.safeDouble(minText)
          val max = Formatters.safeDouble(maxText)
          val pct = Formatters.safeDouble(pctText)
          if (pct > 0) {
            onSaveSlab(DiscountSlab(min = min, max = max, percent = pct))
            minText = ""
            maxText = ""
            pctText = ""
          }
        },
        modifier = Modifier.testTag("add_discount_slab_btn"),
      )
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (slabs.isEmpty()) {
        Text("No discount slabs configured.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        slabs.forEachIndexed { idx, slab ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  "${Formatters.formatCurrency(slab.min)} - " +
                    if (slab.max <= 0.0) "Unlimited" else Formatters.formatCurrency(slab.max),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
              )
              Text("Discount: ${slab.percent}%", fontSize = 12.sp, color = Win98Navy)
            }
            Win98Button("", icon = Icons.Default.Edit, onClick = { editing = slab }, compact = true)
            Spacer(Modifier.width(4.dp))
            Win98Button("", icon = Icons.Default.Delete, tint = Win98Danger, onClick = { onDeleteSlab(slab.id) }, compact = true)
          }
        }
      }
    }
  }

  editing?.let { slab ->
    var eMin by remember(slab) { mutableStateOf(slab.min.toString()) }
    var eMax by remember(slab) { mutableStateOf(slab.max.toString()) }
    var ePct by remember(slab) { mutableStateOf(slab.percent.toString()) }
    Win98Modal(
      title = "Edit Discount Slab",
      onDismiss = { editing = null },
      footer = {
        Win98Button("Cancel", onClick = { editing = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Save",
          onClick = {
            onSaveSlab(
              slab.copy(
                min = Formatters.safeDouble(eMin),
                max = Formatters.safeDouble(eMax),
                percent = Formatters.safeDouble(ePct),
              )
            )
            editing = null
          },
          compact = true,
        )
      },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = eMin, onValueChange = { eMin = it }, label = "Min Amount", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Win98TextField(value = eMax, onValueChange = { eMax = it }, label = "Max Amount (0 = Unlimited)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Win98TextField(value = ePct, onValueChange = { ePct = it }, label = "Discount %", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
      }
    }
  }
}

@Composable
fun SalaryAndTargetSetupScreen(
  users: List<UserAccount>,
  quarterlyIncentive: QuarterlyIncentiveSettings,
  onSaveQuarterlyIncentive: (QuarterlyIncentiveSettings) -> Unit,
  onSaveUserSalaryAndTargets: (
    userId: String,
    target: Double,
    basic: Double,
    ta: Double,
    da: Double,
    q1: Double,
    q2: Double,
    q3: Double,
    q4: Double,
  ) -> Unit,
) {
  var seInc by remember(quarterlyIncentive) { mutableStateOf(quarterlyIncentive.se.toString()) }
  var asmInc by remember(quarterlyIncentive) { mutableStateOf(quarterlyIncentive.asm.toString()) }
  var rsmInc by remember(quarterlyIncentive) { mutableStateOf(quarterlyIncentive.rsm.toString()) }
  var editingUser by remember { mutableStateOf<UserAccount?>(null) }

  val salesStaff =
    remember(users) {
      users.filter { it.role in listOf(UserRole.RSM, UserRole.ASM, UserRole.SE) }
    }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text("Salary, Monthly & Quarterly Target Setup", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    Win98GroupBox(title = "Quarterly Incentive Amounts (Earned when Quarterly Achievement ≥ 100%)") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = seInc,
          onValueChange = { seInc = it },
          label = "SE Incentive (৳)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = asmInc,
          onValueChange = { asmInc = it },
          label = "ASM Incentive (৳)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = rsmInc,
          onValueChange = { rsmInc = it },
          label = "RSM Incentive (৳)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(Modifier.height(8.dp))
      Win98Button(
        text = "Save Quarterly Incentives",
        icon = Icons.Default.Save,
        onClick = {
          onSaveQuarterlyIncentive(
            QuarterlyIncentiveSettings(
              se = Formatters.safeDouble(seInc),
              asm = Formatters.safeDouble(asmInc),
              rsm = Formatters.safeDouble(rsmInc),
            )
          )
        },
        modifier = Modifier.testTag("save_quarterly_incentive_btn"),
      )
    }

    Win98GroupBox(title = "Sales Staff Salary & Target Configuration (${salesStaff.size})") {
      Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
        if (salesStaff.isEmpty()) {
          Text("No RSM/ASM/SE staff found.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
        } else {
          salesStaff.forEachIndexed { idx, u ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                  .padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Text("${u.userCode} • ${u.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Black)
                  Win98StatusBadge(text = u.role.code, textColor = Win98Info, bgColor = Win98InfoBg)
                }
                Text(
                  text =
                    "Monthly Target: ${Formatters.formatCurrency(u.target)} | " +
                      "Basic: ${Formatters.formatCurrency(u.basicSalary)} | TA: ${Formatters.formatCurrency(u.ta)} | DA: ${Formatters.formatCurrency(u.da)}",
                  fontSize = 11.sp,
                  color = Win98Black,
                )
                Text(
                  text =
                    "Q1: ${Formatters.formatCurrency(u.q1Target)} • Q2: ${Formatters.formatCurrency(u.q2Target)} • " +
                      "Q3: ${Formatters.formatCurrency(u.q3Target)} • Q4: ${Formatters.formatCurrency(u.q4Target)}",
                  fontSize = 11.sp,
                  color = Win98DarkGray,
                )
              }
              Win98Button(
                text = "Edit",
                icon = Icons.Default.Edit,
                onClick = { editingUser = u },
                compact = true,
              )
            }
          }
        }
      }
    }
  }

  editingUser?.let { u ->
    var mTarget by remember(u) { mutableStateOf(u.target.toString()) }
    var basic by remember(u) { mutableStateOf(u.basicSalary.toString()) }
    var ta by remember(u) { mutableStateOf(u.ta.toString()) }
    var da by remember(u) { mutableStateOf(u.da.toString()) }
    var q1 by remember(u) { mutableStateOf(u.q1Target.toString()) }
    var q2 by remember(u) { mutableStateOf(u.q2Target.toString()) }
    var q3 by remember(u) { mutableStateOf(u.q3Target.toString()) }
    var q4 by remember(u) { mutableStateOf(u.q4Target.toString()) }

    Win98Modal(
      title = "Salary & Targets: ${u.name} (${u.role.code})",
      onDismiss = { editingUser = null },
      footer = {
        Win98Button("Cancel", onClick = { editingUser = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Save Changes",
          onClick = {
            onSaveUserSalaryAndTargets(
              u.id,
              Formatters.safeDouble(mTarget),
              Formatters.safeDouble(basic),
              Formatters.safeDouble(ta),
              Formatters.safeDouble(da),
              Formatters.safeDouble(q1),
              Formatters.safeDouble(q2),
              Formatters.safeDouble(q3),
              Formatters.safeDouble(q4),
            )
            editingUser = null
          },
          compact = true,
        )
      },
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = mTarget, onValueChange = { mTarget = it }, label = "Monthly Target (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = basic, onValueChange = { basic = it }, label = "Basic Salary (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = ta, onValueChange = { ta = it }, label = "TA (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = da, onValueChange = { da = it }, label = "DA (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Text("Quarterly Targets", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = q1, onValueChange = { q1 = it }, label = "Q1 (Jan-Mar)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = q2, onValueChange = { q2 = it }, label = "Q2 (Apr-Jun)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Win98TextField(value = q3, onValueChange = { q3 = it }, label = "Q3 (Jul-Sep)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          Win98TextField(value = q4, onValueChange = { q4 = it }, label = "Q4 (Oct-Dec)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
      }
    }
  }
}
