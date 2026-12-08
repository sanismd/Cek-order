package com.cekorder
import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrderService : AccessibilityService() {
    private var view: TextView? = null
    private val h = Handler(Looper.getMainLooper())
    private var last = ""
    private var lastT = 0L
    private var lastScan = 0L
    private var lastRaw = 0L
    private val recent = ArrayList<String>()

    companion object { var inst: OrderService? = null }
    override fun onServiceConnected() { inst = this }
    override fun onDestroy() { inst = null; super.onDestroy() }

    private fun noteRecent(p: String) {
        if (p == "com.cekorder" || p == "com.android.systemui") return
        if (recent.firstOrNull() == p) return
        recent.remove(p); recent.add(0, p)
        if (recent.size > 8) recent.removeAt(8)
        Core.prefs(this).edit().putString("recent", recent.joinToString("\n")).apply()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val p = e.packageName?.toString() ?: return
        noteRecent(p)
        if (!Core.isDriver(this, p)) return
        val now = System.currentTimeMillis()
        val notif = e.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
        if (!notif && now - lastScan < 250) return
        lastScan = now
        val sb = StringBuilder()
        e.text?.forEach { sb.append(it).append(' ') }
        e.source?.let {
            var n = it
            while (true) { val up = n.parent ?: break; n = up }
            collect(n, sb, 0)
        }
        var t = sb.toString()
        var o = Core.parse(t)
        if (o == null) {
            val w = StringBuilder()
            try {
                windows.forEach { win ->
                    val r = win.root
                    if (r != null && Core.isDriver(this, r.packageName?.toString() ?: "")) collect(r, w, 0)
                }
            } catch (ex: Exception) {}
            if (w.isNotEmpty()) t = w.toString()
            o = Core.parse(t)
        }
        val order = o
        if (order == null) {
            if (now - lastRaw > 2000 && t.isNotBlank()) {
                lastRaw = now
                Core.prefs(this).edit().putString("raw", "[$p] [TIDAK TERBACA] " + t.take(1200)).apply()
            }
            return
        }
        val sig = "${order.inc}|${order.jem}|${order.ant}"
        if (sig == last && now - lastT < 15000) return
        last = sig; lastT = now
        val r = Core.eval(this, order)
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        Core.log(this, "[$p] $t", "$time ${r.label} Rp${Core.rp(order.inc)} ${"%.1f".format(Locale.US, order.jem + order.ant)}km bersih Rp${Core.rp(r.net)}")
        show(r)
    }

    private fun collect(n: AccessibilityNodeInfo, sb: StringBuilder, d: Int) {
        if (d > 40) return
        n.text?.let { sb.append(it).append(' ') }
        n.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, sb, d + 1) }
    }

    fun show(r: Core.Result) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        view?.let { try { wm.removeView(it) } catch (ex: Exception) {} }
        val bg = when (r.label) { "EMAS" -> 0xFFF5C518.toInt(); "BAGUS" -> 0xFF2ECC71.toInt(); else -> 0xFFE74C3C.toInt() }
        val tv = TextView(this).apply {
            text = "${r.label}\nBersih Rp${Core.rp(r.net)} · Rp${Core.rp(r.npk)}/km"
            textSize = 18f
            setTextColor(if (r.label == "EMAS") Color.BLACK else Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(40, 24, 40, 24)
            background = GradientDrawable().apply { setColor(bg); cornerRadius = 40f }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.y = 380
        wm.addView(tv, lp)
        view = tv
        h.removeCallbacksAndMessages(null)
        h.postDelayed({
            try { wm.removeView(tv) } catch (ex: Exception) {}
            if (view === tv) view = null
        }, 10000)
    }

    override fun onInterrupt() {}
}
