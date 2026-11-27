package es.vidacontigo

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        enableEdgeToEdge()
        Store.init(this); Alarms.channel(this); Alarms.scheduleAll(this)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("es", "ES") }
        setContent { App { t -> if (Store.voice) tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "vc") } }
    }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(speak: (String) -> Unit) {
    val d = LocalDensity.current
    val colors = if (Store.contrast)
        lightColorScheme(primary = Color.Black, onPrimary = Color.White, background = Color.White, surface = Color.White,
            onSurface = Color.Black, secondaryContainer = Color(0xFFFFEB3B), onSecondaryContainer = Color.Black)
    else lightColorScheme(primary = Color(0xFF12704F), onPrimary = Color.White, secondaryContainer = Color(0xFFD7EFE3),
        onSecondaryContainer = Color(0xFF14342B), background = Color(0xFFF4FAF6), surface = Color.White, onSurface = Color(0xFF14342B))
    CompositionLocalProvider(LocalDensity provides Density(d.density, Store.scale)) {
        MaterialTheme(colorScheme = colors) {
            var tab by remember { mutableIntStateOf(0) }
            var ok by remember { mutableStateOf(Store.consent) }
            var nm by remember { mutableStateOf("") }
            // Permisos al arrancar, uno tras otro: ubicación, actividad física, avisos y alarmas exactas.
            val ctx = LocalContext.current
            val prefs = remember { ctx.getSharedPreferences("vc_perm", 0) }
            var paso by rememberSaveable { mutableStateOf(if (prefs.getBoolean("asked", false)) 4 else 0) }
            val pLoc = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { paso = 1 }
            val pAct = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { paso = 2 }
            val pNot = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { paso = 3 }
            val pAla = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { Alarms.scheduleAll(ctx); paso = 4 }
            LaunchedEffect(ok, paso) {
                if (!ok) return@LaunchedEffect
                when (paso) {
                    0 -> pLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    1 -> if (Build.VERSION.SDK_INT >= 29) pAct.launch(Manifest.permission.ACTIVITY_RECOGNITION) else paso = 2
                    2 -> if (Build.VERSION.SDK_INT >= 33) pNot.launch(Manifest.permission.POST_NOTIFICATIONS) else paso = 3
                    3 -> {
                        val am = ctx.getSystemService(AlarmManager::class.java)
                        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms())
                            pAla.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                        else paso = 4
                    }
                    else -> prefs.edit().putBoolean("asked", true).apply()
                }
            }
            if (!ok) AlertDialog(onDismissRequest = {}, title = { Text("Antes de empezar") },
                text = {
                    Column {
                        Text("Tus datos se guardan solo en este teléfono. Los mensajes que escribes al asistente se envían a un servicio de IA para responderte. Esta app no sustituye a un médico ni a los servicios de emergencia.")
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(nm, { nm = it }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("¿Cómo te llamas? (opcional)") }, shape = FieldShape)
                    }
                },
                confirmButton = { TextButton({ Store.userName = nm.trim(); Store.savePrefs(); Store.consent = true; ok = true }) { Text("Entiendo y acepto") } })
            Box(Modifier.fillMaxSize().background(Pal.bg())) {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Header { tab = 4 }
                    Box(Modifier.weight(1f)) {
                        when (tab) { 0 -> Home { tab = it }; 1 -> Chat(speak); 2 -> Health(); 3 -> Agenda(); else -> Help() }
                    }
                    NavBar(tab) { tab = it }
                }
            }
        }
    }
}
