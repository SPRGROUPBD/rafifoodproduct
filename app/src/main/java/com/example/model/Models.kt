package com.example.model

enum class UserRole(val code: String, val displayName: String, val userCodePrefix: String) {
  ADMIN("ADMIN", "Admin", "RFPA"),
  OPERATOR("OPERATOR", "Operator", "RFPOP"),
  AC("AC", "Accounts Officer", "RFPAC"),
  RSM("RSM", "Regional Sales Manager", "RFPRSM"),
  ASM("ASM", "Area Sales Manager", "RFPASM"),
  SE("SE", "Sales Executive", "RFPSE"),
  DA("DA", "Delivery Assistant", "RFPDA"),
  DEALER("DEALER", "Dealer", "RFPD"),
  RETAILER("RETAILER", "Retailer", "RFPR"),
  HOCKER("HOCKER", "Hocker", "RFPH");

  val isStaff: Boolean
    get() = this in listOf(ADMIN, OPERATOR, AC, RSM, ASM, SE, DA)

  val isCustomerRole: Boolean
    get() = this in listOf(DEALER, RETAILER, HOCKER)

  companion object {
    fun fromString(raw: String?): UserRole {
      val clean = raw?.trim()?.uppercase() ?: return SE
      return entries.firstOrNull { it.code == clean } ?: SE
    }

    val staffRoles: List<UserRole>
      get() = listOf(ADMIN, OPERATOR, AC, RSM, ASM, SE, DA)

    val customerRoles: List<UserRole>
      get() = listOf(RETAILER, DEALER, HOCKER)
  }
}

data class UserAccount(
  val id: String = "",
  val userCode: String = "",
  val username: String = "",
  val password: String = "",
  val role: UserRole = UserRole.SE,
  val name: String = "",
  val mobile: String = "",
  val address: String = "",
  val designation: String = "",
  val joinDate: String = "",
  val empStatus: String = "Permanent",
  val status: String = "Active",
  val target: Double = 0.0,
  val basicSalary: Double = 0.0,
  val ta: Double = 0.0,
  val da: Double = 0.0,
  val q1Target: Double = 0.0,
  val q2Target: Double = 0.0,
  val q3Target: Double = 0.0,
  val q4Target: Double = 0.0,
  val region: String = "",
  val area: String = "",
  val territory: String = "",
  val assignedRsmIds: List<String> = emptyList(),
  val isAllRsm: Boolean = false,
  val assignedAsmId: String = "",
  val image: String = "",
)

data class Product(
  val id: String = "",
  val code: String = "",
  val name: String = "",
  val category: String = "",
  val weight: String = "",
  val mrp: Double = 0.0,
  val rPrice: Double = 0.0,
  val dPrice: Double = 0.0,
  val hPrice: Double = 0.0,
  val stock: Int = 0,
  val image: String = "",
) {
  fun priceForCustomerType(type: String): Double =
    when (type.uppercase()) {
      "DEALER" -> if (dPrice > 0) dPrice else rPrice
      "HOCKER" -> if (hPrice > 0) hPrice else rPrice
      else -> if (rPrice > 0) rPrice else mrp
    }
}

data class StockHistoryEntry(
  val id: String = "",
  val productId: String = "",
  val productName: String = "",
  val productCode: String = "",
  val receivedQty: Int = 0,
  val receivedFrom: String = "",
  val previousStock: Int = 0,
  val updatedStock: Int = 0,
  val date: String = "",
)

data class Customer(
  val id: String = "",
  val userCode: String = "",
  val role: String = "RETAILER",
  val shopName: String = "",
  val name: String = "",
  val mobile: String = "",
  val tradeLicense: String = "",
  val address: String = "",
  val due: Double = 0.0,
  val isSpecial: String = "No",
  val assignedSE: String = "",
  val assignedASM: String = "",
  val assignedRSM: String = "",
  val status: String = "Active",
  val createdDate: String = "",
  val image: String = "",
  val username: String = "",
  val password: String = "",
) {
  val isSpecialRetailer: Boolean
    get() = role.equals("RETAILER", ignoreCase = true) && isSpecial.equals("Yes", ignoreCase = true)
}

data class OrderItem(
  val id: String = "",
  val name: String = "",
  val price: Double = 0.0,
  val qty: Int = 0,
  val mrp: Double = 0.0,
  val weight: String = "",
) {
  val lineTotal: Double
    get() = price * qty
}

data class Order(
  val id: String = "",
  val invoiceNo: String = "",
  val customerId: String = "",
  val customerCode: String = "",
  val customerName: String = "",
  val customerShopName: String = "",
  val customerMobile: String = "",
  val customerAddress: String = "",
  val customerType: String = "RETAILER",
  val items: List<OrderItem> = emptyList(),
  val grossTotal: Double = 0.0,
  val specialDiscount: Double = 0.0,
  val specialDiscountPercent: Double = 0.0,
  val netTotal: Double = 0.0,
  val paid: Double = 0.0,
  val due: Double = 0.0,
  val orderDate: String = "",
  val status: String = "Pending",
  val entryBy: String = "",
  val entryByName: String = "",
  val salesRole: String = "",
)

data class NamedSettingItem(
  val id: String = "",
  val name: String = "",
)

data class DiscountSlab(
  val id: String = "",
  val min: Double = 0.0,
  val max: Double = 0.0,
  val percent: Double = 0.0,
)

data class CommissionSettings(
  val hockerMinVal: Double = 0.0,
  val hockerPct: Double = 0.0,
  val dealerMinVal: Double = 0.0,
  val dealerPct: Double = 0.0,
  val adminPct: Double = 0.0,
)

data class QuarterlyIncentiveSettings(
  val se: Double = 0.0,
  val asm: Double = 0.0,
  val rsm: Double = 0.0,
)

data class PushNotificationItem(
  val id: String = "",
  val title: String = "",
  val message: String = "",
  val targetRole: String = "ALL",
  val priority: String = "Normal",
  val senderName: String = "Admin",
  val createdAt: String = "",
) {
  fun matchesUser(user: UserAccount): Boolean {
    val cleanTarget = targetRole.trim().uppercase()
    return cleanTarget.isEmpty() || cleanTarget == "ALL" || cleanTarget == user.role.code
  }
}

data class AppControlConfig(
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "System is currently under scheduled maintenance. Please check back shortly.",
  val allowOrderEntry: Boolean = true,
  val announcementText: String = "",
  val forceRefreshAt: String = "",
)

data class AppDatabaseSnapshot(
  val products: List<Product> = emptyList(),
  val stockHistory: List<StockHistoryEntry> = emptyList(),
  val users: List<UserAccount> = emptyList(),
  val customers: List<Customer> = emptyList(),
  val orders: List<Order> = emptyList(),
  val categories: List<NamedSettingItem> = emptyList(),
  val weights: List<NamedSettingItem> = emptyList(),
  val discountSlabs: List<DiscountSlab> = emptyList(),
  val commission: CommissionSettings = CommissionSettings(),
  val quarterlyIncentive: QuarterlyIncentiveSettings = QuarterlyIncentiveSettings(),
  val notifications: List<PushNotificationItem> = emptyList(),
  val appConfig: AppControlConfig = AppControlConfig(),
  val isLoading: Boolean = true,
  val isConnected: Boolean = false,
  val lastError: String? = null,
  val lastSyncTime: String = "",
)
