@file:OptIn(ExperimentalMaterial3Api::class)
package es.vidacontigo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Paleta: suave y luminosa, o blanco/negro puro cuando se activa el alto contraste. */
object Pal {
    val hc: Boolean get() = Store.contrast
    val ink: Color get() = if (hc) Color.Black else Color(0xFF14342B)
    val sub: Color get() = if (hc) Color.Black else Color(0xFF52665F)
    val green: Color get() = if (hc) Color.Black else Color(0xFF12704F)
    val nav: Color get() = if (hc) Color.Black else Color(0xFF3E5A51)
    val red: Color get() = if (hc) Color(0xFF9A0000) else Color(0xFFE23B3B)
    val accent: Color get() = if (hc) Color.Black else Color(0xFFF29A2E)
    val soft: Color get() = if (hc) Color.White else Color(0xFFE3F1EA)

    fun bg(): Brush = if (hc) SolidColor(Color.White)
    else Brush.verticalGradient(listOf(Color(0xFFD9EEE3), Color(0xFFFBF7E8), Color(0xFFE4F1EA)))

    fun primary(): Brush = if (hc) SolidColor(Color.Black)
    else Brush.linearGradient(listOf(Color(0xFF1E8A63), Color(0xFF0F6B4F)))

    fun tint(a: Color, b: Color): Brush = if (hc) SolidColor(Color.White) else Brush.linearGradient(listOf(a, b))
}

/** Tamaño de letra que crece con el ajuste del usuario pero sin pasar de maxScale (para piezas de ancho fijo). */
fun capSp(base: Float, maxScale: Float): TextUnit = (base * minOf(Store.scale, maxScale) / Store.scale).sp

@Composable fun Glass(
    brush: Brush,
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    var m = modifier
        .shadow(if (Pal.hc) 0.dp else 6.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x33000000))
        .clip(shape)
        .background(brush)
    if (Pal.hc) m = m.border(2.dp, Color.Black, shape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Column(m.padding(16.dp), content = content)
}

@Composable fun PillButton(
    text: String,
    brush: Brush,
    fg: Color,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    border: Color? = null,
    fontSize: TextUnit = 18.sp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    var m = modifier.heightIn(min = 52.dp).clip(shape).background(brush)
    if (border != null) m = m.border(2.dp, border, shape) else if (Pal.hc) m = m.border(2.dp, Color.Black, shape)
    Row(
        m.clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { icon(); Spacer(Modifier.width(8.dp)) }
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = fontSize, textAlign = TextAlign.Center)
    }
}

@Composable fun Card2(content: @Composable ColumnScope.() -> Unit) =
    Glass(SolidColor(Color.White.copy(alpha = 0.93f)), Modifier.fillMaxWidth().padding(vertical = 6.dp), content = content)

@Composable fun Big(text: String, primary: Boolean = true, onClick: () -> Unit) {
    val m = Modifier.fillMaxWidth().padding(top = 8.dp)
    if (primary) PillButton(text, Pal.primary(), Color.White, m, onClick = onClick)
    else PillButton(text, SolidColor(Color.White), Pal.green, m, border = if (Pal.hc) Color.Black else Color(0xFFB9CFC5), onClick = onClick)
}

@Composable fun Label(t: String) =
    Text(t.uppercase(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Pal.green, letterSpacing = 0.8.sp)

@Composable fun StatusChip(text: String, bg: Color, fg: Color, icon: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { icon(); Spacer(Modifier.width(6.dp)) }
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = Pal.green,
    unfocusedBorderColor = if (Pal.hc) Color.Black else Color(0xFFB9CFC5)
)

val FieldShape = RoundedCornerShape(18.dp)

/** Cabecera con el logotipo y el botón SOS. */
@Composable fun Header(onSos: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoMark(52.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("VidaContigo", color = Pal.green, fontSize = capSp(25f, 1.2f), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text("Tu bienestar, nuestra prioridad", color = Pal.green, fontSize = capSp(12f, 1.2f), fontStyle = FontStyle.Italic, maxLines = 2)
        }
        Spacer(Modifier.width(8.dp))
        PillButton("SOS", SolidColor(Pal.red), Color.White, icon = { IcWarning(24.dp, Color.White, Pal.red) }, onClick = onSos)
    }
}

/** Barra inferior con iconos dibujados a mano. */
@Composable fun NavBar(tab: Int, onTab: (Int) -> Unit) {
    val labels = listOf("Inicio", "Asistente", "Salud", "Agenda", "Ayuda")
    val shape = RoundedCornerShape(32.dp)
    var bar = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
        .shadow(if (Pal.hc) 0.dp else 8.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x33000000))
        .clip(shape).background(Color.White)
    if (Pal.hc) bar = bar.border(2.dp, Color.Black, shape)
    Row(bar.padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEachIndexed { i, l ->
            val sel = tab == i
            val fg = if (sel) Color.White else Pal.nav
            val cut = if (sel) Pal.green else Color.White
            Column(
                Modifier.weight(1f).padding(horizontal = 2.dp).clip(RoundedCornerShape(26.dp))
                    .background(if (sel) Pal.green else Color.Transparent)
                    .clickable(role = Role.Tab) { onTab(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (i) {
                    0 -> IcHome(fg, cut)
                    1 -> IcRobot(fg, cut)
                    2 -> IcHeart(fg)
                    3 -> IcCalendar(fg, cut)
                    else -> IcHelp(fg, cut)
                }
                Text(l, color = fg, fontSize = capSp(12f, 1.25f), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}
