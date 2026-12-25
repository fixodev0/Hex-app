package com.fixohex.aim

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fixohex.aim.overlay.OverlayService
import com.fixohex.aim.shizuku.ShizukuManager
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ShizukuManager.init()

        setContent {
            FixoBootFlow(
                onRequestOverlayPermission = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                },
                onStartOverlay = {
                    startForegroundService(Intent(this, OverlayService::class.java))
                }
            )
        }
    }
}

@Composable
fun FixoBootFlow(
    onRequestOverlayPermission: () -> Unit,
    onStartOverlay: () -> Unit
) {
    var stage by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("PING SHIZUKU BINDER") }

    LaunchedEffect(Unit) {
        while (!ShizukuManager.isBinderAlive()) {
            statusText = "SHIZUKU NOT RUNNING — OPEN SHIZUKU APP"
            delay(1000)
        }

        while (!ShizukuManager.isPermissionGranted()) {
            statusText = "REQUESTING SHIZUKU PERMISSION"
            ShizukuManager.requestPermission()
            delay(1500)
        }

        val uid = ShizukuManager.getUid()
        statusText = "SHELL UID: $uid"
        delay(500)

        statusText = "LOADING AI MODEL..."
        delay(800)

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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "FIXOHEX",
                fontSize = 44.sp,
                color = Color(0xFFFF2D6F),
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(Modifier.height(8.dp))
            Text(text = statusText, color = Color(0xFF9A9AB8), fontSize = 13.sp)
            Spacer(Modifier.height(32.dp))

            if (stage == 1) {
                Button(
                    onClick = onStartOverlay,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.width(240.dp).height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2D6F))
                ) {
                    Text("START OVERLAY", color = Color.White)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRequestOverlayPermission,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.width(240.dp).height(54.dp)
                ) {
                    Text("ALLOW OVERLAY", color = Color(0xFFFF2D6F))
                }
            } else {
                CircularProgressIndicator(color = Color(0xFFFF2D6F))
            }
        }
    }
}