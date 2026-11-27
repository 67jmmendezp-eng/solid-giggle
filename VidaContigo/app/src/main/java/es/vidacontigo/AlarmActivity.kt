package es.vidacontigo

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

/** Pantalla de alarma: se abre sobre la pantalla de bloqueo, como la de un despertador. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Store.init(this)
        val title = intent.getStringExtra("t") ?: "Aviso"
        val body = intent.getStringExtra("b") ?: ""
        val key = intent.getStringExtra("k")
        val n = intent.getIntExtra("n", 0)
        val ink = Color(0xFF14342B)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF12704F), onPrimary = Color.White)) {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFFF4FAF6)).padding(32.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(title, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(body, fontSize = 24.sp, color = ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(48.dp))
                    if (key != null) {
                        Button({ Store.log[key] = "T"; Store.save(); stop(n) }, Modifier.fillMaxWidth().height(76.dp)) {
                            Text("Ya la tomé", fontSize = 22.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    OutlinedButton({ stop(n) }, Modifier.fillMaxWidth().height(76.dp)) { Text("Parar alarma", fontSize = 22.sp) }
                }
            }
        }
    }

    private fun stop(n: Int) { NotificationManagerCompat.from(this).cancel(n); finish() }
}
