package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NamedSettingItem
import com.example.model.Product
import com.example.model.StockHistoryEntry
import com.example.print.InvoiceAndReportPrinter
import com.example.ui.components.Base64OrUrlImage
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
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98SuccessBg
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98White
import com.example.util.Formatters

@Composable
fun ProductManagementScreen(
  products: List<Product>,
  stockHistory: List<StockHistoryEntry>,
  categories: List<NamedSettingItem>,
  weights: List<NamedSettingItem>,
  onSaveProduct: (Product) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onReceiveStock: (Product, Int, String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var editingProduct by remember { mutableStateOf<Product?>(null) }
  var deletingProduct by remember { mutableStateOf<Product?>(null) }
  var showReceiveModal by remember { mutableStateOf(false) }
  var showHistoryModal by remember { mutableStateOf(false) }

  val filtered =
    remember(products, searchQuery) {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) products
      else {
        products.filter {
          it.name.lowercase().contains(q) ||
            it.code.lowercase().contains(q) ||
            it.category.lowercase().contains(q)
        }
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
      Text("Product Management (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Win98Button(
        text = "Add Product",
        icon = Icons.Default.Add,
        onClick = { editingProduct = Product() },
        modifier = Modifier.testTag("add_product_btn"),
      )
      Win98Button(
        text = "Receive Stock",
        icon = Icons.Default.AddBox,
        onClick = { showReceiveModal = true },
        modifier = Modifier.testTag("receive_stock_btn"),
      )
      Win98Button(
        text = "Stock History",
        icon = Icons.Default.History,
        onClick = { showHistoryModal = true },
        modifier = Modifier.testTag("stock_history_btn"),
      )
    }

    Win98TextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = "Search product code, name, or category...",
    )

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      if (filtered.isEmpty()) {
        Text("No products found.", color = Win98DarkGray, modifier = Modifier.padding(12.dp))
      } else {
        filtered.forEachIndexed { idx, p ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Base64OrUrlImage(
              imageData = p.image,
              contentDescription = p.name,
              size = 44.dp,
              fallbackIcon = Icons.Default.Inventory2,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${p.code} • ${p.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Black)
                Win98StatusBadge(
                  text = "Stock: ${p.stock}",
                  textColor = if (p.stock <= 10) Win98Danger else Win98Success,
                  bgColor = if (p.stock <= 10) Win98DangerBg else Win98SuccessBg,
                )
              }
              Text(
                text = "${p.category} • ${p.weight} • MRP: ${Formatters.formatCurrency(p.mrp)}",
                fontSize = 11.sp,
                color = Win98DarkGray,
              )
              Text(
                text =
                  "R: ${Formatters.formatCurrency(p.rPrice)} | D: ${Formatters.formatCurrency(p.dPrice)} | H: ${Formatters.formatCurrency(p.hPrice)}",
                fontSize = 11.sp,
                color = Win98Navy,
                fontWeight = FontWeight.Bold,
              )
            }
            Win98Button("", icon = Icons.Default.Edit, onClick = { editingProduct = p }, compact = true)
            Spacer(Modifier.width(4.dp))
            Win98Button("", icon = Icons.Default.Delete, tint = Win98Danger, onClick = { deletingProduct = p }, compact = true)
          }
        }
      }
    }
  }

  editingProduct?.let { draft ->
    ProductEditModal(
      initial = draft,
      categories = categories,
      weights = weights,
      onDismiss = { editingProduct = null },
      onSave = {
        onSaveProduct(it)
        editingProduct = null
      },
    )
  }

  deletingProduct?.let { target ->
    Win98Modal(
      title = "Confirm Delete Product",
      onDismiss = { deletingProduct = null },
      footer = {
        Win98Button("Cancel", onClick = { deletingProduct = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button(
          "Delete",
          tint = Win98Danger,
          onClick = {
            onDeleteProduct(target.id)
            deletingProduct = null
          },
          compact = true,
        )
      },
    ) {
      Text("Delete product ${target.name} (${target.code})?")
    }
  }

  if (showReceiveModal) {
    ReceiveStockModal(
      products = products,
      onDismiss = { showReceiveModal = false },
      onConfirm = { prod, qty, src ->
        onReceiveStock(prod, qty, src)
        showReceiveModal = false
      },
    )
  }

  if (showHistoryModal) {
    Win98Modal(
      title = "Stock Receive History (${stockHistory.size})",
      onDismiss = { showHistoryModal = false },
      icon = Icons.Default.History,
      footer = { Win98Button("Close", onClick = { showHistoryModal = false }, compact = true) },
    ) {
      if (stockHistory.isEmpty()) {
        Text("No stock history entries yet.", color = Win98DarkGray)
      } else {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          stockHistory.forEachIndexed { idx, h ->
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                  .padding(8.dp)
            ) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${h.productCode} • ${h.productName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("+${h.receivedQty}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Success)
              }
              Text(
                text = "Prev: ${h.previousStock} → New: ${h.updatedStock} | From: ${h.receivedFrom.ifBlank { "Factory" }}",
                fontSize = 11.sp,
                color = Win98Black,
              )
              Text(text = h.date, fontSize = 10.sp, color = Win98DarkGray)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProductEditModal(
  initial: Product,
  categories: List<NamedSettingItem>,
  weights: List<NamedSettingItem>,
  onDismiss: () -> Unit,
  onSave: (Product) -> Unit,
) {
  val context = LocalContext.current
  var code by remember { mutableStateOf(initial.code) }
  var name by remember { mutableStateOf(initial.name) }
  var category by remember { mutableStateOf(initial.category) }
  var weight by remember { mutableStateOf(initial.weight) }
  var mrp by remember { mutableStateOf(if (initial.mrp == 0.0) "" else initial.mrp.toString()) }
  var rPrice by remember { mutableStateOf(if (initial.rPrice == 0.0) "" else initial.rPrice.toString()) }
  var dPrice by remember { mutableStateOf(if (initial.dPrice == 0.0) "" else initial.dPrice.toString()) }
  var hPrice by remember { mutableStateOf(if (initial.hPrice == 0.0) "" else initial.hPrice.toString()) }
  var stock by remember { mutableStateOf(initial.stock.toString()) }
  var image by remember { mutableStateOf(initial.image) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) Formatters.uriToBase64DataUri(context, uri)?.let { image = it }
    }

  Win98Modal(
    title = if (initial.id.isBlank()) "Add Product" else "Edit Product (${initial.code})",
    onDismiss = onDismiss,
    icon = Icons.Default.Inventory2,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        "Save Product",
        onClick = {
          if (code.isBlank() || name.isBlank()) {
            errorMsg = "Product Code and Name are required."
            return@Win98Button
          }
          onSave(
            initial.copy(
              code = code.trim(),
              name = name.trim(),
              category = category.trim(),
              weight = weight.trim(),
              mrp = Formatters.safeDouble(mrp),
              rPrice = Formatters.safeDouble(rPrice),
              dPrice = Formatters.safeDouble(dPrice),
              hPrice = Formatters.safeDouble(hPrice),
              stock = Formatters.safeInt(stock),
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
        Base64OrUrlImage(imageData = image, contentDescription = "Product image", size = 54.dp)
        Win98Button(
          text = "Select Image",
          icon = Icons.Default.Image,
          onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          compact = true,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = code, onValueChange = { code = it }, label = "Product Code *", modifier = Modifier.weight(0.9f))
        Win98TextField(value = name, onValueChange = { name = it }, label = "Product Name *", modifier = Modifier.weight(1.4f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (categories.isNotEmpty()) {
          Win98Dropdown(
            label = "Category",
            selectedText = category,
            items = categories.map { it.name },
            itemLabel = { it },
            onSelect = { category = it },
            modifier = Modifier.weight(1f),
          )
        } else {
          Win98TextField(value = category, onValueChange = { category = it }, label = "Category", modifier = Modifier.weight(1f))
        }
        if (weights.isNotEmpty()) {
          Win98Dropdown(
            label = "Weight",
            selectedText = weight,
            items = weights.map { it.name },
            itemLabel = { it },
            onSelect = { weight = it },
            modifier = Modifier.weight(1f),
          )
        } else {
          Win98TextField(value = weight, onValueChange = { weight = it }, label = "Weight", modifier = Modifier.weight(1f))
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = mrp, onValueChange = { mrp = it }, label = "MRP (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        Win98TextField(value = rPrice, onValueChange = { rPrice = it }, label = "Retailer (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(value = dPrice, onValueChange = { dPrice = it }, label = "Dealer (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        Win98TextField(value = hPrice, onValueChange = { hPrice = it }, label = "Hocker (৳)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        Win98TextField(value = stock, onValueChange = { stock = it }, label = "Stock", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
      }
    }
  }
}

@Composable
private fun ReceiveStockModal(
  products: List<Product>,
  onDismiss: () -> Unit,
  onConfirm: (Product, Int, String) -> Unit,
) {
  var search by remember { mutableStateOf("") }
  var selected by remember { mutableStateOf<Product?>(null) }
  var qtyText by remember { mutableStateOf("") }
  var supplier by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val filtered =
    remember(products, search) {
      val q = search.trim().lowercase()
      if (q.isEmpty()) products
      else products.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
    }

  Win98Modal(
    title = "Receive Stock",
    onDismiss = onDismiss,
    icon = Icons.Default.AddBox,
    footer = {
      Win98Button("Cancel", onClick = onDismiss, compact = true)
      Spacer(Modifier.width(8.dp))
      Win98Button(
        "Update Stock",
        onClick = {
          val prod = selected
          val qty = Formatters.safeInt(qtyText)
          if (prod == null || qty <= 0) {
            errorMsg = "Select a product and enter a valid quantity > 0."
            return@Win98Button
          }
          onConfirm(prod, qty, supplier.trim())
        },
        compact = true,
      )
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (!errorMsg.isNullOrBlank()) {
        Text(errorMsg!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
      Win98TextField(value = search, onValueChange = { search = it }, label = "Search Product", placeholder = "Filter by code or name...")
      Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
        filtered.take(8).forEach { p ->
          val isSel = selected?.id == p.id
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (isSel) Win98Navy else Win98White)
                .clickable { selected = p }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${p.code} • ${p.name} (${p.weight})",
              color = if (isSel) Win98White else Win98Black,
              fontSize = 12.sp,
              fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
            )
            Text(
              text = "Curr: ${p.stock}",
              color = if (isSel) Win98White else Win98DarkGray,
              fontSize = 12.sp,
            )
          }
        }
      }
      selected?.let { p ->
        Text("Selected: ${p.code} ${p.name} (Current Stock: ${p.stock})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = qtyText,
          onValueChange = { qtyText = it },
          label = "Received Qty *",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = supplier,
          onValueChange = { supplier = it },
          label = "Received From (Supplier / Factory)",
          modifier = Modifier.weight(1.4f),
        )
      }
    }
  }
}

@Composable
fun StockReportScreen(products: List<Product>) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  val sorted =
    remember(products, searchQuery) {
      val q = searchQuery.trim().lowercase()
      products
        .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.code.lowercase().contains(q) || it.category.lowercase().contains(q) }
        .sortedBy { it.code }
    }
  val totalUnits = sorted.sumOf { it.stock }
  val totalValue = sorted.sumOf { it.stock * it.rPrice }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Stock Report (FIFO)", style = MaterialTheme.typography.titleMedium, color = Win98Navy)
      Win98Button(
        text = "Print Report",
        icon = Icons.Default.Print,
        onClick = {
          InvoiceAndReportPrinter.printHtml(
            context,
            "RAFI_FOOD_Stock_Report",
            InvoiceAndReportPrinter.buildStockReportHtml(sorted),
          )
        },
        modifier = Modifier.testTag("print_stock_report_btn"),
      )
    }

    Win98TextField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = "Search code, name, category...")

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Total SKU: ${sorted.size}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      Text("Total Units: $totalUnits", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
      Text("Est. Value: ${Formatters.formatCurrency(totalValue)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Success)
    }

    Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
      sorted.forEachIndexed { idx, p ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
              .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${idx + 1}. ${p.code} • ${p.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("${p.category} • ${p.weight} • MRP: ${Formatters.formatCurrency(p.mrp)} • R: ${Formatters.formatCurrency(p.rPrice)}", fontSize = 11.sp, color = Win98DarkGray)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${p.stock} pcs",
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = if (p.stock <= 10) Win98Danger else Win98Success,
            )
            Text(Formatters.formatCurrency(p.stock * p.rPrice), fontSize = 11.sp, color = Win98Navy)
          }
        }
      }
    }
  }
}
