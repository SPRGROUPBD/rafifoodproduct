package com.example

import com.example.model.Customer
import com.example.model.DiscountSlab
import com.example.model.Order
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class RafiFoodLogicTest {
  @Test
  fun testBengaliDigitsAndWeightFormatting() {
    assertEquals("১২৩৪৫", Formatters.toBengaliDigits("12345"))
    assertEquals("৫০০ গ্রাম", Formatters.formatWeightLabel("500gm"))
    assertEquals("১ কেজি", Formatters.formatWeightLabel("1kg"))
    assertEquals("২.৫ কেজি", Formatters.formatWeightLabel("2500"))
  }

  @Test
  fun testSpecialDiscountSlabs() {
    val slabs =
      listOf(
        DiscountSlab(min = 1000.0, max = 4999.0, percent = 2.0),
        DiscountSlab(min = 5000.0, max = 0.0, percent = 5.0),
      )
    val specialRetailer = Customer(role = "RETAILER", isSpecial = "Yes")
    val regularRetailer = Customer(role = "RETAILER", isSpecial = "No")
    val dealer = Customer(role = "DEALER", isSpecial = "Yes")

    assertEquals(2.0, Formatters.calculateSpecialDiscountPercent(2500.0, specialRetailer, slabs), 0.001)
    assertEquals(5.0, Formatters.calculateSpecialDiscountPercent(6000.0, specialRetailer, slabs), 0.001)
    assertEquals(0.0, Formatters.calculateSpecialDiscountPercent(6000.0, regularRetailer, slabs), 0.001)
    assertEquals(0.0, Formatters.calculateSpecialDiscountPercent(6000.0, dealer, slabs), 0.001)
  }

  @Test
  fun testSalaryPayoutPolicyAndCodeGen() {
    assertEquals(1.0, Formatters.calculateSalaryPayoutFactor(85.0), 0.001)
    assertEquals(0.75, Formatters.calculateSalaryPayoutFactor(72.0), 0.001)
    assertEquals(0.65, Formatters.calculateSalaryPayoutFactor(60.0), 0.001)
    assertEquals(0.50, Formatters.calculateSalaryPayoutFactor(55.0), 0.001)
    assertEquals(0.0, Formatters.calculateSalaryPayoutFactor(49.9), 0.001)

    val users = listOf(UserAccount(userCode = "RFPSE01"), UserAccount(userCode = "RFPSE04"))
    assertEquals("RFPSE05", Formatters.generateNextUserCode(UserRole.SE, users))

    val customers = listOf(Customer(userCode = "RFPR002"))
    assertEquals("RFPR003", Formatters.generateNextCustomerCode("RETAILER", customers))
  }

  @Test
  fun testSafeDateAndHtmlEscaping() {
    assertEquals("2026-12-12", Formatters.normalizeDateYmd("12/12/2026"))
    assertEquals("১২ ডিসেম্বর, ২০২৬", Formatters.formatBengaliDate("2026-12-12"))
    assertEquals("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;", Formatters.escapeHtml("<script>alert('x')</script>"))
    assertEquals(0.0, Formatters.safeDouble("not-a-number"), 0.001)
  }

  @Test
  fun testNotificationRoleMatchingAndAppConfig() {
    val seUser = UserAccount(id = "u1", role = UserRole.SE)
    val asmUser = UserAccount(id = "u2", role = UserRole.ASM)
    val allNotif = com.example.model.PushNotificationItem(id = "n1", title = "All", targetRole = "ALL")
    val seNotif = com.example.model.PushNotificationItem(id = "n2", title = "SE Only", targetRole = "SE")
    org.junit.Assert.assertTrue(allNotif.matchesUser(seUser))
    org.junit.Assert.assertTrue(allNotif.matchesUser(asmUser))
    org.junit.Assert.assertTrue(seNotif.matchesUser(seUser))
    org.junit.Assert.assertFalse(seNotif.matchesUser(asmUser))

    val cfg = com.example.model.AppControlConfig()
    org.junit.Assert.assertFalse(cfg.maintenanceMode)
    org.junit.Assert.assertTrue(cfg.allowOrderEntry)
  }
}
