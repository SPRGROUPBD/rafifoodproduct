package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppControlConfig
import com.example.model.AppDatabaseSnapshot
import com.example.model.CommissionSettings
import com.example.model.Customer
import com.example.model.DiscountSlab
import com.example.model.NamedSettingItem
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.Product
import com.example.model.PushNotificationItem
import com.example.model.QuarterlyIncentiveSettings
import com.example.model.StockHistoryEntry
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.util.Formatters
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "rafi_food_prefs")

class FirebaseRtdbRepository(private val context: Context) {
  companion object {
    const val DEFAULT_RTDB_URL = "https://e-commarcebd-default-rtdb.europe-west1.firebasedatabase.app"
    private val KEY_RTDB_URL = stringPreferencesKey("rtdb_url")
    private val KEY_SEEN_NOTIF_IDS = stringSetPreferencesKey("seen_notification_ids")
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(0, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private val restClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private var rootJson = JSONObject()
  private val lock = Any()

  private val _baseUrl = MutableStateFlow(DEFAULT_RTDB_URL)
  val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

  private val _snapshot = MutableStateFlow(AppDatabaseSnapshot())
  val snapshot: StateFlow<AppDatabaseSnapshot> = _snapshot.asStateFlow()

  private val _seenNotificationIds = MutableStateFlow<Set<String>>(emptySet())
  val seenNotificationIds: StateFlow<Set<String>> = _seenNotificationIds.asStateFlow()

  private val _prefsLoaded = MutableStateFlow(false)
  val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

  private var sseJob: Job? = null

  init {
    scope.launch {
      val prefs = context.dataStore.data.first()
      val savedUrl = prefs[KEY_RTDB_URL]?.trim()?.trimEnd('/')
      if (!savedUrl.isNullOrBlank()) {
        _baseUrl.value = savedUrl
      }
      _seenNotificationIds.value = prefs[KEY_SEEN_NOTIF_IDS] ?: emptySet()
      _prefsLoaded.value = true
      startRealtimeSync()
    }
  }

  suspend fun markNotificationsSeen(ids: Collection<String>) {
    if (ids.isEmpty()) return
    val updated = (_seenNotificationIds.value + ids).toList().takeLast(300).toSet()
    _seenNotificationIds.value = updated
    context.dataStore.edit { it[KEY_SEEN_NOTIF_IDS] = updated }
  }

  suspend fun updateRtdbUrl(newUrl: String) {
    val cleaned = newUrl.trim().trimEnd('/').ifBlank { DEFAULT_RTDB_URL }
    _baseUrl.value = cleaned
    context.dataStore.edit { it[KEY_RTDB_URL] = cleaned }
    startRealtimeSync()
  }

  fun startRealtimeSync() {
    sseJob?.cancel()
    sseJob =
      scope.launch {
        // Immediate REST snapshot fetch first so UI populates rapidly
        fetchFullSnapshotOnce()
        // Keep persistent SSE listener alive for real-time updates
        var backoffMs = 1500L
        while (isActive) {
          try {
            listenSseStream()
            backoffMs = 1500L
          } catch (e: Exception) {
            _snapshot.value =
              _snapshot.value.copy(
                isLoading = false,
                isConnected = false,
                lastError = e.message ?: "Connection interrupted",
              )
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(15000L)
          }
        }
      }
  }

  suspend fun refreshNow() {
    withContext(Dispatchers.IO) { fetchFullSnapshotOnce() }
  }

  private fun fetchFullSnapshotOnce() {
    try {
      val req = Request.Builder().url("${_baseUrl.value}/.json").get().build()
      restClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          _snapshot.value =
            _snapshot.value.copy(
              isLoading = false,
              isConnected = false,
              lastError = "HTTP ${resp.code}: ${resp.message}",
            )
          return
        }
        val body = resp.body?.string().orEmpty()
        synchronized(lock) {
          rootJson =
            if (body.isBlank() || body == "null") JSONObject() else JSONObject(body)
        }
        publishSnapshot(connected = true, error = null)
      }
    } catch (e: Exception) {
      _snapshot.value =
        _snapshot.value.copy(
          isLoading = false,
          isConnected = false,
          lastError = e.message ?: "Unable to connect to Firebase RTDB",
        )
    }
  }

  private fun listenSseStream() {
    val req =
      Request.Builder()
        .url("${_baseUrl.value}/.json")
        .header("Accept", "text/event-stream")
        .get()
        .build()

    httpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IllegalStateException("SSE HTTP ${resp.code}")
      }
      val stream = resp.body?.byteStream() ?: throw IllegalStateException("Empty SSE stream")
      BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
        var currentEvent = ""
        val dataBuilder = StringBuilder()
        while (true) {
          val line = reader.readLine() ?: break
          if (line.startsWith("event:")) {
            currentEvent = line.substringAfter("event:").trim()
          } else if (line.startsWith("data:")) {
            if (dataBuilder.isNotEmpty()) dataBuilder.append('\n')
            dataBuilder.append(line.substringAfter("data:").trim())
          } else if (line.isBlank()) {
            if (currentEvent.isNotEmpty() && dataBuilder.isNotEmpty()) {
              handleSseEvent(currentEvent, dataBuilder.toString())
            }
            currentEvent = ""
            dataBuilder.clear()
          }
        }
      }
    }
  }

  private fun handleSseEvent(event: String, dataStr: String) {
    if (event == "keep-alive" || dataStr == "null" && event != "put") return
    try {
      when (event) {
        "put", "patch" -> {
          val payload = JSONObject(dataStr)
          val path = payload.optString("path", "/")
          val data = payload.opt("data")
          synchronized(lock) {
            if (event == "put") {
              applyPutAtPath(path, data)
            } else {
              applyPatchAtPath(path, data)
            }
          }
          publishSnapshot(connected = true, error = null)
        }
        "cancel", "auth_revoked" -> {
          _snapshot.value =
            _snapshot.value.copy(
              isConnected = false,
              lastError = "Database stream closed ($event)",
            )
        }
      }
    } catch (_: Exception) {
      // Fallback to clean snapshot sync if complex nested path update occurs
      fetchFullSnapshotOnce()
    }
  }

  private fun applyPutAtPath(path: String, data: Any?) {
    if (path == "/" || path.isBlank()) {
      rootJson = (data as? JSONObject) ?: JSONObject()
      return
    }
    val segments = path.trim('/').split('/').filter { it.isNotBlank() }
    if (segments.isEmpty()) return
    var curr = rootJson
    for (i in 0 until segments.lastIndex) {
      val seg = segments[i]
      val next = curr.optJSONObject(seg) ?: JSONObject().also { curr.put(seg, it) }
      curr = next
    }
    val leaf = segments.last()
    if (data == null || data == JSONObject.NULL) {
      curr.remove(leaf)
    } else {
      curr.put(leaf, data)
    }
  }

  private fun applyPatchAtPath(path: String, data: Any?) {
    val patchObj = data as? JSONObject ?: return
    val segments = path.trim('/').split('/').filter { it.isNotBlank() }
    var target = rootJson
    for (seg in segments) {
      val next = target.optJSONObject(seg) ?: JSONObject().also { target.put(seg, it) }
      target = next
    }
    val keys = patchObj.keys()
    while (keys.hasNext()) {
      val key = keys.next()
      val v = patchObj.opt(key)
      if (v == null || v == JSONObject.NULL) {
        target.remove(key)
      } else {
        target.put(key, v)
      }
    }
  }

  private fun publishSnapshot(connected: Boolean, error: String?) {
    val rootCopy = synchronized(lock) { JSONObject(rootJson.toString()) }
    _snapshot.value = parseRootToSnapshot(rootCopy, connected, error)
  }

  private fun parseRootToSnapshot(
    root: JSONObject,
    connected: Boolean,
    error: String?,
  ): AppDatabaseSnapshot {
    val products = parseProducts(root.opt("products"))
    val stockHistory = parseStockHistory(root.opt("stockHistory"))
    val users = parseUsers(root.opt("users"))
    val customers = parseCustomers(root.opt("customers"))
    val orders = parseOrders(root.opt("orders"))
    val settingsObj = root.optJSONObject("settings") ?: JSONObject()
    val categories = parseNamedItems(settingsObj.opt("categories"))
    val weights = parseNamedItems(settingsObj.opt("weights"))
    val discountSlabs = parseDiscountSlabs(settingsObj.opt("discount"))
    val commission = parseCommission(settingsObj.optJSONObject("commission"))
    val quarterlyIncentive = parseQuarterlyIncentive(settingsObj.optJSONObject("quarterlyIncentive"))
    val notifications = parseNotifications(root.opt("notifications"))
    val appConfig = parseAppConfig(root.optJSONObject("appConfig"))

    return AppDatabaseSnapshot(
      products = products,
      stockHistory = stockHistory,
      users = users,
      customers = customers,
      orders = orders,
      categories = categories,
      weights = weights,
      discountSlabs = discountSlabs,
      commission = commission,
      quarterlyIncentive = quarterlyIncentive,
      notifications = notifications,
      appConfig = appConfig,
      isLoading = false,
      isConnected = connected,
      lastError = error,
      lastSyncTime = Formatters.nowTimestamp(),
    )
  }

  private fun iterateEntries(node: Any?): List<Pair<String, Any?>> {
    val out = mutableListOf<Pair<String, Any?>>()
    when (node) {
      is JSONObject -> {
        val keys = node.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = node.opt(k)
          if (v != null && v != JSONObject.NULL) out.add(k to v)
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          val v = node.opt(i)
          if (v != null && v != JSONObject.NULL) out.add(i.toString() to v)
        }
      }
    }
    return out
  }

  private fun parseProducts(node: Any?): List<Product> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      val rawWeight = o.opt("weight")
      val weightStr =
        when (rawWeight) {
          is Number -> {
            val w = rawWeight.toDouble()
            if (w <= 0.0) ""
            else if (w < 1.0) "${Formatters.toBengaliDigits(Math.round(w * 1000).toString())} গ্রাম"
            else {
              val formatted = if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
              "${Formatters.toBengaliDigits(formatted)} কেজি"
            }
          }
          is String -> rawWeight
          else -> ""
        }
      Product(
        id = id,
        code = o.optString("code", ""),
        name = o.optString("name", ""),
        category = o.optString("category", ""),
        weight = weightStr,
        mrp = Formatters.safeDouble(o.opt("mrp")),
        rPrice = Formatters.safeDouble(o.opt("rPrice")),
        dPrice = Formatters.safeDouble(o.opt("dPrice")),
        hPrice = Formatters.safeDouble(o.opt("hPrice")),
        stock = Formatters.safeInt(o.opt("stock")),
        image = o.optString("image", ""),
      )
    }.sortedBy { it.code.ifBlank { it.name } }

  private fun parseStockHistory(node: Any?): List<StockHistoryEntry> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      StockHistoryEntry(
        id = id,
        productId = o.optString("productId", ""),
        productName = o.optString("productName", ""),
        productCode = o.optString("productCode", ""),
        receivedQty = Formatters.safeInt(o.opt("receivedQty")),
        receivedFrom = o.optString("receivedFrom", ""),
        previousStock = Formatters.safeInt(o.opt("previousStock")),
        updatedStock = Formatters.safeInt(o.opt("updatedStock")),
        date = o.optString("date", ""),
      )
    }.sortedByDescending { it.date }

  private fun parseUsers(node: Any?): List<UserAccount> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      val rawAssignedRsm = o.opt("assignedRSM")
      var isAllRsm = false
      val rsmIds = mutableListOf<String>()
      when (rawAssignedRsm) {
        is JSONArray -> {
          for (i in 0 until rawAssignedRsm.length()) {
            val s = rawAssignedRsm.optString(i, "").trim()
            if (s == "ALL_RSM") isAllRsm = true else if (s.isNotEmpty()) rsmIds.add(s)
          }
        }
        is String -> {
          val s = rawAssignedRsm.trim()
          if (s == "ALL_RSM") isAllRsm = true else if (s.isNotEmpty() && s != "null") rsmIds.add(s)
        }
        is JSONObject -> {
          val k = rawAssignedRsm.keys()
          while (k.hasNext()) {
            val s = rawAssignedRsm.optString(k.next(), "").trim()
            if (s == "ALL_RSM") isAllRsm = true else if (s.isNotEmpty()) rsmIds.add(s)
          }
        }
      }
      UserAccount(
        id = id,
        userCode = o.optString("userCode", ""),
        username = o.optString("username", ""),
        password = o.optString("password", ""),
        role = UserRole.fromString(o.optString("role", "SE")),
        name = o.optString("name", ""),
        mobile = o.optString("mobile", ""),
        address = o.optString("address", ""),
        designation = o.optString("designation", ""),
        joinDate = o.optString("joinDate", ""),
        empStatus = o.optString("empStatus", "Permanent"),
        status = o.optString("status", "Active"),
        target = Formatters.safeDouble(o.opt("target")),
        basicSalary = Formatters.safeDouble(o.opt("basicSalary")),
        ta = Formatters.safeDouble(o.opt("ta")),
        da = Formatters.safeDouble(o.opt("da")),
        q1Target = Formatters.safeDouble(o.opt("q1Target")),
        q2Target = Formatters.safeDouble(o.opt("q2Target")),
        q3Target = Formatters.safeDouble(o.opt("q3Target")),
        q4Target = Formatters.safeDouble(o.opt("q4Target")),
        region = o.optString("region", ""),
        area = o.optString("area", ""),
        territory = o.optString("territory", ""),
        assignedRsmIds = rsmIds,
        isAllRsm = isAllRsm,
        assignedAsmId = o.optString("assignedASM", ""),
        image = o.optString("image", ""),
      )
    }.sortedBy { it.userCode.ifBlank { it.name } }

  private fun parseCustomers(node: Any?): List<Customer> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      Customer(
        id = id,
        userCode = o.optString("userCode", ""),
        role = o.optString("role", "RETAILER").ifBlank { "RETAILER" }.uppercase(),
        shopName = o.optString("shopName", ""),
        name = o.optString("name", ""),
        mobile = o.optString("mobile", ""),
        tradeLicense = o.optString("tradeLicense", ""),
        address = o.optString("address", ""),
        due = Formatters.safeDouble(o.opt("due")),
        isSpecial = o.optString("isSpecial", "No").ifBlank { "No" },
        assignedSE = o.optString("assignedSE", ""),
        assignedASM = o.optString("assignedASM", ""),
        assignedRSM = o.optString("assignedRSM", ""),
        status = o.optString("status", "Active").ifBlank { "Active" },
        createdDate = o.optString("createdDate", ""),
        image = o.optString("image", ""),
        username = o.optString("username", ""),
        password = o.optString("password", ""),
      )
    }.sortedBy { it.userCode.ifBlank { it.shopName } }

  private fun parseOrders(node: Any?): List<Order> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      val itemsRaw = o.opt("items")
      val items = mutableListOf<OrderItem>()
      for ((_, itemVal) in iterateEntries(itemsRaw)) {
        val io = itemVal as? JSONObject ?: continue
        items.add(
          OrderItem(
            id = io.optString("id", ""),
            name = io.optString("name", ""),
            price = Formatters.safeDouble(io.opt("price")),
            qty = Formatters.safeInt(io.opt("qty")),
            mrp = Formatters.safeDouble(io.opt("mrp")),
            weight = io.optString("weight", ""),
          )
        )
      }
      Order(
        id = id,
        invoiceNo = o.optString("invoiceNo", ""),
        customerId = o.optString("customerId", ""),
        customerCode = o.optString("customerCode", ""),
        customerName = o.optString("customerName", ""),
        customerShopName = o.optString("customerShopName", ""),
        customerMobile = o.optString("customerMobile", ""),
        customerAddress = o.optString("customerAddress", ""),
        customerType = o.optString("customerType", "RETAILER").ifBlank { "RETAILER" }.uppercase(),
        items = items,
        grossTotal = Formatters.safeDouble(o.opt("grossTotal")),
        specialDiscount = Formatters.safeDouble(o.opt("specialDiscount")),
        specialDiscountPercent = Formatters.safeDouble(o.opt("specialDiscountPercent")),
        netTotal = Formatters.safeDouble(o.opt("netTotal")),
        paid = Formatters.safeDouble(o.opt("paid")),
        due = Formatters.safeDouble(o.opt("due")),
        orderDate = o.optString("orderDate", ""),
        status = o.optString("status", "Pending").ifBlank { "Pending" },
        entryBy = o.optString("entryBy", ""),
        entryByName = o.optString("entryByName", ""),
        salesRole = o.optString("salesRole", ""),
      )
    }.sortedByDescending { it.invoiceNo.ifBlank { it.orderDate } }

  private fun parseNamedItems(node: Any?): List<NamedSettingItem> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val name =
        when (v) {
          is String -> v
          is JSONObject -> v.optString("name", v.optString("label", ""))
          else -> ""
        }.trim()
      if (name.isBlank()) null else NamedSettingItem(id = id, name = name)
    }

  private fun parseDiscountSlabs(node: Any?): List<DiscountSlab> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      DiscountSlab(
        id = id,
        min = Formatters.safeDouble(o.opt("min")),
        max = Formatters.safeDouble(o.opt("max")),
        percent = Formatters.safeDouble(o.opt("percent")),
      )
    }.sortedBy { it.min }

  private fun parseCommission(o: JSONObject?): CommissionSettings {
    if (o == null) return CommissionSettings()
    return CommissionSettings(
      hockerMinVal = Formatters.safeDouble(o.opt("hockerMinVal")),
      hockerPct = Formatters.safeDouble(o.opt("hockerPct")),
      dealerMinVal = Formatters.safeDouble(o.opt("dealerMinVal")),
      dealerPct = Formatters.safeDouble(o.opt("dealerPct")),
      adminPct = Formatters.safeDouble(o.opt("adminPct")),
    )
  }

  private fun parseQuarterlyIncentive(o: JSONObject?): QuarterlyIncentiveSettings {
    if (o == null) return QuarterlyIncentiveSettings()
    return QuarterlyIncentiveSettings(
      se = Formatters.safeDouble(o.opt("SE")),
      asm = Formatters.safeDouble(o.opt("ASM")),
      rsm = Formatters.safeDouble(o.opt("RSM")),
    )
  }

  private fun parseNotifications(node: Any?): List<PushNotificationItem> =
    iterateEntries(node).mapNotNull { (id, v) ->
      val o = v as? JSONObject ?: return@mapNotNull null
      PushNotificationItem(
        id = id,
        title = o.optString("title", ""),
        message = o.optString("message", ""),
        targetRole = o.optString("targetRole", "ALL").ifBlank { "ALL" }.uppercase(),
        priority = o.optString("priority", "Normal").ifBlank { "Normal" },
        senderName = o.optString("senderName", "Admin").ifBlank { "Admin" },
        createdAt = o.optString("createdAt", ""),
      )
    }.sortedByDescending { it.createdAt }

  private fun parseAppConfig(o: JSONObject?): AppControlConfig {
    if (o == null) return AppControlConfig()
    return AppControlConfig(
      maintenanceMode = o.optBoolean("maintenanceMode", false),
      maintenanceMessage =
        o.optString("maintenanceMessage", "System is currently under scheduled maintenance.")
          .ifBlank { "System is currently under scheduled maintenance." },
      allowOrderEntry = if (o.has("allowOrderEntry")) o.optBoolean("allowOrderEntry", true) else true,
      announcementText = o.optString("announcementText", ""),
      forceRefreshAt = o.optString("forceRefreshAt", ""),
    )
  }

  // ---- Generic RTDB REST Write Helpers ----

  private suspend fun postJson(path: String, json: JSONObject): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val req =
          Request.Builder()
            .url("${_baseUrl.value}/${path.trim('/')}.json")
            .post(json.toString().toRequestBody(JSON_MEDIA))
            .build()
        restClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            return@withContext Result.failure(IllegalStateException("Save failed: HTTP ${resp.code}"))
          }
          val key = runCatching { JSONObject(body).optString("name", "") }.getOrDefault("")
          fetchFullSnapshotOnce()
          Result.success(key)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun putValue(path: String, rawJsonBody: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val req =
          Request.Builder()
            .url("${_baseUrl.value}/${path.trim('/')}.json")
            .put(rawJsonBody.toRequestBody(JSON_MEDIA))
            .build()
        restClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@withContext Result.failure(IllegalStateException("Update failed: HTTP ${resp.code}"))
          }
          fetchFullSnapshotOnce()
          Result.success(Unit)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun patchJson(path: String, json: JSONObject): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val req =
          Request.Builder()
            .url("${_baseUrl.value}/${path.trim('/')}.json")
            .patch(json.toString().toRequestBody(JSON_MEDIA))
            .build()
        restClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@withContext Result.failure(IllegalStateException("Update failed: HTTP ${resp.code}"))
          }
          fetchFullSnapshotOnce()
          Result.success(Unit)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun deletePath(path: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val req =
          Request.Builder()
            .url("${_baseUrl.value}/${path.trim('/')}.json")
            .delete()
            .build()
        restClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@withContext Result.failure(IllegalStateException("Delete failed: HTTP ${resp.code}"))
          }
          fetchFullSnapshotOnce()
          Result.success(Unit)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  // ---- Domain Operations ----

  suspend fun saveProduct(product: Product): Result<Unit> {
    val json =
      JSONObject().apply {
        put("code", product.code)
        put("name", product.name)
        put("category", product.category)
        put("weight", product.weight)
        put("mrp", product.mrp)
        put("rPrice", product.rPrice)
        put("dPrice", product.dPrice)
        put("hPrice", product.hPrice)
        put("stock", product.stock)
        put("image", product.image)
      }
    return if (product.id.isBlank()) {
      postJson("products", json).map { }
    } else {
      patchJson("products/${product.id}", json)
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> = deletePath("products/$productId")

  suspend fun receiveStock(
    product: Product,
    receivedQty: Int,
    receivedFrom: String,
  ): Result<Unit> {
    val previousStock = product.stock
    val updatedStock = previousStock + receivedQty
    val patchRes = patchJson("products/${product.id}", JSONObject().put("stock", updatedStock))
    if (patchRes.isFailure) return patchRes
    val historyJson =
      JSONObject().apply {
        put("productId", product.id)
        put("productName", product.name)
        put("productCode", product.code)
        put("receivedQty", receivedQty)
        put("receivedFrom", receivedFrom)
        put("previousStock", previousStock)
        put("updatedStock", updatedStock)
        put("date", Formatters.nowTimestamp())
      }
    return postJson("stockHistory", historyJson).map { }
  }

  suspend fun addCategory(name: String): Result<Unit> =
    postJson("settings/categories", JSONObject().put("name", name)).map { }

  suspend fun updateCategory(id: String, name: String): Result<Unit> =
    patchJson("settings/categories/$id", JSONObject().put("name", name))

  suspend fun deleteCategory(id: String): Result<Unit> = deletePath("settings/categories/$id")

  suspend fun addWeight(label: String): Result<Unit> =
    postJson("settings/weights", JSONObject().put("label", label)).map { }

  suspend fun updateWeight(id: String, label: String): Result<Unit> =
    patchJson("settings/weights/$id", JSONObject().put("label", label))

  suspend fun deleteWeight(id: String): Result<Unit> = deletePath("settings/weights/$id")

  suspend fun saveDiscountSlab(slab: DiscountSlab): Result<Unit> {
    val current = _snapshot.value.discountSlabs.toMutableList()
    if (slab.id.isBlank()) {
      current.add(slab)
    } else {
      val idx = current.indexOfFirst { it.id == slab.id }
      if (idx >= 0) current[idx] = slab else current.add(slab)
    }
    current.sortBy { it.min }
    val arr = JSONArray()
    current.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("min", s.min)
          put("max", s.max)
          put("percent", s.percent)
        }
      )
    }
    return putValue("settings/discount", arr.toString())
  }

  suspend fun deleteDiscountSlab(id: String): Result<Unit> {
    val remaining = _snapshot.value.discountSlabs.filterNot { it.id == id }.sortedBy { it.min }
    val arr = JSONArray()
    remaining.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("min", s.min)
          put("max", s.max)
          put("percent", s.percent)
        }
      )
    }
    return putValue("settings/discount", arr.toString())
  }

  suspend fun saveCommissionSettings(settings: CommissionSettings): Result<Unit> {
    val json =
      JSONObject().apply {
        put("hockerMinVal", settings.hockerMinVal)
        put("hockerPct", settings.hockerPct)
        put("dealerMinVal", settings.dealerMinVal)
        put("dealerPct", settings.dealerPct)
        put("adminPct", settings.adminPct)
      }
    return putValue("settings/commission", json.toString())
  }

  suspend fun saveQuarterlyIncentiveSettings(settings: QuarterlyIncentiveSettings): Result<Unit> {
    val json =
      JSONObject().apply {
        put("SE", settings.se)
        put("ASM", settings.asm)
        put("RSM", settings.rsm)
      }
    return putValue("settings/quarterlyIncentive", json.toString())
  }

  suspend fun saveUser(user: UserAccount): Result<Unit> {
    val json =
      JSONObject().apply {
        put("userCode", user.userCode)
        put("username", user.username)
        put("password", user.password)
        put("role", user.role.code)
        put("name", user.name)
        put("mobile", user.mobile)
        put("address", user.address)
        put("designation", user.designation)
        put("joinDate", user.joinDate)
        put("empStatus", user.empStatus)
        put("status", user.status)
        put("target", user.target)
        put("basicSalary", user.basicSalary)
        put("ta", user.ta)
        put("da", user.da)
        put("q1Target", user.q1Target)
        put("q2Target", user.q2Target)
        put("q3Target", user.q3Target)
        put("q4Target", user.q4Target)
        put("region", user.region)
        put("area", user.area)
        put("territory", user.territory)
        when {
          user.isAllRsm -> put("assignedRSM", "ALL_RSM")
          user.assignedRsmIds.size == 1 -> put("assignedRSM", user.assignedRsmIds.first())
          user.assignedRsmIds.size > 1 -> put("assignedRSM", JSONArray(user.assignedRsmIds))
          else -> put("assignedRSM", "")
        }
        put("assignedASM", user.assignedAsmId)
        put("image", user.image)
      }
    return if (user.id.isBlank()) {
      postJson("users", json).map { }
    } else {
      patchJson("users/${user.id}", json)
    }
  }

  suspend fun deleteUser(userId: String): Result<Unit> = deletePath("users/$userId")

  suspend fun updateUserSalaryAndTargets(
    userId: String,
    target: Double,
    basicSalary: Double,
    ta: Double,
    da: Double,
    q1: Double,
    q2: Double,
    q3: Double,
    q4: Double,
  ): Result<Unit> {
    val json =
      JSONObject().apply {
        put("target", target)
        put("basicSalary", basicSalary)
        put("ta", ta)
        put("da", da)
        put("q1Target", q1)
        put("q2Target", q2)
        put("q3Target", q3)
        put("q4Target", q4)
      }
    return patchJson("users/$userId", json)
  }

  suspend fun updateUserProfile(
    userId: String,
    name: String,
    mobile: String,
    address: String,
    image: String,
  ): Result<Unit> {
    val json =
      JSONObject().apply {
        put("name", name)
        put("mobile", mobile)
        put("address", address)
        put("image", image)
      }
    return patchJson("users/$userId", json)
  }

  suspend fun updateUserPassword(userId: String, newPassword: String): Result<Unit> =
    patchJson("users/$userId", JSONObject().put("password", newPassword))

  suspend fun saveCustomer(customer: Customer): Result<Unit> {
    val json =
      JSONObject().apply {
        put("userCode", customer.userCode)
        put("role", customer.role)
        put("shopName", customer.shopName)
        put("name", customer.name)
        put("mobile", customer.mobile)
        put("tradeLicense", customer.tradeLicense)
        put("address", customer.address)
        put("due", customer.due)
        put("isSpecial", customer.isSpecial)
        put("assignedSE", customer.assignedSE)
        put("assignedASM", customer.assignedASM)
        put("assignedRSM", customer.assignedRSM)
        put("status", customer.status)
        put("createdDate", customer.createdDate.ifBlank { Formatters.todayIso() })
        put("image", customer.image)
      }
    return if (customer.id.isBlank()) {
      postJson("customers", json).map { }
    } else {
      patchJson("customers/${customer.id}", json)
    }
  }

  suspend fun deleteCustomer(customerId: String): Result<Unit> =
    deletePath("customers/$customerId")

  suspend fun createOrder(order: Order, customerCurrentDue: Double): Result<Unit> {
    val itemsArr = JSONArray()
    order.items.forEach { item ->
      itemsArr.put(
        JSONObject().apply {
          put("id", item.id)
          put("name", item.name)
          put("price", item.price)
          put("qty", item.qty)
          put("mrp", item.mrp)
          put("weight", item.weight)
        }
      )
    }
    val json =
      JSONObject().apply {
        put("invoiceNo", order.invoiceNo)
        put("customerId", order.customerId)
        put("customerCode", order.customerCode)
        put("customerName", order.customerName)
        put("customerShopName", order.customerShopName)
        put("customerMobile", order.customerMobile)
        put("customerAddress", order.customerAddress)
        put("customerType", order.customerType)
        put("items", itemsArr)
        put("grossTotal", order.grossTotal)
        put("specialDiscount", order.specialDiscount)
        put("specialDiscountPercent", order.specialDiscountPercent)
        put("netTotal", order.netTotal)
        put("paid", order.paid)
        put("due", order.due)
        put("orderDate", order.orderDate)
        put("status", order.status)
        put("entryBy", order.entryBy)
        put("entryByName", order.entryByName)
        put("salesRole", order.salesRole)
      }
    val orderRes = postJson("orders", json)
    if (orderRes.isFailure) return orderRes.map { }
    if (order.customerId.isNotBlank() && order.due != 0.0) {
      val updatedCustomerDue = (customerCurrentDue + order.due).coerceAtLeast(0.0)
      patchJson("customers/${order.customerId}", JSONObject().put("due", updatedCustomerDue))
    }
    return Result.success(Unit)
  }

  suspend fun updateOrderStatus(order: Order, newStatus: String): Result<Unit> {
    val patchRes = patchJson("orders/${order.id}", JSONObject().put("status", newStatus))
    if (patchRes.isFailure) return patchRes
    if (newStatus == "Cancelled" && order.status != "Cancelled" && order.customerId.isNotBlank() && order.due > 0) {
      val cust = _snapshot.value.customers.firstOrNull { it.id == order.customerId }
      if (cust != null) {
        val adjustedDue = (cust.due - order.due).coerceAtLeast(0.0)
        patchJson("customers/${cust.id}", JSONObject().put("due", adjustedDue))
      }
    }
    return Result.success(Unit)
  }

  suspend fun collectOrderPayment(order: Order, collectAmount: Double): Result<Unit> {
    val safeAmount = collectAmount.coerceIn(0.0, order.due)
    if (safeAmount <= 0.0) return Result.failure(IllegalArgumentException("Invalid collection amount"))
    val newPaid = order.paid + safeAmount
    val newDue = (order.due - safeAmount).coerceAtLeast(0.0)
    val orderPatch =
      JSONObject().apply {
        put("paid", newPaid)
        put("due", newDue)
      }
    val res = patchJson("orders/${order.id}", orderPatch)
    if (res.isFailure) return res
    if (order.customerId.isNotBlank()) {
      val cust = _snapshot.value.customers.firstOrNull { it.id == order.customerId }
      if (cust != null) {
        val updatedCustDue = (cust.due - safeAmount).coerceAtLeast(0.0)
        patchJson("customers/${cust.id}", JSONObject().put("due", updatedCustDue))
      }
    }
    return Result.success(Unit)
  }

  suspend fun deliverWithReturnAdjustment(
    order: Order,
    returnedQtyByItemIndex: Map<Int, Int>,
  ): Result<Unit> {
    val updatedItems = mutableListOf<OrderItem>()
    order.items.forEachIndexed { idx, item ->
      val ret = (returnedQtyByItemIndex[idx] ?: 0).coerceIn(0, item.qty)
      val finalQty = (item.qty - ret).coerceAtLeast(0)
      if (finalQty > 0) {
        updatedItems.add(item.copy(qty = finalQty))
      }
    }
    val newGross = updatedItems.sumOf { it.lineTotal }
    val pct = order.specialDiscountPercent
    val newDiscount = if (pct > 0) newGross * (pct / 100.0) else 0.0
    val newNet = (newGross - newDiscount).coerceAtLeast(0.0)
    val newDue = (newNet - order.paid).coerceAtLeast(0.0)
    val dueDelta = newDue - order.due

    val itemsArr = JSONArray()
    updatedItems.forEach { item ->
      itemsArr.put(
        JSONObject().apply {
          put("id", item.id)
          put("name", item.name)
          put("price", item.price)
          put("qty", item.qty)
          put("mrp", item.mrp)
          put("weight", item.weight)
        }
      )
    }

    val patchObj =
      JSONObject().apply {
        put("items", itemsArr)
        put("grossTotal", newGross)
        put("specialDiscount", newDiscount)
        put("netTotal", newNet)
        put("due", newDue)
        put("status", "Delivered")
      }
    val res = patchJson("orders/${order.id}", patchObj)
    if (res.isFailure) return res
    if (order.customerId.isNotBlank() && dueDelta != 0.0) {
      val cust = _snapshot.value.customers.firstOrNull { it.id == order.customerId }
      if (cust != null) {
        val updatedCustDue = (cust.due + dueDelta).coerceAtLeast(0.0)
        patchJson("customers/${cust.id}", JSONObject().put("due", updatedCustDue))
      }
    }
    return Result.success(Unit)
  }

  suspend fun sendPushNotification(item: PushNotificationItem): Result<Unit> {
    val json =
      JSONObject().apply {
        put("title", item.title)
        put("message", item.message)
        put("targetRole", item.targetRole.ifBlank { "ALL" }.uppercase())
        put("priority", item.priority.ifBlank { "Normal" })
        put("senderName", item.senderName.ifBlank { "Admin" })
        put("createdAt", item.createdAt.ifBlank { Formatters.nowTimestamp() })
      }
    return postJson("notifications", json).map { }
  }

  suspend fun deleteNotification(notificationId: String): Result<Unit> =
    deletePath("notifications/$notificationId")

  suspend fun saveAppControlConfig(config: AppControlConfig): Result<Unit> {
    val json =
      JSONObject().apply {
        put("maintenanceMode", config.maintenanceMode)
        put("maintenanceMessage", config.maintenanceMessage)
        put("allowOrderEntry", config.allowOrderEntry)
        put("announcementText", config.announcementText)
        put("forceRefreshAt", config.forceRefreshAt)
      }
    return putValue("appConfig", json.toString())
  }
}
