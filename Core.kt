package com.cekorder
import android.content.Context
import java.util.Locale

object Core {
    val defaults = linkedMapOf("bbm" to 10000f, "kmpl" to 40f, "servis" to 150f, "komisi" to 0f, "emas" to 2500f, "bagus" to 1500f)
    data class Order(val inc: Double, val jem: Double, val ant: Double)
    data class Result(val label: String, val net: Double, val npk: Double)
    const val DEF_PKGS = "com.shopee.foody.driver,com.grabtaxi.driver2,com.gojek.partner"
    fun prefs(c: Context) = c.getSharedPreferences("cfg", 0)
    fun pkgs(c: Context): String = prefs(c).getString("pkgs2", DEF_PKGS)!!
    fun isDriver(c: Context, p: String) = pkgs(c).split(",").map { it.trim() }.filter { it.isNotEmpty() }.any { p.startsWith(it) }
    fun get(c: Context, k: String) = prefs(c).getFloat(k, defaults[k]!!)
    private val rpRe = Regex("""Rp\s?([\d.]{3,})""")
    private val kmRe = Regex("""(\d+(?:[.,]\d+)?)\s?km""", RegexOption.IGNORE_CASE)

    fun parse(t: String): Order? {
        val a = rpRe.findAll(t).mapNotNull { it.groupValues[1].replace(".", "").toDoubleOrNull() }.filter { it in 3000.0..2000000.0 }.toList()
        val k = kmRe.findAll(t).mapNotNull { it.groupValues[1].replace(",", ".").toDoubleOrNull() }.filter { it in 0.1..100.0 }.toList()
        if (a.isEmpty() || k.isEmpty()) return null
        return if (k.size >= 2) Order(a.first(), k[0], k[1]) else Order(a.first(), 0.0, k[0])
    }

    fun eval(c: Context, o: Order): Result {
        val km = o.jem + o.ant
        val cpk = get(c, "bbm") / maxOf(get(c, "kmpl"), 1f) + get(c, "servis")
        val net = o.inc * (1 - get(c, "komisi") / 100.0) - km * cpk
        val npk = net / km
        val l = if (npk >= get(c, "emas")) "EMAS" else if (npk >= get(c, "bagus")) "BAGUS" else "SAMPAH"
        return Result(l, net, npk)
    }

    fun rp(d: Double): String = "%,d".format(Locale("in", "ID"), d.toLong())

    fun log(c: Context, raw: String, line: String) {
        val p = prefs(c)
        val old = p.getString("hist", "")!!.lines().filter { it.isNotBlank() }.take(29)
        p.edit().putString("raw", raw.take(1200)).putString("hist", (listOf(line) + old).joinToString("\n")).apply()
    }
}
