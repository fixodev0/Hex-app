package com.fixohex.aim

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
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
import com.fixohex.aim.root.RootManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val REQ_CAPTURE = 2002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE)
                }
            )
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            val svc = Intent(this, OverlayService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }
            startForegroundService(svc)
        }
    }
}

@Composable
fun FixoBootFlow(
    onRequestOverlayPermission: () -> Unit,
    onStartOverlay: () -> Unit
) {
    var stage by remember { mutableStateOf(0) }
    var statusText by remember { mutableStateOf("REQUESTING ROOT PERMISSION...") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { RootManager.init() }

        while (!RootManager.isReady()) {
            statusText = "ROOT DENIED — ALLOW IN KERNELSU"
            delay(1000)
            withContext(Dispatchers.IO) { RootManager.init() }
        }

        statusText = "ROOT UID: ${RootManager.getUid()} (KERNELSU)"
        delay(600)
        statusText = "LOADING AI MODEL..."
        delay(800)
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
                    Text("START AIMBOT", color = Color.White)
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
