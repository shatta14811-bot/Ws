package com.wusool.alhay

import android.app.Activity
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * طباعة بمقاس A4 عبر خدمة الطباعة في أندرويد (طابعة، أو «حفظ كملف PDF»).
 * نبني صفحة HTML من نتيجة الفلترة الحالية ونمررها لـ PrintManager.
 */
object Printer {

    private var keep: WebView? = null

    private fun esc(s: String): String = TextUtils.htmlEncode(s)

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun page(title: String, sub: String, head: List<Pair<String, Int>>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append(
            """<html dir="rtl" lang="ar"><head><meta charset="utf-8"><style>
@page { size: A4; margin: 12mm; }
body { font-family: sans-serif; font-size: 11px; direction: rtl; color: #000; }
h1 { font-size: 17px; text-align: center; margin: 0 0 4px 0; }
.sub { text-align: center; color: #333; margin: 0 0 10px 0; }
table { width: 100%; border-collapse: collapse; table-layout: fixed; }
th, td { border: 1px solid #777; padding: 4px; text-align: right; word-wrap: break-word; vertical-align: top; }
th { background: #e8e8e8; }
thead { display: table-header-group; }
tr { page-break-inside: avoid; }
</style></head><body>"""
        )
        sb.append("<h1>").append(esc(title)).append("</h1>")
        sb.append("<div class=\"sub\">").append(esc(sub)).append("</div>")
        sb.append("<table><thead><tr>")
        head.forEach { (h, w) -> sb.append("<th style=\"width:").append(w).append("%\">").append(esc(h)).append("</th>") }
        sb.append("</tr></thead><tbody>")
        rows.forEach { r ->
            sb.append("<tr>")
            r.forEach { c -> sb.append("<td>").append(esc(c)).append("</td>") }
            sb.append("</tr>")
        }
        sb.append("</tbody></table></body></html>")
        return sb.toString()
    }

    fun households(activity: Activity, list: List<Household>, filterDesc: String) {
        val head = listOf("المنزل" to 9, "رب الأسرة" to 22, "الحالة" to 10, "الأفراد" to 9, "الفقر" to 9, "الفئات" to 41)
        val rows = list.map { h ->
            listOf(
                h.houseNo, h.headName, statusLabel(h.status), h.familySize.toString(), "${h.poverty}%",
                CATS.filter { h.count(it.key) > 0 }.joinToString("، ") { "${it.label} ${h.count(it.key)}" }
            )
        }
        val sub = "$filterDesc · ${list.size} أسرة · ${today()}"
        run(activity, "كشف الأسر", page("لجنة الحي · كشف الأسر", sub, head, rows))
    }

    fun aid(activity: Activity, list: List<Household>, aids: List<Aid>, filterDesc: String) {
        val head = listOf("المنزل" to 8, "رب الأسرة" to 18, "الحالة" to 8, "الفئات الهشة" to 28, "المساعدات المقدمة" to 38)
        val rows = list.map { h ->
            val mine = aids.filter { it.householdId == h.id }.sortedByDescending { it.date }
            listOf(
                h.houseNo, h.headName, statusLabel(h.status),
                CATS.filter { h.count(it.key) > 0 }.joinToString("، ") { "${it.label} ${h.count(it.key)}" },
                if (mine.isEmpty()) "لم تتلقَّ مساعدة"
                else mine.joinToString(" | ") { "${it.type}: ${it.description} (${it.date}) - ${it.entity} / ${it.entityType}" }
            )
        }
        val sub = "$filterDesc · ${list.size} أسرة · ${today()}"
        run(activity, "كشف الأسر المحتاجة", page("لجنة الحي · الأسر المحتاجة للمساعدة", sub, head, rows))
    }

    private fun run(activity: Activity, jobName: String, html: String) {
        val wv = WebView(activity)
        keep = wv
        var started = false
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                if (started) return
                started = true
                val pm = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val attrs = PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
                pm.print(jobName, view.createPrintDocumentAdapter(jobName), attrs)
            }
        }
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
