package com.cekorder
import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*

class MainActivity : Activity() {
    private val BG = 0xFF0B0B0C.toInt(); private val CARD = 0xFF17171A.toInt(); private val LINE = 0xFF2A2A2E.toInt()
    private val TX = 0xFFF2F2EE.toInt(); private val MU = 0xFF9A9A94.toInt(); private val AC = 0xFFF5C518.toInt()
    private val GR = 0xFF2ECC71.toInt(); private val RD = 0xFFE74C3C.toInt(); private val DK = 0xFF111111.toInt()
    private val fields = HashMap<String, EditText>()
    private lateinit var pk: EditText
    private lateinit var stCard: LinearLayout
    private lateinit var stTitle: TextView
    private lateinit var stSub: TextView
    private lateinit var stBtn: Button
    private lateinit var listBox: LinearLayout
    private lateinit var dbg: TextView

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun lp(w: Int, h: Int, top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(w, h).apply { topMargin = dp(top); bottomMargin = dp(bottom) }
    private fun rounded(c: Int, r: Int, stroke: Int = 0) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(1), stroke) }
    private fun tv(s: String, sz: Float, c: Int, bold: Boolean = false) = TextView(this).apply { text = s; textSize = sz; setTextColor(c); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun sec(s: String) = tv(s, 12f, MU, true).apply { letterSpacing = 0.08f; layoutParams = lp(WRAP_CONTENT, WRAP_CONTENT, 18, 8) }
    private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = rounded(CARD, 20, LINE); setPadding(dp(16), dp(16), dp(16), dp(16)); layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 0, 4) }
    private fun btn(s: String, primary: Boolean, f: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; stateListAnimator = null
        setTextColor(if (primary) DK else TX); background = if (primary) rounded(AC, 14) else rounded(0, 14, LINE)
        setOnClickListener { f() }; layoutParams = lp(MATCH_PARENT, dp(50), 10, 0)
    }
    private fun colorOf(l: String) = if (l == "EMAS") AC else if (l == "BAGUS") GR else RD
    private fun chip(l: String) = TextView(this).apply {
        text = l; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        setTextColor(if (l == "EMAS") DK else 0xFFFFFFFF.toInt()); background = rounded(colorOf(l), 8); setPadding(dp(8), dp(4), dp(8), dp(4))
    }
    private fun field(label: String, key: String?, value: String): LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(tv(label, 12f, MU))
        val et = EditText(this).apply {
            inputType = if (key != null) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
            setText(value); setTextColor(TX); textSize = 16f; setSingleLine()
            background = rounded(BG, 12, LINE); setPadding(dp(12), dp(10), dp(12), dp(10)); layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 4, 0)
        }
        if (key != null) fields[key] = et else pk = et
        box.addView(et); return box
    }
    private fun num(k: String, label: String) = field(label, k, Core.get(this, k).toString().removeSuffix(".0"))
    private fun row(a: View, b: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 10, 0)
        addView(a, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        addView(b, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
    }
    private fun serviceOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains("$packageName/") && s.contains("OrderService")
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = BG; window.navigationBarColor = BG
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(20), dp(16), dp(32)) }
        col.addView(tv("Cek Order", 30f, TX, true))
        col.addView(tv("Cek dulu sebelum ambil. Biar tidak boncos.", 13f, MU))

        stCard = card(); (stCard.layoutParams as LinearLayout.LayoutParams).topMargin = dp(16)
        stTitle = tv("", 18f, TX, true); stSub = tv("", 13f, MU).apply { layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 4, 0) }
        stBtn = btn("", true) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        stCard.addView(stTitle); stCard.addView(stSub); stCard.addView(stBtn)
        stCard.addView(btn("Tes kartu", false) {
            val s = OrderService.inst
            if (s == null) Toast.makeText(this, "Aktifkan layanan dulu", Toast.LENGTH_SHORT).show()
            else s.show(Core.Result("EMAS", 12000.0, 2800.0))
        })
        col.addView(stCard)

        col.addView(sec("ORDER TERBARU"))
        listBox = card(); col.addView(listBox)

        col.addView(sec("BIAYA DAN BATAS LABEL"))
        val set = card()
        set.addView(row(num("bbm", "Harga BBM (Rp/liter)"), num("kmpl", "Km per liter")))
        set.addView(row(num("servis", "Servis (Rp/km)"), num("komisi", "Potongan app (%)")))
        set.addView(row(num("emas", "EMAS mulai (Rp/km)"), num("bagus", "BAGUS mulai (Rp/km)")))
        set.addView(field("Hanya baca aplikasi ini (nama paket, pisahkan koma)", null, Core.pkgs(this)).apply { layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 14, 0) })
        set.addView(btn("Simpan", true) {
            val e = Core.prefs(this).edit()
            fields.forEach { (k, v) -> v.text.toString().toFloatOrNull()?.let { e.putFloat(k, it) } }
            e.putString("pkgs2", pk.text.toString().ifBlank { Core.DEF_PKGS }); e.apply()
            Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show()
        })
        col.addView(set)

        dbg = tv("", 11f, MU).apply { visibility = View.GONE; typeface = Typeface.MONOSPACE; setTextIsSelectable(true); layoutParams = lp(MATCH_PARENT, WRAP_CONTENT, 8, 0) }
        col.addView(btn("Lihat teks debug", false) { dbg.visibility = if (dbg.visibility == View.GONE) View.VISIBLE else View.GONE })
        col.addView(dbg)
        col.addView(tv("Hasil adalah estimasi dari pengaturanmu. Keputusan ambil atau lewati tetap di tanganmu. Aplikasi tidak pernah menerima order otomatis.", 11f, MU).apply { layoutParams = lp(WRAP_CONTENT, WRAP_CONTENT, 18, 0) })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(BG); isFillViewport = true
            addView(col, FrameLayout.LayoutParams(minOf(resources.displayMetrics.widthPixels, dp(560)), WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        })
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        val on = serviceOn()
        stCard.background = rounded(if (on) 0xFF10301D.toInt() else 0xFF35171A.toInt(), 20, if (on) GR else RD)
        stTitle.text = if (on) "Layanan aktif" else "Layanan belum aktif"
        stSub.text = if (on) "Buka Grab, Gojek, atau Shopee Driver. Kartu muncul otomatis saat ada order." else "Aktifkan Cek Order di pengaturan Aksesibilitas supaya bisa membaca order."
        stBtn.text = if (on) "Pengaturan Aksesibilitas" else "Aktifkan sekarang"

        val p = Core.prefs(this)
        val lines = (p.getString("hist", "") ?: "").lines().filter { it.isNotBlank() }
        listBox.removeAllViews()
        val labels = listOf("EMAS", "BAGUS", "SAMPAH")
        val tiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { i, l ->
            val n = lines.count { it.split(" ").getOrNull(1) == l }
            val t = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = rounded(BG, 14, LINE); setPadding(0, dp(10), 0, dp(10))
                addView(tv("$n", 22f, colorOf(l), true)); addView(tv(l, 11f, MU))
            }
            tiles.addView(t, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = dp(8) })
        }
        listBox.addView(tiles)
        if (lines.isEmpty()) listBox.addView(tv("Belum ada order terbaca. Buka aplikasi driver dan tunggu order masuk.", 13f, MU).apply { layoutParams = lp(WRAP_CONTENT, WRAP_CONTENT, 12, 0) })
        lines.take(10).forEach { ln ->
            val q = ln.split(" ")
            if (q.size < 6) return@forEach
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, dp(4)) }
            val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            mid.addView(tv("${q[2]} · ${q[3]}", 14f, TX, true)); mid.addView(tv("bersih ${q[5]}", 12f, MU))
            r.addView(chip(q[1])); r.addView(mid, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = dp(12) }); r.addView(tv(q[0], 12f, MU))
            listBox.addView(r)
        }
        dbg.text = "Aplikasi terakhir terlihat:\n" + (p.getString("recent", "") ?: "") + "\n\nTeks layar terakhir:\n" + (p.getString("raw", "") ?: "")
    }
}
