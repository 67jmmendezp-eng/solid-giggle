@file:OptIn(ExperimentalMaterial3Api::class)
package es.vidacontigo

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES = Locale("es", "ES")

fun pickTime(c: Context, onPick: (LocalTime) -> Unit) = TimePickerDialog(c, { _, h, m -> onPick(LocalTime.of(h, m)) }, 8, 0, true).show()
fun dial112(c: Context) { runCatching { c.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

/** Envía por mensaje la última ubicación conocida. Solo se ejecuta cuando la persona pulsa el botón. */
fun shareLocation(c: Context) {
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return
    val names = runCatching { lm.getProviders(true) }.getOrNull() ?: emptyList<String>()
    val loc = names.mapNotNull { n -> runCatching { lm.getLastKnownLocation(n) }.getOrNull() }.maxByOrNull { it.time }
    if (loc == null) {
        Toast.makeText(c, "No encuentro tu ubicación. Activa el GPS e inténtalo de nuevo.", Toast.LENGTH_LONG).show()
        return
    }
    val text = "Necesito ayuda. Estoy aquí: https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { c.startActivity(Intent.createChooser(send, "Enviar mi ubicación").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

class LocState(val has: Boolean, val act: () -> Unit)

@Composable fun rememberLoc(): LocState {
    val ctx = LocalContext.current
    fun granted() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    var has by remember { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> has = r.values.any { v -> v } }
    return LocState(has) {
        if (has || granted()) { has = true; shareLocation(ctx) }
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

@Composable fun Title(t: String) = Text(t, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink, modifier = Modifier.padding(bottom = 4.dp))
@Composable fun Sub(t: String) = Text(t, fontSize = 15.sp, color = Pal.sub)

/* ======================= INICIO ======================= */

@Composable fun Hero(name: String) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalTime.now(); delay(1000) } }
    val h = now.hour
    val shape = RoundedCornerShape(32.dp)
    val dateText = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)).replaceFirstChar { it.uppercase() }
    Box(
        Modifier.fillMaxWidth()
            .shadow(if (Pal.hc) 0.dp else 10.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x44000000))
            .clip(shape).background(if (Pal.hc) SolidColor(Color.Black) else SolidColor(Color(0xFF12704F)))
    ) {
        if (!Pal.hc) HeroArt(Modifier.matchParentSize())
        Column(Modifier.padding(22.dp)) {
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")), color = Color.White, fontSize = capSp(46f, 1f), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(dateText, color = Color.White.copy(alpha = 0.92f), fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(0.55f).height(1.dp).background(Color.White.copy(alpha = 0.35f)))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (name.isBlank()) "¡Hola!" else "¡Hola, $name!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(8.dp))
                SmileIcon(32.dp)
            }
            Text(if (h < 13) "Que tengas un gran día" else if (h < 20) "Que tengas una buena tarde" else "Que descanses bien",
                color = Color.White, fontSize = 17.sp)
        }
    }
}

@Composable fun MiniCard(
    brush: Brush, art: @Composable () -> Unit, label: String, title: String, sub: String,
    button: String, buttonBrush: Brush, modifier: Modifier, onCard: () -> Unit, onButton: () -> Unit
) {
    Glass(brush, modifier, radius = 26.dp, onClick = onCard) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            art()
            Spacer(Modifier.width(8.dp))
            Label(label)
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = Pal.ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
        Text(sub, color = Pal.sub, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        PillButton(button, buttonBrush, Color.White, Modifier.fillMaxWidth().padding(top = 10.dp), fontSize = 16.sp, onClick = onButton)
    }
}

@Composable fun Home(go: (Int) -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    val loc = rememberLoc()
    val nx = Store.doses(today).firstOrNull { it.state == 'P' }
    val up = Store.rems.filter { Store.occurs(it, today) && !Store.isDone(it, today) }.minByOrNull { it.time ?: LocalTime.MAX }
    val orange = if (Pal.hc) SolidColor(Color.Black) else Brush.linearGradient(listOf(Color(0xFFF5A53A), Color(0xFFE07B12)))
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Hero(Store.userName)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniCard(
                Pal.tint(Color(0xFFE2EEFF), Color(0xFFC9DDFF)), { PillArt(54.dp) }, "Próxima dosis",
                nx?.med?.name ?: "Todo al día", if (nx != null) "Hoy · ${nx.time}" else "Sin tomas pendientes",
                if (nx != null) "Ya la tomé" else "Ver salud", Pal.primary(), Modifier.weight(1f).fillMaxHeight(),
                { go(2) }, { if (nx != null) Store.take(ctx, nx, "T") else go(2) }
            )
            MiniCard(
                Pal.tint(Color(0xFFFFF0D6), Color(0xFFFFDDA6)), { CalendarArt(54.dp) }, "Próximo evento",
                up?.title ?: "Sin avisos", if (up != null) "Hoy · ${up.time ?: "todo el día"}" else "Hoy está libre",
                if (up != null) "Ver detalles" else "Abrir agenda", orange, Modifier.weight(1f).fillMaxHeight(),
                { go(3) }, { go(3) }
            )
        }
        Spacer(Modifier.height(12.dp))
        Glass(Pal.tint(Color(0xFFEBE0FF), Color(0xFFCFBBFF)), Modifier.fillMaxWidth(), onClick = { go(1) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RobotArt(104.dp, 92.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Asistente VidaContigo", color = Pal.ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("¿En qué puedo ayudarte?", color = Pal.sub, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    PillButton("Hablar", SolidColor(if (Pal.hc) Color.Black else Color(0xFF4B3A9E)), Color.White,
                        icon = { IcMic(Color.White, 22.dp) }) { Store.autoMic = true; go(1) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Glass(Pal.tint(Color(0xFFFFE4E7), Color(0xFFFFC6CD)), Modifier.fillMaxWidth(), onClick = { go(2) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeartPulseArt(76.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tu salud", color = Pal.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tu medicación y tus tomas, siempre a mano.", color = Pal.sub, fontSize = 15.sp)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    IcChevron(Pal.ink, 20.dp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Glass(Pal.tint(Color(0xFFEFF7DC), Color(0xFFD9EDC2)), Modifier.fillMaxWidth(), radius = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PinArt(50.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (loc.has) "Compartir mi ubicación" else "¿Quieres compartir tu ubicación?", color = Pal.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Para enviarla a un familiar si necesitas ayuda.", color = Pal.sub, fontSize = 14.sp)
                }
            }
            PillButton(if (loc.has) "Enviar ahora" else "Activar", Pal.primary(), Color.White, Modifier.fillMaxWidth().padding(top = 10.dp), fontSize = 16.sp) { loc.act() }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/* ======================= SALUD ======================= */

@Composable fun Health() {
    val ctx = LocalContext.current; val today = LocalDate.now()
    var name by remember { mutableStateOf("") }; var dose by remember { mutableStateOf("") }; var stock by remember { mutableStateOf("") }
    val times = remember { mutableStateListOf<LocalTime>() }; val days = remember { mutableStateListOf<Int>() }
    val doses = Store.doses(today)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Title("Mi medicación de hoy")
        Card2 {
            if (doses.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PillArt(56.dp); Spacer(Modifier.width(12.dp))
                    Text("Sin medicación registrada. Añade tu primer medicamento más abajo.", color = Pal.sub, fontSize = 16.sp)
                }
            }
            doses.forEach { d ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${d.time} · ${d.med.name}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Pal.ink)
                        Text(d.med.dose, color = Pal.sub, fontSize = 15.sp)
                    }
                    when (d.state) {
                        'T' -> {
                            val fg = if (Pal.hc) Color.White else Pal.green
                            StatusChip("Tomada", if (Pal.hc) Color.Black else Color(0xFFD5F0E1), fg, { IcCheck(fg, 16.dp) })
                        }
                        'S' -> StatusChip("Omitida", if (Pal.hc) Color(0xFFDDDDDD) else Color(0xFFE8E8E4), Pal.ink)
                        else -> StatusChip("Pendiente", if (Pal.hc) Color(0xFFFFEB3B) else Color(0xFFFFE9C2), if (Pal.hc) Color.Black else Color(0xFF8A5200))
                    }
                }
                if (d.state == 'P') Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { Big("Tomada") { Store.take(ctx, d, "T") } }
                    Box(Modifier.weight(1f)) { Big("Omitir", false) { Store.take(ctx, d, "S") } }
                }
            }
            Spacer(Modifier.height(8.dp))
            Sub("Una toma solo se marca como tomada cuando tú lo confirmas.")
        }
        Card2 {
            Text("Añadir medicamento", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, shape = FieldShape, colors = fieldColors())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(dose, { dose = it }, Modifier.fillMaxWidth(), label = { Text("Dosis (como en tu receta)") }, shape = FieldShape, colors = fieldColors())
            Spacer(Modifier.height(8.dp))
            Text("Horas: " + if (times.isEmpty()) "ninguna" else times.sorted().joinToString(", "), color = Pal.ink, fontSize = 16.sp)
            Big("Añadir hora", false) { pickTime(ctx) { if (it !in times) times.add(it) } }
            Spacer(Modifier.height(8.dp))
            Text("Días (sin marcar = todos)", color = Pal.ink, fontSize = 16.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D").forEach { (n, l) ->
                    FilterChip(n in days, { if (n in days) days.remove(n) else days.add(n) }, { Text(l) }, Modifier.padding(end = 6.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(stock, { stock = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Pastillas que tienes (opcional)") }, shape = FieldShape, colors = fieldColors())
            Big("Guardar medicamento") {
                if (name.isNotBlank()) {
                    Store.addMed(ctx, Med(System.currentTimeMillis(), name.trim(), dose.ifBlank { "Según receta" },
                        times.sorted().ifEmpty { listOf(LocalTime.of(9, 0)) }, days.toSet(), stock.toIntOrNull()))
                    name = ""; dose = ""; stock = ""; times.clear(); days.clear()
                }
            }
            Spacer(Modifier.height(8.dp))
            Sub("La app no diagnostica ni cambia dosis. Consulta siempre con tu médico o farmacéutico.")
        }
        if (Store.meds.isNotEmpty()) Card2 {
            Text("Mis medicamentos", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            Store.meds.toList().forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Pal.ink)
                        Text(m.times.joinToString(", ") + (m.stock?.let { " · quedan $it" } ?: ""), color = Pal.sub, fontSize = 15.sp)
                        if ((m.stock ?: 99) <= 5) Text("Renueva la receta pronto", color = Pal.red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    TextButton({ Store.delMed(ctx, m) }) { Text("Quitar", color = Pal.red, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/* ======================= AGENDA ======================= */

@Composable fun Agenda() {
    val ctx = LocalContext.current
    var ym by remember { mutableStateOf(YearMonth.now()) }; var sel by remember { mutableStateOf(LocalDate.now()) }
    var title by remember { mutableStateOf("") }; var time by remember { mutableStateOf<LocalTime?>(null) }; var rep by remember { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Card2 {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Pal.soft).clickable { ym = ym.minusMonths(1) }, contentAlignment = Alignment.Center) {
                    IcChevron(Pal.green, 20.dp, left = true)
                }
                Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", ES)).replaceFirstChar { it.uppercase() }, Modifier.weight(1f),
                    textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Pal.ink)
                Box(Modifier.size(44.dp).clip(CircleShape).background(Pal.soft).clickable { ym = ym.plusMonths(1) }, contentAlignment = Alignment.Center) {
                    IcChevron(Pal.green, 20.dp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row { listOf("L", "M", "X", "J", "V", "S", "D").forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Pal.sub, fontWeight = FontWeight.Bold) } }
            val off = ym.atDay(1).dayOfWeek.value - 1
            for (r in 0 until (off + ym.lengthOfMonth() + 6) / 7) Row {
                for (c in 0 until 7) {
                    val n = r * 7 + c - off + 1
                    if (n < 1 || n > ym.lengthOfMonth()) Spacer(Modifier.weight(1f)) else {
                        val d = ym.atDay(n); val has = Store.rems.any { Store.occurs(it, d) }
                        val shape = RoundedCornerShape(16.dp)
                        Box(
                            Modifier.weight(1f).padding(2.dp).heightIn(min = 48.dp).clip(shape)
                                .background(if (d == sel) Pal.green else Color.Transparent)
                                .then(if (d == LocalDate.now() && d != sel) Modifier.border(2.dp, Pal.green, shape) else Modifier)
                                .clickable { sel = d },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$n", color = if (d == sel) Color.White else Pal.ink, fontWeight = if (has) FontWeight.ExtraBold else FontWeight.Normal, fontSize = 17.sp)
                                Box(Modifier.size(5.dp).clip(CircleShape).background(if (has) (if (d == sel) Color.White else Pal.accent) else Color.Transparent))
                            }
                        }
                    }
                }
            }
        }
        Card2 {
            Text(sel.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)).replaceFirstChar { it.uppercase() }, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            val l = Store.rems.filter { Store.occurs(it, sel) }.sortedBy { it.time ?: LocalTime.MAX }
            if (l.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nada apuntado este día.", color = Pal.sub, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                CalendarArt(48.dp)
            }
            l.forEach { r ->
                val done = Store.isDone(r, sel)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${r.time ?: "Todo el día"}${if (r.repeat.isNotEmpty()) " · se repite" else ""}", color = Pal.sub, fontSize = 14.sp)
                        Text(r.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Pal.ink)
                    }
                    if (done) {
                        val fg = if (Pal.hc) Color.White else Pal.green
                        StatusChip("Hecho", if (Pal.hc) Color.Black else Color(0xFFD5F0E1), fg, { IcCheck(fg, 16.dp) })
                    } else TextButton({ Store.log["R|${r.id}|$sel"] = "T"; Store.save(); Alarms.scheduleAll(ctx) }) { Text("Hecho", fontWeight = FontWeight.Bold, color = Pal.green) }
                    TextButton({ Store.delRem(ctx, r) }) { Text("Borrar", fontWeight = FontWeight.Bold, color = Pal.red) }
                }
            }
        }
        Card2 {
            Text("Apuntar en este día", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("¿Qué quieres apuntar?") }, shape = FieldShape, colors = fieldColors())
            Big(if (time == null) "Hora (opcional; con hora te aviso)" else "Hora: $time", false) { pickTime(ctx) { time = it } }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                listOf("" to "No se repite", "d" to "Cada día", "w" to "Cada semana", "m" to "Cada mes", "y" to "Cada año").forEach { (k, l) ->
                    FilterChip(rep == k, { rep = k }, { Text(l) }, Modifier.padding(end = 6.dp))
                }
            }
            Big("Guardar") {
                if (title.isNotBlank()) { Store.addRem(ctx, Reminder(System.currentTimeMillis(), title.trim(), sel, time, rep)); title = ""; time = null; rep = "" }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/* ======================= ASISTENTE ======================= */

@Composable fun Chat(speak: (String) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val msgs = remember { mutableStateListOf<Pair<Boolean, String>>() }
    var input by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var pendingMed by remember { mutableStateOf<Med?>(null) }
    val list = rememberLazyListState()
    val line = if (Pal.hc) Color.Black else Color(0xFFCFE0D7)
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.size - 1) }
    fun send(t: String) {
        if (t.isBlank() || busy) return
        val hist = msgs.map { (if (it.first) "user" else "assistant") to it.second }
        msgs.add(true to t); input = ""; busy = true
        scope.launch {
            val r = Assistant.handle(t, hist, ctx)
            msgs.add(false to r.text); speak(r.text)
            if (r.med != null) pendingMed = r.med
            if (r.emergency) msgs.add(false to "Pulsa el botón rojo 112 para llamar.")
            busy = false
        }
    }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it) }
    }
    fun launchMic() {
        runCatching {
            mic.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES"))
        }
    }
    LaunchedEffect(Unit) { if (Store.autoMic) { Store.autoMic = false; launchMic() } }
    pendingMed?.let { m ->
        AlertDialog(onDismissRequest = { pendingMed = null }, title = { Text("¿Añado este medicamento?") },
            text = { Text("${m.name}\n${m.dose}\nTodos los días a las ${m.times[0]}") },
            confirmButton = { TextButton({ Store.addMed(ctx, m); msgs.add(false to "Hecho. He añadido «${m.name}»."); pendingMed = null }) { Text("Sí, añadir") } },
            dismissButton = { TextButton({ pendingMed = null }) { Text("No") } })
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        LazyColumn(Modifier.weight(1f), state = list) {
            if (msgs.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RobotArt(140.dp, 122.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("Hola, soy tu asistente", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
                    Text("Escribe o pulsa Hablar. Puedes probar:", color = Pal.sub, fontSize = 16.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    listOf("¿Qué tengo hoy?", "Añade ir a la farmacia mañana a las 8 y media", "Estoy triste").forEach { s ->
                        val shape = RoundedCornerShape(20.dp)
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(Color.White)
                            .border(1.5.dp, line, shape).clickable { send(s) }.padding(14.dp)) {
                            Text(s, color = Pal.ink, fontSize = 16.sp)
                        }
                    }
                }
            }
            items(msgs.size) { i ->
                val (user, t) = msgs[i]
                val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (user) 20.dp else 6.dp, bottomEnd = if (user) 6.dp else 20.dp)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
                    Box(Modifier.widthIn(max = 300.dp).clip(shape)
                        .background(if (user) Pal.primary() else SolidColor(Color.White))
                        .then(if (!user) Modifier.border(1.5.dp, line, shape) else Modifier)) {
                        Text(t, Modifier.padding(14.dp), color = if (user) Color.White else Pal.ink, fontSize = 17.sp)
                    }
                }
            }
            if (busy) item { Text("Pensando…", color = Pal.sub, fontStyle = FontStyle.Italic, modifier = Modifier.padding(8.dp)) }
        }
        OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), placeholder = { Text("Escribe aquí…") }, shape = FieldShape, colors = fieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }))
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                PillButton("Enviar", Pal.primary(), Color.White, Modifier.fillMaxWidth(), fontSize = 16.sp) { send(input) }
            }
            Box(Modifier.weight(1f)) {
                PillButton("Hablar", SolidColor(Color.White), Pal.green, Modifier.fillMaxWidth(), icon = { IcMic(Pal.green, 20.dp) },
                    border = if (Pal.hc) Color.Black else Color(0xFFB9CFC5), fontSize = 16.sp) { launchMic() }
            }
            Box(Modifier.weight(1f)) {
                PillButton("112", SolidColor(Pal.red), Color.White, Modifier.fillMaxWidth(), icon = { IcPhone(Color.White, 20.dp) }, fontSize = 16.sp) { dial112(ctx) }
            }
        }
    }
}

/* ======================= AYUDA ======================= */

@Composable fun SosButton(text: String, onClick: () -> Unit) {
    Glass(SolidColor(Pal.red), Modifier.fillMaxWidth().padding(vertical = 5.dp), radius = 28.dp, onClick = onClick) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IcWarning(34.dp, Color.White, Pal.red)
            Spacer(Modifier.width(12.dp))
            Text(text, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable fun Help() {
    val ctx = LocalContext.current; var url by remember { mutableStateOf(Store.serverUrl) }
    val loc = rememberLoc()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        SosButton("Ambulancia · 112") { dial112(ctx) }
        SosButton("Emergencias · 112") { dial112(ctx) }
        Card2 { Sub("En España el 112 atiende ambulancias, policía y bomberos. Se abre el marcador con el número listo; pulsa llamar.") }
        Card2 {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PinArt(48.dp); Spacer(Modifier.width(10.dp))
                Text("Mi ubicación", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            }
            Sub("Solo se envía cuando tú pulsas el botón, a la persona que elijas.")
            Big(if (loc.has) "Enviar mi ubicación a un familiar" else "Activar ubicación") { loc.act() }
        }
        Card2 {
            Text("Ajustes", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Pal.ink)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(Store.userName, { Store.userName = it; Store.savePrefs() }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Tu nombre (para saludarte)") }, shape = FieldShape, colors = fieldColors())
            Spacer(Modifier.height(10.dp))
            Text("Tamaño del texto", color = Pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                Box(Modifier.weight(1f)) {
                    PillButton("A−", SolidColor(Color.White), Pal.green, Modifier.fillMaxWidth(), border = if (Pal.hc) Color.Black else Color(0xFFB9CFC5)) {
                        Store.scale = (Store.scale - 0.1f).coerceAtLeast(0.8f); Store.savePrefs()
                    }
                }
                Box(Modifier.weight(1f)) {
                    PillButton("A+", Pal.primary(), Color.White, Modifier.fillMaxWidth()) {
                        Store.scale = (Store.scale + 0.1f).coerceAtMost(1.6f); Store.savePrefs()
                    }
                }
            }
            Big("Alto contraste: ${if (Store.contrast) "sí" else "no"}", false) { Store.contrast = !Store.contrast; Store.savePrefs() }
            Big("Leer respuestas en voz alta: ${if (Store.voice) "sí" else "no"}", false) { Store.voice = !Store.voice; Store.savePrefs() }
            Big("Permitir alarmas exactas", false) {
                if (Build.VERSION.SDK_INT >= 31) runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Servidor del asistente (https://…)") }, shape = FieldShape, colors = fieldColors())
            Big("Guardar servidor") { Store.serverUrl = url }
            Big("Borrar todos mis datos", false) { Store.wipe(ctx) }
        }
        Card2 { Sub("VidaContigo no es un servicio médico ni de emergencias y no garantiza detectar emergencias. Tus datos se guardan solo en este teléfono.") }
        Spacer(Modifier.height(12.dp))
    }
}
