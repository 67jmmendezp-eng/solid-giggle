package es.vidacontigo

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

class Result(val text: String, val emergency: Boolean = false, val med: Med? = null)

object Assistant {
    private var pending: Pair<String, LocalDate>? = null
    private val days = mapOf("lunes" to DayOfWeek.MONDAY, "martes" to DayOfWeek.TUESDAY, "miercoles" to DayOfWeek.WEDNESDAY,
        "jueves" to DayOfWeek.THURSDAY, "viernes" to DayOfWeek.FRIDAY, "sabado" to DayOfWeek.SATURDAY, "domingo" to DayOfWeek.SUNDAY)

    private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private fun parseTime(t: String): LocalTime? {
        val m = Regex("(?:a las|a la|sobre las)\\s*(\\d{1,2})(?:[:.h]\\s*(\\d{2}))?(?:\\s*y\\s*(media|cuarto))?").find(t)
            ?: Regex("\\b(\\d{1,2})[:.](\\d{2})\\b").find(t) ?: return null
        var h = m.groupValues[1].toInt()
        val min = when (m.groupValues.getOrElse(3) { "" }) { "media" -> 30; "cuarto" -> 15; else -> m.groupValues[2].toIntOrNull() ?: 0 }
        if (Regex("tarde|noche").containsMatchIn(t) && h < 12) h += 12
        return if (h in 0..23 && min in 0..59) LocalTime.of(h, min) else null
    }

    private fun parseDate(t0: String, tm: LocalTime?): LocalDate {
        val t = t0.replace("de la manana", "").replace("por la manana", "")
        val today = LocalDate.now()
        return when {
            "pasado manana" in t -> today.plusDays(2)
            "manana" in t -> today.plusDays(1)
            "hoy" in t -> today
            else -> days.entries.firstOrNull { it.key in t }?.let { today.with(TemporalAdjusters.next(it.value)) }
                ?: if (tm != null && LocalDateTime.of(today, tm).isBefore(LocalDateTime.now())) today.plusDays(1) else today
        }
    }

    private fun cleanTitle(raw: String): String {
        var n = raw.replace(Regex("(?i)^\\s*(por favor,?\\s*)?(recu[eé]rdame|av[ií]same|a[ñn]ade|a[ñn]ademe|apunta|agrega|pon(me)?|guarda|crea)( que)?"), "")
            .replace(Regex("(?i)pasado ma[ñn]ana|ma[ñn]ana|hoy"), "")
            .replace(Regex("(?i)(el )?(lunes|martes|mi[eé]rcoles|jueves|viernes|s[aá]bado|domingo)"), "")
            .replace(Regex("(?i)(a las|a la|sobre las)\\s*\\d{1,2}([:.h]\\s*\\d{2})?(\\s*y\\s*(media|cuarto))?(\\s*de la (ma[ñn]ana|tarde|noche))?"), "")
            .replace(Regex("(?i)^\\s*(una|un|la|el)\\s+(tarea|alarma|recordatorio)( de| para| que)?"), "")
            .replace(Regex("(?i)^\\s*(una|un)\\s+"), "").trim().trimEnd(',', '.')
        if (n.isBlank()) n = "Recordatorio"
        return n.replaceFirstChar { it.uppercase() }
    }

    private fun addReminder(c: Context, title: String, d: LocalDate, t: LocalTime?, rep: String = ""): Result {
        Store.addRem(c, Reminder(System.currentTimeMillis(), title, d, t, rep))
        return Result("Hecho. He añadido «$title» ${if (d == LocalDate.now()) "para hoy" else "el $d"}${t?.let { " a las $it" } ?: ""}.")
    }

    private suspend fun remote(hist: List<Pair<String, String>>, msg: String): JSONObject? = withContext(Dispatchers.IO) {
        val url = Store.serverUrl
        if (url.isBlank()) return@withContext null
        runCatching {
            val c = URL(url.trimEnd('/') + "/chat").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.connectTimeout = 10000; c.readTimeout = 40000; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("message", msg).put("today", LocalDate.now().toString())
                .put("now", LocalTime.now().withSecond(0).withNano(0).toString())
                .put("history", JSONArray(hist.takeLast(6).map { JSONObject().put("role", it.first).put("content", it.second) }))
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            if (c.responseCode == 200) JSONObject(c.inputStream.bufferedReader().readText()) else null
        }.getOrNull()
    }

    suspend fun handle(raw: String, hist: List<Pair<String, String>>, c: Context): Result {
        val t = norm(raw)
        if (Regex("suicid|matarme|quitarme la vida|hacerme dano|no quiero vivir|autolesi").containsMatchIn(t))
            return Result("Siento mucho que estés sufriendo así. No tienes que pasar por esto a solas. Por favor, habla ahora con una persona: llama al 112, o al 024 (línea de atención a la conducta suicida).", emergency = true)
        pending?.let { p -> parseTime(t)?.let { tm -> pending = null; return addReminder(c, p.first, p.second, tm) } }
        val verbs = Regex("recuerd|avisa|alarma|recordatorio|anad|apunta|agrega|^pon|guarda|crea")
        val isMed = Regex("pastilla|medic|medicina").containsMatchIn(t)
        if (verbs.containsMatchIn(t) && !isMed) {
            val tm = parseTime(t)
            val title = cleanTitle(raw)
            if (tm == null) { pending = title to parseDate(t, null); return Result("¿A qué hora quieres que te lo recuerde? Por ejemplo: «a las 9:30».") }
            return addReminder(c, title, parseDate(t, tm), tm)
        }
        if (Regex("que tengo|que hago|agenda").containsMatchIn(t)) {
            val d = if ("manana" in t) LocalDate.now().plusDays(1) else LocalDate.now()
            val l = Store.doses(d).filter { it.state == 'P' }.map { "${it.time} · medicación: ${it.med.name}" } +
                Store.rems.filter { Store.occurs(it, d) && !Store.isDone(it, d) }.sortedBy { it.time ?: LocalTime.MAX }.map { "${it.time ?: "Todo el día"} · ${it.title}" }
            return Result(if (l.isEmpty()) "No tienes nada programado." else "Esto es lo que tienes:\n" + l.joinToString("\n"))
        }
        if (!verbs.containsMatchIn(t) && Regex("pastilla|medic|tomar").containsMatchIn(t)) {
            val x = Store.doses(LocalDate.now()).firstOrNull { it.state == 'P' }
            return Result(if (x != null) "Tu próxima toma es a las ${x.time}: ${x.med.name}. Tú confirmas cuándo la tomas." else "No tienes tomas pendientes hoy. Yo no puedo cambiar dosis ni tratamientos: eso lo decide tu médico.")
        }
        val j = remote(hist, raw) ?: return Result(
            if (Store.serverUrl.isBlank()) "La IA no está configurada todavía (Ayuda > Servidor del asistente). Mientras tanto puedo apuntar avisos: «Recuérdame mañana a las 9 tomar agua»."
            else "No he podido conectar con la IA ahora. Inténtalo de nuevo.")
        var emer = false; var med: Med? = null
        val done = StringBuilder()
        val a = j.optJSONArray("actions") ?: JSONArray()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i); val inp = o.getJSONObject("input")
            runCatching {
                when (o.getString("name")) {
                    "crear_aviso" -> {
                        val h = inp.optString("hora").takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) }
                        val rep = inp.optString("repeticion").takeIf { it in listOf("d", "w", "m", "y") } ?: ""
                        addReminder(c, inp.getString("titulo").take(120), LocalDate.parse(inp.getString("fecha")), h, rep)
                        done.append("\n✓ Añadido: ${inp.getString("titulo")}")
                    }
                    "anadir_medicamento" -> med = Med(System.currentTimeMillis(), inp.getString("nombre").take(80),
                        inp.optString("dosis").take(80).ifBlank { "Según receta" }, listOf(LocalTime.parse(inp.getString("hora"))), emptySet(), null)
                    "llamar_emergencias" -> emer = true
                }
            }
        }
        val txt = (j.optString("text") + done).trim().ifBlank { "No he podido hacer eso." }
        return Result(txt, emer, med)
    }
}
