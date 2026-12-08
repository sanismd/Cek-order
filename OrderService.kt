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
    private val pk = listOf("grab", "gojek", "gopartner", "shopee", "goto")

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val p = e.packageName?.toString() ?: return
        if (pk.none { p.contains(it) }) return
        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collect(root, sb, 0)
        val t = sb.toString()
        val o = Core.parse(t) ?: return
        val sig = "${o.inc}|${o.jem}|${o.ant}"
        val now = System.currentTimeMillis()
        if (sig == last && now - lastT < 15000) return
        last = sig; lastT = now
        val r = Core.eval(this, o)
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        Core.log(this, t, "$time ${r.label} Rp${Core.rp(o.inc)} ${o.jem + o.ant}km bersih Rp${Core.rp(r.net)}")
        show(r)
    }

    private fun collect(n: AccessibilityNodeInfo, sb: StringBuilder, d: Int) {
        if (d > 40) return
        n.text?.let { sb.append(it).append(' ') }
        n.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, sb, d + 1) }
    }

    private fun show(r: Core.Result) {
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
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.y = 160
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
