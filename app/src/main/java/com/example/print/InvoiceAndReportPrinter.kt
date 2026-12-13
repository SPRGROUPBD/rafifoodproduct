package com.example.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.Order
import com.example.model.Product
import com.example.ui.components.RAFI_BRAND_LOGO_URL
import com.example.util.Formatters

object InvoiceAndReportPrinter {

  fun printHtml(
    context: Context,
    jobName: String,
    htmlBody: String,
    landscape: Boolean = false,
  ) {
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    webView.webViewClient =
      object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
          val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
          val adapter = webView.createPrintDocumentAdapter(jobName)
          val mediaSize =
            if (landscape) PrintAttributes.MediaSize.ISO_A4.asLandscape()
            else PrintAttributes.MediaSize.ISO_A4.asPortrait()
          val attrs = PrintAttributes.Builder().setMediaSize(mediaSize).build()
          printManager.print(jobName, adapter, attrs)
        }
      }
    webView.loadDataWithBaseURL(null, htmlBody, "text/html", "UTF-8", null)
  }

  fun buildInvoiceHtml(order: Order): String {
    fun copyBlock(copyTitle: String): String {
      val rows =
        order.items.mapIndexed { idx, item ->
          """
          <tr>
            <td style="text-align:center;">${Formatters.toBengaliDigits((idx + 1).toString())}</td>
            <td>${Formatters.escapeHtml(item.name)} <small>(${Formatters.escapeHtml(item.weight)})</small></td>
            <td style="text-align:right;">${Formatters.toBengaliDigits(String.format("%.2f", item.mrp))}</td>
            <td style="text-align:right;">${Formatters.toBengaliDigits(String.format("%.2f", item.price))}</td>
            <td style="text-align:center;">${Formatters.toBengaliDigits(item.qty.toString())}</td>
            <td style="text-align:right;">${Formatters.toBengaliDigits(String.format("%.2f", item.lineTotal))}</td>
          </tr>
          """
        }.joinToString("\n")

      return """
      <div class="invoice-copy">
        <img class="watermark" src="$RAFI_BRAND_LOGO_URL" alt="" />
        <div class="header">
          <img class="logo" src="$RAFI_BRAND_LOGO_URL" alt="Logo" />
          <div class="company">
            <h2>Rafi Food Product</h2>
            <p>Mosjid para Chuadanga, Chuadanga sadar-7200</p>
            <p>মোবাইল: +৮৮০ 1756144900 | ইমেইল: rafifoodproducts@gmail.com</p>
          </div>
          <div class="copy-badge">$copyTitle</div>
        </div>
        <div class="meta">
          <div>
            <strong>ইনভয়েস নং:</strong> ${Formatters.escapeHtml(Formatters.toBengaliDigits(order.invoiceNo))}<br/>
            <strong>তারিখ:</strong> ${Formatters.escapeHtml(Formatters.formatBengaliDate(order.orderDate))}<br/>
            <strong>অবস্থা:</strong> ${Formatters.escapeHtml(Formatters.statusInBengali(order.status))}<br/>
            <strong>অর্ডারকারী:</strong> ${Formatters.escapeHtml(order.entryByName.ifBlank { order.entryBy })}
          </div>
          <div>
            <strong>দোকান:</strong> ${Formatters.escapeHtml(order.customerShopName.ifBlank { order.customerName })}<br/>
            <strong>গ্রাহক:</strong> ${Formatters.escapeHtml(order.customerName)} (${Formatters.escapeHtml(order.customerType)})<br/>
            <strong>মোবাইল:</strong> ${Formatters.escapeHtml(Formatters.toBengaliDigits(order.customerMobile))}<br/>
            <strong>ঠিকানা:</strong> ${Formatters.escapeHtml(order.customerAddress)}
          </div>
        </div>
        <table>
          <thead>
            <tr>
              <th>ক্রমিক</th>
              <th>পণ্যের বিবরণ</th>
              <th>MRP</th>
              <th>দর (৳)</th>
              <th>পরিমাণ</th>
              <th>মোট (৳)</th>
            </tr>
          </thead>
          <tbody>
            $rows
          </tbody>
        </table>
        <div class="totals">
          <div><span>মোট মূল্য:</span><span>৳ ${Formatters.toBengaliDigits(String.format("%.2f", order.grossTotal))}</span></div>
          ${if (order.specialDiscount > 0) "<div><span>বিশেষ ছাড় (${Formatters.toBengaliDigits(order.specialDiscountPercent.toString())}%):</span><span>- ৳ ${Formatters.toBengaliDigits(String.format("%.2f", order.specialDiscount))}</span></div>" else ""}
          <div class="grand"><span>সর্বমোট বিল:</span><span>৳ ${Formatters.toBengaliDigits(String.format("%.2f", order.netTotal))}</span></div>
          <div><span>জমা:</span><span>৳ ${Formatters.toBengaliDigits(String.format("%.2f", order.paid))}</span></div>
          <div><span>বাকি:</span><span>৳ ${Formatters.toBengaliDigits(String.format("%.2f", order.due))}</span></div>
        </div>
        <div class="signatures">
          <div><span>Customer Signature</span></div>
          <div><span>DA Signature</span></div>
          <div><span>Authorized Signature</span></div>
        </div>
      </div>
      """
    }

    return """
    <!DOCTYPE html>
    <html>
    <head>
      <meta charset="UTF-8" />
      <style>
        @page { size: A4 portrait; margin: 10mm; }
        body { font-family: 'Noto Sans Bengali', Tahoma, Arial, sans-serif; color: #000; margin: 0; font-size: 11px; }
        .invoice-copy { position: relative; border: 1px solid #333; padding: 10px 12px; margin-bottom: 14px; page-break-inside: avoid; overflow: hidden; }
        .watermark { position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%); width: 180px; opacity: 0.08; pointer-events: none; }
        .header { display: flex; align-items: center; border-bottom: 1.5px solid #000; padding-bottom: 6px; margin-bottom: 8px; }
        .logo { width: 46px; height: 46px; object-fit: contain; margin-right: 10px; }
        .company { flex: 1; }
        .company h2 { margin: 0; font-size: 16px; color: #000080; }
        .company p { margin: 1px 0; font-size: 10px; }
        .copy-badge { border: 1.5px solid #000; padding: 3px 8px; font-weight: bold; font-size: 11px; background: #eee; }
        .meta { display: flex; justify-content: space-between; gap: 12px; margin-bottom: 8px; font-size: 10.5px; line-height: 1.45; }
        table { width: 100%; border-collapse: collapse; margin-bottom: 8px; }
        th, td { border: 1px solid #444; padding: 4px 5px; font-size: 10.5px; }
        th { background: #e8e8e8; }
        .totals { width: 220px; margin-left: auto; border: 1px solid #444; padding: 5px 8px; background: #fafafa; }
        .totals div { display: flex; justify-content: space-between; margin: 2px 0; }
        .totals .grand { font-weight: bold; border-top: 1px solid #000; border-bottom: 1px solid #000; padding: 2px 0; }
        .signatures { display: flex; justify-content: space-between; margin-top: 26px; padding-top: 6px; }
        .signatures div { width: 28%; text-align: center; border-top: 1px solid #000; padding-top: 3px; font-size: 10px; font-weight: bold; }
      </style>
    </head>
    <body>
      ${copyBlock("Customer Copy")}
      <div style="border-top: 1px dashed #666; margin: 10px 0;"></div>
      ${copyBlock("Office Copy")}
    </body>
    </html>
    """.trimIndent()
  }

  fun buildStockReportHtml(products: List<Product>): String {
    val rows =
      products.mapIndexed { idx, p ->
        val value = p.stock * p.rPrice
        """
        <tr>
          <td>${idx + 1}</td>
          <td>${Formatters.escapeHtml(p.code)}</td>
          <td>${Formatters.escapeHtml(p.name)}</td>
          <td>${Formatters.escapeHtml(p.category)}</td>
          <td>${Formatters.escapeHtml(p.weight)}</td>
          <td style="text-align:right;">${String.format("%.2f", p.mrp)}</td>
          <td style="text-align:right;">${String.format("%.2f", p.rPrice)}</td>
          <td style="text-align:center;font-weight:bold;">${p.stock}</td>
          <td style="text-align:right;">${String.format("%.2f", value)}</td>
        </tr>
        """
      }.joinToString("\n")
    val totalUnits = products.sumOf { it.stock }
    val totalValue = products.sumOf { it.stock * it.rPrice }
    return wrapReportHtml(
      title = "Stock Report (FIFO)",
      subtitle = "As of ${Formatters.nowTimestamp()}",
      landscape = false,
      bodyHtml =
        """
        <table>
          <thead>
            <tr>
              <th>#</th><th>Code</th><th>Product Name</th><th>Category</th><th>Weight</th>
              <th>MRP</th><th>R-Price</th><th>Stock</th><th>Stock Value (৳)</th>
            </tr>
          </thead>
          <tbody>$rows</tbody>
          <tfoot>
            <tr>
              <th colspan="7" style="text-align:right;">Total:</th>
              <th>$totalUnits</th>
              <th style="text-align:right;">৳ ${String.format("%.2f", totalValue)}</th>
            </tr>
          </tfoot>
        </table>
        """,
    )
  }

  fun wrapReportHtml(
    title: String,
    subtitle: String,
    landscape: Boolean,
    bodyHtml: String,
  ): String {
    val orientation = if (landscape) "A4 landscape" else "A4 portrait"
    return """
    <!DOCTYPE html>
    <html>
    <head>
      <meta charset="UTF-8" />
      <style>
        @page { size: $orientation; margin: 10mm; }
        body { font-family: Tahoma, Arial, sans-serif; font-size: 11px; color: #000; margin: 0; }
        .rep-header { display: flex; align-items: center; border-bottom: 2px solid #000080; padding-bottom: 8px; margin-bottom: 10px; }
        .rep-header img { width: 42px; height: 42px; margin-right: 10px; }
        .rep-header h2 { margin: 0; font-size: 16px; color: #000080; }
        .rep-header p { margin: 2px 0 0 0; font-size: 10.5px; color: #333; }
        table { width: 100%; border-collapse: collapse; margin-bottom: 10px; }
        th, td { border: 1px solid #444; padding: 4px 6px; font-size: 10.5px; }
        th { background: #d4d0c8; text-align: left; }
        tfoot th { background: #e8e8e8; }
      </style>
    </head>
    <body>
      <div class="rep-header">
        <img src="$RAFI_BRAND_LOGO_URL" alt="" />
        <div>
          <h2>Rafi Food Product — ${Formatters.escapeHtml(title)}</h2>
          <p>Mosjid para Chuadanga, Chuadanga sadar-7200 | ${Formatters.escapeHtml(subtitle)}</p>
        </div>
      </div>
      $bodyHtml
    </body>
    </html>
    """.trimIndent()
  }
}
