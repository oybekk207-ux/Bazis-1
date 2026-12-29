package uz.mebel.cad

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** O'lchamlar mm da */
data class Panel(val width: Float, val height: Float, val thickness: Float)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Editor(this) } }
    }
}

fun load(c: Context): Panel {
    val p = c.getSharedPreferences("project", Context.MODE_PRIVATE)
    return Panel(p.getFloat("w", 600f), p.getFloat("h", 720f), p.getFloat("t", 16f))
}

fun save(c: Context, v: Panel) {
    c.getSharedPreferences("project", Context.MODE_PRIVATE).edit()
        .putFloat("w", v.width).putFloat("h", v.height).putFloat("t", v.thickness).apply()
}

@Composable
fun Editor(context: Context) {
    val start = remember { load(context) }
    var w by remember { mutableStateOf(start.width.toInt().toString()) }
    var h by remember { mutableStateOf(start.height.toInt().toString()) }
    var t by remember { mutableStateOf(start.thickness.toInt().toString()) }
    var panel by remember { mutableStateOf(start) }

    fun update() {
        val a = w.toFloatOrNull() ?: return
        val b = h.toFloatOrNull() ?: return
        val d = t.toFloatOrNull() ?: return
        if (a > 0 && b > 0 && d > 0) panel = Panel(a, b, d)
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Viewport(panel, Modifier.weight(1f).fillMaxWidth())
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Eni", w, Modifier.weight(1f)) { w = it; update() }
            Field("Bo'yi", h, Modifier.weight(1f)) { h = it; update() }
            Field("Qalinlik", t, Modifier.weight(1f)) { t = it; update() }
        }
        Button(
            onClick = {
                save(context, panel)
                Toast.makeText(context, "Saqlandi", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) { Text("Saqlash") }
    }
}

@Composable
fun Field(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier, singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
fun Viewport(p: Panel, modifier: Modifier) {
    var yaw by remember { mutableStateOf(0.6f) }
    var pitch by remember { mutableStateOf(0.4f) }
    var zoom by remember { mutableStateOf(1f) }

    Canvas(modifier.pointerInput(Unit) {
        detectTransformGestures { _, pan, z, _ ->
            yaw += pan.x * 0.01f
            pitch = (pitch + pan.y * 0.01f).coerceIn(-1.5f, 1.5f)
            zoom = (zoom * z).coerceIn(0.3f, 5f)
        }
    }) {
        val scale = size.minDimension * 0.6f / maxOf(p.width, p.height, p.thickness) * zoom
        // 8 ta uch: bit0 = x, bit1 = y, bit2 = z
        val pts = (0 until 8).map { i ->
            val x = if (i and 1 == 0) -p.width / 2 else p.width / 2
            val y = if (i and 2 == 0) -p.height / 2 else p.height / 2
            val z = if (i and 4 == 0) -p.thickness / 2 else p.thickness / 2
            val x1 = x * cos(yaw) + z * sin(yaw)
            val z1 = -x * sin(yaw) + z * cos(yaw)
            val y2 = y * cos(pitch) - z1 * sin(pitch)
            val z2 = y * sin(pitch) + z1 * cos(pitch)
            Offset(center.x + x1 * scale, center.y - y2 * scale) to z2
        }
        val faces = listOf(
            listOf(0, 1, 3, 2), listOf(4, 5, 7, 6), listOf(0, 1, 5, 4),
            listOf(2, 3, 7, 6), listOf(0, 2, 6, 4), listOf(1, 3, 7, 5)
        )
        // uzoqdagi tomonlar avval chiziladi
        faces.sortedBy { f -> f.sumOf { pts[it].second.toDouble() } }.forEach { f ->
            val path = Path().apply {
                moveTo(pts[f[0]].first.x, pts[f[0]].first.y)
                f.drop(1).forEach { lineTo(pts[it].first.x, pts[it].first.y) }
                close()
            }
            drawPath(path, Color(0xFFD9B382))
            drawPath(path, Color(0xFF5D4037), style = Stroke(3f))
        }
    }
}
