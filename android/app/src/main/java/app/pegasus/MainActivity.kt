package app.pegasus

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("pegasus", MODE_PRIVATE) }
    private val pin: String by lazy {
        prefs.getString("pin", null) ?: (100000..999999).random().toString().also {
            prefs.edit().putString("pin", it).apply()
        }
    }

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val intent = Intent(this, ScreenProjectionService::class.java).apply {
                putExtra(ScreenProjectionService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenProjectionService.EXTRA_RESULT_DATA, result.data)
            }
            startForegroundService(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startBridge()
        setContent { PegasusScreen(pin) }
    }

    private fun startBridge() {
        startForegroundService(Intent(this, BridgeService::class.java))
    }

    private fun stopBridge() {
        stopService(Intent(this, BridgeService::class.java))
    }

    fun requestScreenCapture() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    fun stopCapture() {
        startService(Intent(this, ScreenProjectionService::class.java).setAction(ScreenProjectionService.ACTION_STOP))
    }
}

@androidx.compose.runtime.Composable
private fun PegasusScreen(pin: String) {
    val context = LocalContext.current
    var bridgeRunning by remember { mutableStateOf(BridgeService.isRunning) }
    var accessibilityReady by remember { mutableStateOf(PegasusAccessibility.isConnected) }
    var screenActive by remember { mutableStateOf(ScreenProjectionService.active) }

    LaunchedEffect(Unit) {
        while (true) {
            bridgeRunning = BridgeService.isRunning
            accessibilityReady = PegasusAccessibility.isConnected
            screenActive = ScreenProjectionService.active
            delay(750)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Pegasus", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "AI screen control",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("แอปนี้ให้ AI ควบคุมหน้าจอของโทรศัพท์เครื่องนี้ผ่าน Termux เท่านั้น ไม่มีระบบเชื่อมต่อมือถือเครื่องอื่น")

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("สถานะการเชื่อมต่อ", style = MaterialTheme.typography.titleMedium)
                        StatusLine("Local AI bridge", if (bridgeRunning) "ทำงาน" else "หยุด")
                        StatusLine("Accessibility", if (accessibilityReady) "เปิดใช้งาน" else "ยังไม่เปิด")
                        StatusLine("Screen capture", if (screenActive) "กำลังแชร์หน้าจอ" else "ยังไม่อนุญาต")
                        Text("Bridge: 127.0.0.1:43823", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("จับคู่กับ Termux", style = MaterialTheme.typography.titleMedium)
                        Text("PIN สำหรับจับคู่ครั้งแรก")
                        Text(pin, style = MaterialTheme.typography.headlineMedium)
                        OutlinedButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Pegasus PIN", pin))
                        }) { Text("คัดลอก PIN") }
                        Text("ใน Termux ใช้คำสั่ง: pegasus pair", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text("สิทธิ์ที่ต้องเปิด", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (accessibilityReady) "ตั้งค่า Accessibility" else "เปิด Pegasus Accessibility") }

                Button(
                    onClick = { (context as? MainActivity)?.requestScreenCapture() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (screenActive) "อนุญาตแชร์หน้าจออีกครั้ง" else "อนุญาตให้ AI ดูหน้าจอ") }
                OutlinedButton(
                    onClick = { (context as? MainActivity)?.stopCapture() },
                    enabled = screenActive,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("หยุดแชร์หน้าจอ") }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = {
                        context.startForegroundService(Intent(context, BridgeService::class.java))
                    }, modifier = Modifier.weight(1f)) { Text("เริ่ม Bridge") }
                    OutlinedButton(onClick = {
                        context.stopService(Intent(context, BridgeService::class.java))
                    }, modifier = Modifier.weight(1f)) { Text("หยุด Bridge") }
                }

                Text(
                    "ความปลอดภัย: Bridge รับคำสั่งเฉพาะจาก 127.0.0.1 บนโทรศัพท์เครื่องนี้ และต้องใช้ token หลังจับคู่แล้ว Android ยังคงแสดงหน้าขออนุญาตแชร์หน้าจอและให้ผู้ใช้เปิด Accessibility เอง",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StatusLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, color = MaterialTheme.colorScheme.secondary)
    }
}
