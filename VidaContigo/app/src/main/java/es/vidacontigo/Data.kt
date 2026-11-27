package es.vidacontigo

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** days: 1=lunes..7=domingo; vacío = todos los días */
data class Med(val id: Long, val name: String, val dose: String, val times: List<LocalTime>, val days: Set<Int>, val stock: Int?)
/** repeat: "" | d | w | m | y */
data class Reminder(val id: Long, val title: String, val date: LocalDate, val time: LocalTime?, val repeat: String)
/** state: P pendiente, T tomada, S omitida */
data class Dose(val med: Med, val time: LocalTime, val key: String, val state: Char)

object Store {
    private lateinit var p: SharedPreferences
    val meds = mutableStateListOf<Med>()
    val rems = mutableStateListOf<Reminder>()
    val log = mutableStateMapOf<String, String>()
    var scale by mutableStateOf(1f)
    var voice by mutableStateOf(false)
    var contrast by mutableStateOf(false)
    var userName by mutableStateOf("")
    var autoMic by mutableStateOf(false)
    var serverUrl: String
        get() = p.getString("url", "") ?: ""
        set(v) { p.edit().putString("url", v.trim()).apply() }
    var consent: Boolean
        get() = p.getBoolean("ok", false)
        set(v) { p.edit().putBoolean("ok", v).apply() }

    private fun strs(a: JSONArray) = (0 until a.length()).map { a.getString(it) }

    fun init(c: Context) {
        if (::p.isInitialized) return
        p = c.applicationContext.getSharedPreferences("vc", Context.MODE_PRIVATE)
        scale = p.getFloat("scale", 1f); voice = p.getBoolean("voice", false); contrast = p.getBoolean("hc", false)
        userName = p.getString("name", "") ?: ""
        runCatching {
            val a = JSONArray(p.getString("meds", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                meds.add(Med(o.getLong("id"), o.getString("n"), o.getString("d"),
                    strs(o.getJSONArray("t")).map { LocalTime.parse(it) },
                    strs(o.getJSONArray("w")).map { it.toInt() }.toSet(),
                    if (o.has("s")) o.getInt("s") else null))
            }
        }
        runCatching {
            val a = JSONArray(p.getString("rems", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                rems.add(Reminder(o.getLong("id"), o.getString("t"), LocalDate.parse(o.getString("d")),
                    o.optString("h").takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) }, o.optString("r")))
            }
        }
        runCatching {
            val o = JSONObject(p.getString("log", "{}"))
            o.keys().forEach { log[it] = o.getString(it) }
        }
    }

    fun save() {
        val m = JSONArray()
        meds.forEach { md ->
            val o = JSONObject().put("id", md.id).put("n", md.name).put("d", md.dose)
                .put("t", JSONArray(md.times.map { it.toString() })).put("w", JSONArray(md.days.toList()))
            md.stock?.let { o.put("s", it) }
            m.put(o)
        }
        val r = JSONArray()
        rems.forEach { r.put(JSONObject().put("id", it.id).put("t", it.title).put("d", it.date.toString()).put("h", it.time?.toString() ?: "").put("r", it.repeat)) }
        p.edit().putString("meds", m.toString()).putString("rems", r.toString()).putString("log", JSONObject(log.toMap()).toString()).apply()
    }

    fun savePrefs() { p.edit().putFloat("scale", scale).putBoolean("voice", voice).putBoolean("hc", contrast).putString("name", userName).apply() }

    fun key(d: LocalDate, m: Med, t: LocalTime) = "$d|${m.id}|$t"

    fun doses(d: LocalDate): List<Dose> =
        meds.filter { it.days.isEmpty() || d.dayOfWeek.value in it.days }
            .flatMap { m -> m.times.map { t -> val k = key(d, m, t); Dose(m, t, k, when (log[k]) { "T" -> 'T'; "S" -> 'S'; else -> 'P' }) } }
            .sortedBy { it.time }

    fun occurs(r: Reminder, d: LocalDate): Boolean {
        if (d == r.date) return true
        if (d.isBefore(r.date)) return false
        return when (r.repeat) {
            "d" -> true
            "w" -> ChronoUnit.DAYS.between(r.date, d) % 7 == 0L
            "m" -> r.date.dayOfMonth == d.dayOfMonth
            "y" -> r.date.dayOfMonth == d.dayOfMonth && r.date.month == d.month
            else -> false
        }
    }

    fun isDone(r: Reminder, d: LocalDate) = log["R|${r.id}|$d"] == "T"

    /** Solo se llama cuando la persona pulsa el botón: la app nunca marca una toma por su cuenta. */
    fun take(c: Context, d: Dose, state: String) {
        log[d.key] = state
        if (state == "T") d.med.stock?.let { s ->
            val i = meds.indexOfFirst { it.id == d.med.id }
            if (i >= 0 && s > 0) meds[i] = meds[i].copy(stock = s - 1)
        }
        save(); Alarms.scheduleAll(c)
    }
    fun addMed(c: Context, m: Med) { meds.add(m); save(); Alarms.scheduleAll(c) }
    fun delMed(c: Context, m: Med) { Alarms.cancel(c, *Alarms.medIds(m).toTypedArray()); meds.remove(m); save() }
    fun addRem(c: Context, r: Reminder) { rems.add(r); save(); Alarms.scheduleAll(c) }
    fun delRem(c: Context, r: Reminder) { Alarms.cancel(c, "r${r.id}"); rems.remove(r); save() }
    fun wipe(c: Context) {
        meds.forEach { Alarms.cancel(c, *Alarms.medIds(it).toTypedArray()) }
        rems.forEach { Alarms.cancel(c, "r${it.id}") }
        meds.clear(); rems.clear(); log.clear(); save(); userName = ""; savePrefs()
    }
}
