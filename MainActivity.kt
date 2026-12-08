package com.cekorder
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private val fields = HashMap<String, EditText>()
    private lateinit var logTv: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = (16 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p) }
        fun tv(s: String, sz: Float = 14f) = TextView(this).apply { text = s; textSize = sz }.also { col.addView(it) }
        tv("Cek Order", 26f)
        tv("1) Tekan tombol di bawah, cari Cek Order, aktifkan.\n2) Buka Grab/Gojek/Shopee Driver. Kartu EMAS/BAGUS/SAMPAH muncul otomatis saat ada order. Order tidak pernah diterima otomatis.")
        col.addView(Button(this).apply {
            text = "Buka pengaturan Aksesibilitas"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        tv("Biaya dan batas label", 16f)
        val names = mapOf("bbm" to "Harga BBM (Rp/liter)", "kmpl" to "Km per liter motor", "servis" to "Servis dan ban (Rp/km)",
            "komisi" to "Potongan aplikasi (%), 0 jika sudah bersih", "emas" to "EMAS jika bersih/km mulai (Rp)", "bagus" to "BAGUS jika bersih/km mulai (Rp)")
        Core.defaults.keys.forEach { k ->
            tv(names[k]!!, 12f)
            val et = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(Core.get(this@MainActivity, k).toString().removeSuffix(".0"))
            }
            fields[k] = et; col.addView(et)
        }
        col.addView(Button(this).apply {
            text = "Simpan"
            setOnClickListener {
                val e = Core.prefs(this@MainActivity).edit()
                fields.forEach { (k, v) -> v.text.toString().toFloatOrNull()?.let { e.putFloat(k, it) } }
                e.apply(); Toast.makeText(this@MainActivity, "Tersimpan", Toast.LENGTH_SHORT).show()
            }
        })
        tv("Order terakhir terdeteksi", 16f)
        logTv = tv("", 12f)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        val p = Core.prefs(this)
        logTv.text = (p.getString("hist", "") ?: "").ifBlank { "Belum ada." } +
            "\n\nTeks layar terakhir yang dibaca (untuk debug):\n" + (p.getString("raw", "") ?: "")
    }
}
