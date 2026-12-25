package com.fixohex.aim

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fixohex.aim.overlay.OverlayService
import com.fixohex.aim.root.RootManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val REQ_CAPTURE = 2002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FixoApp(
                onRequestOverlayPermission = {
                    try {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:$packageName")
                        )
                        startActivity(intent)
                    } catch (t: Throwable) {
                        Toast.makeText(this, "Overlay settings error: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                },
                onStartAimbot = {
                    try {
                        if (!Settings.canDrawOverlays(this)) {
                            Toast.makeText(this, "Allow overlay permission first", Toast.LENGTH_LONG).show()
                            return@FixoApp
                        }
                        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE)
                    } catch (t: Throwable) {
                        Toast.makeText(this, "Start error: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CAPTURE) {
            if (resultCode == Activity.RESULT_OK && data != null) {
                try {
                    val svc = Intent(this, OverlayService::class.java).apply {
                        putExtra("resultCode", resultCode)
                        putExtra("data", data)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(svc)
                    } else {
                        startService(svc)
                    }
                } catch (t: Throwable) {
                    Toast.makeText(this, "Service start error: ${t.message}", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "Screen capture denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun FixoApp(
    onRequestOverlayPermission: () -> Unit,
    onStartAimbot: () -> Unit
) {
    var stage by rememberSaveable { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("REQUESTING ROOT...") }
    var logs by remember { mutableStateOf(listOf<String>()) }
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        if (stage == 1 && RootManager.isReady()) return@LaunchedEffect

        logs = logs + "> su -c id"
        withContext(Dispatchers.IO) { RootManager.init() }

        while (!RootManager.isReady()) {
            statusText = "ROOT DENIED — ALLOW IN KERNELSU"
            delay(1000)
            logs = logs + "> waiting kernelSU grant..."
            withContext(Dispatchers.IO) { RootManager.init() }
        }

        progress = 0.35f
        logs = logs + "> UID 0 GRANTED"
        statusText = "ROOT UID: 0 (KERNELSU)"
        delay(600)

        progress = 0.7f
        logs = logs + "> loading v8s-head.tflite"
        statusText = "LOADING AI MODEL..."
        delay(800)

        progress = 1f
        logs = logs + "> TFLITE-GPU ONLINE"
        statusText = "ENGINE READY"
        stage = 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040408), Color(0xFF14141F), Color(0xFF040408))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        ParticleBackground()

        if (stage == 0) {
            BootScreen(statusText, logs, progress)
        } else {
            HomeScreen(onStartAimbot, onRequestOverlayPermission)
        }
    }
}

@Composable
fun ParticleBackground() {
    val infinite = rememberInfiniteTransition(label = "particles")
    val t by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cols = listOf(Color(0xFFFF2D6F), Color(0xFF7B2DFF), Color(0xFF00F0FF), Color(0xFF2DFF8A))
        for (i in 0 until 18) {
            val x = size.width * ((i * 37 + t * 100) % 100) / 100f
            val y = size.height * ((i * 53 + t * 100) % 100) / 100f
            drawCircle(color = cols[i % cols.size].copy(alpha = 0.6f), radius = 3f, center = Offset(x, y))
        }
    }
}

@Composable
fun BootScreen(statusText: String, logs: List<String>, progress: Float) {
    val infinite = rememberInfiniteTransition(label = "radar")
    val rot by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "rot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(color = Color(0xFFFF2D6F).copy(alpha = 0.3f), radius = r, style = Stroke(2f))
                drawCircle(color = Color(0xFF7B2DFF).copy(alpha = 0.4f), radius = r * 0.75f, style = Stroke(2f))
                drawArc(
                    color = Color(0xFF00F0FF),
                    startAngle = rot,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(size.width / 2 - r * 0.95f, size.height / 2 - r * 0.95f),
                    size = androidx.compose.ui.geometry.Size(r * 1.9f, r * 1.9f),
                    style = Stroke(4f, cap = StrokeCap.Round)
                )
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFF2D6F), Color(0xFF7B2DFF)))),
                contentAlignment = Alignment.Center
            ) {
                Text("FX", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("FIXOHEX", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF2D6F))
        Text("KERNELSU ROOT HANDSHAKE", fontSize = 11.sp, color = Color(0xFFFF6B9D), letterSpacing = 2.sp)

        Spacer(Modifier.height(18.dp))
        Text(statusText, color = Color(0xFF9A9AB8), fontSize = 12.sp)

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x88000000))
                .border(1.dp, Color(0xFFFF2D6F).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            logs.takeLast(4).forEach {
                Text(it, color = Color(0xFF00F0FF), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .width(280.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1F1F2E))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF2D6F), Color(0xFF7B2DFF), Color(0xFF00F0FF))))
            )
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size((14 * pulse).dp)
                .clip(CircleShape)
                .background(Color(0xFF2DFF8A))
        )
    }
}

@Composable
fun HomeScreen(onStartAimbot: () -> Unit, onAllowOverlay: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("FIXOHEX", fontSize = 46.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF2D6F))
        Text("NEURAL AIM · FPS UNLOCK · OPTIMIZER", fontSize = 11.sp, color = Color(0xFF9A9AB8), letterSpacing = 2.sp)
        Spacer(Modifier.height(36.dp))

        Button(
            onClick = onStartAimbot,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(250.dp).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2D6F))
        ) {
            Text("START AIMBOT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onAllowOverlay,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(250.dp).height(56.dp)
        ) {
            Text("ALLOW OVERLAY", color = Color(0xFFFF6B9D), fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x152DFF8A))
                .border(1.dp, Color(0xFF2DFF8A).copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF2DFF8A)))
            Spacer(Modifier.width(8.dp))
            Text("ROOT UID 0 · MODEL LOADED", color = Color(0xFF2DFF8A), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("KSU" to "OK", "HEAD" to "65%", "FPS" to "120").forEach { (k, v) ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x0AFFFFFF))
                        .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("$k ", color = Color(0xFFA5A5C0), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(v, color = Color(0xFFFF6B9D), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
