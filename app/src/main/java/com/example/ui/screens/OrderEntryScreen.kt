package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Customer
import com.example.model.DiscountSlab
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.Product
import com.example.model.UserAccount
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
import com.example.ui.theme.Win98DarkGray
import com.example.ui.theme.Win98Navy
import com.example.ui.theme.Win98Success
import com.example.ui.theme.Win98SuccessBg
import com.example.ui.theme.Win98TableAlt
import com.example.ui.theme.Win98White
import com.example.ui.theme.Win98YellowNote
import com.example.util.Formatters

@Composable
fun OrderEntryScreen(
  currentUser: UserAccount,
  products: List<Product>,
  visibleCustomers: List<Customer>,
  existingOrders: List<Order>,
  discountSlabs: List<DiscountSlab>,
  allowOrderEntry: Boolean = true,
  onSaveOrder: (Order, Double, () -> Unit) -> Unit,
) {
  var customerType by remember { mutableStateOf("RETAILER") }
  var customerSearch by remember { mutableStateOf("") }
  var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
  var productSearch by remember { mutableStateOf("") }
  var orderDate by remember { mutableStateOf(Formatters.todayIso()) }
  var paidText by remember { mutableStateOf("0") }
  var qtyModalProduct by remember { mutableStateOf<Product?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val cartItems = remember { mutableStateListOf<OrderItem>() }

  val matchingCustomers =
    remember(visibleCustomers, customerType, customerSearch) {
      val q = customerSearch.trim().lowercase()
      visibleCustomers.filter { c ->
        c.role.equals(customerType, ignoreCase = true) &&
          (q.isEmpty() ||
            c.shopName.lowercase().contains(q) ||
            c.name.lowercase().contains(q) ||
            c.userCode.lowercase().contains(q) ||
            c.mobile.lowercase().contains(q))
      }
    }

  val filteredProducts =
    remember(products, productSearch) {
      val q = productSearch.trim().lowercase()
      if (q.isEmpty()) products
      else products.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
    }

  val grossTotal = cartItems.sumOf { it.lineTotal }
  val specialPct =
    Formatters.calculateSpecialDiscountPercent(grossTotal, selectedCustomer, discountSlabs)
  val specialDiscount = if (specialPct > 0) grossTotal * (specialPct / 100.0) else 0.0
  val netTotal = (grossTotal - specialDiscount).coerceAtLeast(0.0)
  val paidAmount = Formatters.safeDouble(paidText).coerceAtLeast(0.0)
  val dueAmount = (netTotal - paidAmount).coerceAtLeast(0.0)

  fun switchCustomerType(newType: String) {
    customerType = newType
    if (selectedCustomer?.role?.equals(newType, ignoreCase = true) != true) {
      selectedCustomer = null
    }
    // Dynamically switch prices of existing cart items
    for (i in cartItems.indices) {
      val prod = products.firstOrNull { it.id == cartItems[i].id }
      if (prod != null) {
        cartItems[i] = cartItems[i].copy(price = prod.priceForCustomerType(newType))
      }
    }
  }

  fun addOrIncrementCart(product: Product, qty: Int) {
    if (qty <= 0) return
    val unitPrice = product.priceForCustomerType(customerType)
    val idx = cartItems.indexOfFirst { it.id == product.id }
    if (idx >= 0) {
      val existing = cartItems[idx]
      cartItems[idx] = existing.copy(qty = existing.qty + qty, price = unitPrice)
    } else {
      cartItems.add(
        OrderItem(
          id = product.id,
          name = product.name,
          price = unitPrice,
          qty = qty,
          mrp = product.mrp,
          weight = product.weight,
        )
      )
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text("New Sales Order Entry", style = MaterialTheme.typography.titleMedium, color = Win98Navy)

    if (!allowOrderEntry) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(com.example.ui.theme.Win98DangerBg)
            .border(1.dp, Win98Danger)
            .padding(8.dp),
      ) {
        Text(
          text = "New Order Entry is currently paused by Admin.",
          color = Win98Danger,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
        )
      }
    }

    Win98GroupBox(title = "1. Select Customer & Date") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98Dropdown(
          label = "Customer Type",
          selectedText = customerType,
          items = listOf("RETAILER", "DEALER", "HOCKER"),
          itemLabel = { it },
          onSelect = { switchCustomerType(it) },
          modifier = Modifier.weight(1f),
        )
        Win98TextField(
          value = orderDate,
          onValueChange = { orderDate = it },
          label = "Order Date",
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(Modifier.height(8.dp))
      Win98TextField(
        value = customerSearch,
        onValueChange = { customerSearch = it },
        label = "Search $customerType (Shop, Code, Mobile)",
        placeholder = "Type to filter customers...",
      )
      Spacer(Modifier.height(6.dp))
      Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
        if (matchingCustomers.isEmpty()) {
          Text(
            "No matching $customerType customers found in your scope.",
            fontSize = 11.sp,
            color = Win98DarkGray,
            modifier = Modifier.padding(8.dp),
          )
        } else {
          matchingCustomers.take(6).forEach { cust ->
            val isSel = selectedCustomer?.id == cust.id
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(if (isSel) Win98Navy else Win98White)
                  .clickable { selectedCustomer = cust }
                  .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${cust.userCode} • ${cust.shopName.ifBlank { cust.name }}",
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = if (isSel) Win98White else Win98Black,
                )
                Text(
                  text = "Prop: ${cust.name} • Mob: ${cust.mobile} • Prev Due: ${Formatters.formatCurrency(cust.due)}",
                  fontSize = 10.sp,
                  color = if (isSel) Win98White else Win98DarkGray,
                )
              }
              if (cust.isSpecialRetailer) {
                Win98StatusBadge(text = "SPECIAL", textColor = Win98Success, bgColor = Win98SuccessBg)
              }
            }
          }
        }
      }
      selectedCustomer?.let { c ->
        Spacer(Modifier.height(6.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Win98YellowNote)
              .border(1.dp, Win98Navy)
              .padding(6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            "Selected: ${c.shopName.ifBlank { c.name }} (${c.userCode})",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Win98Navy,
          )
          Text(
            "Due: ${Formatters.formatCurrency(c.due)}",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Win98Danger,
          )
        }
      }
    }

    Win98GroupBox(title = "2. Add Products ($customerType Pricing)") {
      Win98TextField(
        value = productSearch,
        onValueChange = { productSearch = it },
        placeholder = "Search products by code or name...",
      )
      Spacer(Modifier.height(6.dp))
      Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
        filteredProducts.take(12).forEachIndexed { idx, prod ->
          val activePrice = prod.priceForCustomerType(customerType)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                .clickable { qtyModalProduct = prod }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Base64OrUrlImage(imageData = prod.image, contentDescription = prod.name, size = 34.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("${prod.code} • ${prod.name} (${prod.weight})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
              Text("MRP: ${Formatters.formatCurrency(prod.mrp)} • Stock: ${prod.stock}", fontSize = 10.sp, color = Win98DarkGray)
            }
            Text(Formatters.formatCurrency(activePrice), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Win98Navy)
            Spacer(Modifier.width(8.dp))
            Win98Button("Add", icon = Icons.Default.Add, onClick = { qtyModalProduct = prod }, compact = true)
          }
        }
      }
    }

    Win98GroupBox(title = "3. Order Cart & Payment (${cartItems.size} items)") {
      if (cartItems.isEmpty()) {
        Text("Cart is empty. Tap any product above to add.", color = Win98DarkGray, fontSize = 12.sp)
      } else {
        Column(modifier = Modifier.fillMaxWidth().win98Inset(Win98White)) {
          cartItems.forEachIndexed { idx, item ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(if (idx % 2 == 0) Win98White else Win98TableAlt)
                  .padding(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${item.name} (${item.weight})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("${Formatters.formatCurrency(item.price)} × ${item.qty} = ${Formatters.formatCurrency(item.lineTotal)}", fontSize = 11.sp, color = Win98Navy)
              }
              Win98Button(
                "",
                icon = Icons.Default.Remove,
                onClick = {
                  if (item.qty > 1) cartItems[idx] = item.copy(qty = item.qty - 1)
                  else cartItems.removeAt(idx)
                },
                compact = true,
              )
              Spacer(Modifier.width(4.dp))
              Text(item.qty.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
              Spacer(Modifier.width(4.dp))
              Win98Button(
                "",
                icon = Icons.Default.Add,
                onClick = { cartItems[idx] = item.copy(qty = item.qty + 1) },
                compact = true,
              )
              Spacer(Modifier.width(4.dp))
              Win98Button(
                "",
                icon = Icons.Default.Delete,
                tint = Win98Danger,
                onClick = { cartItems.removeAt(idx) },
                compact = true,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Win98TextField(
          value = paidText,
          onValueChange = { paidText = it },
          label = "Paid Amount (৳)",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
        )
        Column(
          modifier = Modifier.weight(1.2f).win98Inset(Win98YellowNote).padding(8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          SummaryLine("Gross Total:", Formatters.formatCurrencyFixed(grossTotal))
          if (specialDiscount > 0) {
            SummaryLine("Special Disc ($specialPct%):", "-${Formatters.formatCurrencyFixed(specialDiscount)}", Win98Success)
          }
          SummaryLine("Net Total:", Formatters.formatCurrencyFixed(netTotal), Win98Navy, bold = true)
          SummaryLine("Due:", Formatters.formatCurrencyFixed(dueAmount), Win98Danger, bold = true)
        }
      }

      if (!validationError.isNullOrBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(validationError!!, color = Win98Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }

      Spacer(Modifier.height(10.dp))
      Win98Button(
        text = if (allowOrderEntry) "Save Order" else "Order Entry Paused",
        icon = Icons.Default.Save,
        enabled = allowOrderEntry,
        onClick = {
          val cust = selectedCustomer
          if (cust == null) {
            validationError = "Please select a customer."
            return@Win98Button
          }
          if (cartItems.isEmpty()) {
            validationError = "Please add at least one product to the order."
            return@Win98Button
          }
          validationError = null
          val invoiceNo = Formatters.generateNextInvoiceNo(existingOrders)
          val newOrder =
            Order(
              invoiceNo = invoiceNo,
              customerId = cust.id,
              customerCode = cust.userCode,
              customerName = cust.name,
              customerShopName = cust.shopName.ifBlank { cust.name },
              customerMobile = cust.mobile,
              customerAddress = cust.address,
              customerType = customerType,
              items = cartItems.toList(),
              grossTotal = grossTotal,
              specialDiscount = specialDiscount,
              specialDiscountPercent = specialPct,
              netTotal = netTotal,
              paid = paidAmount,
              due = dueAmount,
              orderDate = orderDate.trim().ifBlank { Formatters.todayIso() },
              status = "Pending",
              entryBy = currentUser.id,
              entryByName = currentUser.name.ifBlank { currentUser.username },
              salesRole = currentUser.role.code,
            )
          onSaveOrder(newOrder, cust.due) {
            cartItems.clear()
            paidText = "0"
            selectedCustomer = null
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("save_order_btn"),
      )
    }
  }

  qtyModalProduct?.let { prod ->
    var qtyInput by remember(prod) { mutableStateOf("1") }
    val activePrice = prod.priceForCustomerType(customerType)
    fun commit() {
      val q = Formatters.safeInt(qtyInput)
      if (q > 0) addOrIncrementCart(prod, q)
      qtyModalProduct = null
    }
    Win98Modal(
      title = "Add to Order: ${prod.name}",
      onDismiss = { qtyModalProduct = null },
      icon = Icons.Default.ShoppingCart,
      footer = {
        Win98Button("Cancel", onClick = { qtyModalProduct = null }, compact = true)
        Spacer(Modifier.width(8.dp))
        Win98Button("Add Item", onClick = { commit() }, compact = true)
      },
    ) {
      Text("${prod.code} • ${prod.weight} • Stock: ${prod.stock}", fontSize = 12.sp, color = Win98DarkGray)
      Text("$customerType Price: ${Formatters.formatCurrency(activePrice)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win98Navy)
      Spacer(Modifier.height(8.dp))
      Win98TextField(
        value = qtyInput,
        onValueChange = { qtyInput = it },
        label = "Quantity",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
      )
    }
  }
}

@Composable
private fun SummaryLine(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = Win98Black,
  bold: Boolean = false,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, fontSize = 11.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = valueColor)
  }
}
