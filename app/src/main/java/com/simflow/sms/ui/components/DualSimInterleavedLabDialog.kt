package com.simflow.sms.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.ui.theme.SimFlowColors
import kotlinx.coroutines.delay

/**
 * Isolated Sandbox Lab to test Dual-SIM Interleaved scheduling (Dry-Run only, 0 SMS sent).
 * Does not touch or alter the main SMS campaign foreground service.
 */
@Composable
fun DualSimInterleavedLabDialog(
    onDismiss: () -> Unit
) {
    var sim1CountText by remember { mutableStateOf("40") }
    var sim2CountText by remember { mutableStateOf("40") }
    var cooldownText by remember { mutableStateOf("15") }
    var phaseGapText by remember { mutableStateOf("3") }
    var fastMode by remember { mutableStateOf(true) } // 10x speed default for quick testing

    var isRunning by remember { mutableStateOf(false) }
    var sim1Sent by remember { mutableIntStateOf(0) }
    var sim2Sent by remember { mutableIntStateOf(0) }
    var sim1Cooldown by remember { mutableIntStateOf(0) }
    var sim2Cooldown by remember { mutableIntStateOf(0) }
    var modemGuard by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var events by remember { mutableStateOf<List<String>>(emptyList()) }

    val sim1Target = (sim1CountText.toIntOrNull() ?: 40).coerceIn(1, 200)
    val sim2Target = (sim2CountText.toIntOrNull() ?: 40).coerceIn(1, 200)
    val cooldownSec = (cooldownText.toIntOrNull() ?: 15).coerceIn(3, 120)
    val phaseGapSec = (phaseGapText.toIntOrNull() ?: 3).coerceIn(1, 15)

    val sequentialEstimateSec = (sim1Target + sim2Target - 1).coerceAtLeast(0) * cooldownSec

    LaunchedEffect(isRunning, fastMode) {
        if (!isRunning) return@LaunchedEffect
        var lastSlot = 2
        while (isRunning && (sim1Sent < sim1Target || sim2Sent < sim2Target)) {
            if (modemGuard == 0) {
                val can1 = sim1Sent < sim1Target && sim1Cooldown == 0
                val can2 = sim2Sent < sim2Target && sim2Cooldown == 0
                val chosen = when {
                    can1 && can2 -> if (lastSlot == 1) 2 else 1
                    can1 -> 1
                    can2 -> 2
                    else -> 0
                }
                if (chosen == 1) {
                    sim1Sent += 1
                    sim1Cooldown = cooldownSec
                    modemGuard = phaseGapSec
                    lastSlot = 1
                    val mm = (elapsedSec / 60).toString().padStart(2, '0')
                    val ss = (elapsedSec % 60).toString().padStart(2, '0')
                    events = (listOf("[$mm:$ss] SIM 1 (Viettel) gửi #$sim1Sent · Nghỉ ${cooldownSec}s | Khóa modem ${phaseGapSec}s") + events).take(60)
                } else if (chosen == 2) {
                    sim2Sent += 1
                    sim2Cooldown = cooldownSec
                    modemGuard = phaseGapSec
                    lastSlot = 2
                    val mm = (elapsedSec / 60).toString().padStart(2, '0')
                    val ss = (elapsedSec % 60).toString().padStart(2, '0')
                    events = (listOf("[$mm:$ss] SIM 2 (Mobi/Vina) gửi #$sim2Sent · Nghỉ ${cooldownSec}s | Khóa modem ${phaseGapSec}s") + events).take(60)
                }
            }

            if (sim1Sent >= sim1Target && sim2Sent >= sim2Target) {
                isRunning = false
                break
            }

            delay(if (fastMode) 100L else 1000L)
            elapsedSec += 1
            if (sim1Cooldown > 0) sim1Cooldown -= 1
            if (sim2Cooldown > 0) sim2Cooldown -= 1
            if (modemGuard > 0) modemGuard -= 1
        }
    }

    AlertDialog(
        onDismissRequest = {
            isRunning = false
            onDismiss()
        },
        containerColor = SimFlowColors.Surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Lab · Test Xen Kẽ 2 SIM (Beta)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = SimFlowColors.PrimaryDark
                )
                Text(
                    text = "Mô phỏng an toàn (0 SMS thật) · Không ảnh hưởng luồng chính",
                    fontSize = 11.sp,
                    color = SimFlowColors.TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Config Inputs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sim1CountText,
                        onValueChange = { if (!isRunning) sim1CountText = it.filter(Char::isDigit).take(3) },
                        label = { Text("SIM 1 (tin)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sim2CountText,
                        onValueChange = { if (!isRunning) sim2CountText = it.filter(Char::isDigit).take(3) },
                        label = { Text("SIM 2 (tin)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cooldownText,
                        onValueChange = { if (!isRunning) cooldownText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Giãn cách/SIM (s)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phaseGapText,
                        onValueChange = { if (!isRunning) phaseGapText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Lệch pha modem (s)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Speed Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tốc độ mô phỏng:", fontSize = 12.sp, color = SimFlowColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { fastMode = true },
                            border = BorderStroke(1.dp, if (fastMode) SimFlowColors.Primary else SimFlowColors.Border)
                        ) {
                            Text("10x (Nhanh)", fontSize = 11.sp, color = if (fastMode) SimFlowColors.Primary else SimFlowColors.TextSecondary)
                        }
                        OutlinedButton(
                            onClick = { fastMode = false },
                            border = BorderStroke(1.dp, if (!fastMode) SimFlowColors.Primary else SimFlowColors.Border)
                        ) {
                            Text("1x (Thực tế)", fontSize = 11.sp, color = if (!fastMode) SimFlowColors.Primary else SimFlowColors.TextSecondary)
                        }
                    }
                }

                // Live Dual-SIM Progress Cards
                Surface(
                    color = SimFlowColors.Background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SimFlowColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SIM 1: $sim1Sent/$sim1Target", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SimFlowColors.Emerald)
                            Text("Chờ: ${sim1Cooldown}s", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SimFlowColors.TextSecondary)
                        }
                        LinearProgressIndicator(
                            progress = { (sim1Sent.toFloat() / sim1Target.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = SimFlowColors.Emerald
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SIM 2: $sim2Sent/$sim2Target", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SimFlowColors.Sky)
                            Text("Chờ: ${sim2Cooldown}s", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SimFlowColors.TextSecondary)
                        }
                        LinearProgressIndicator(
                            progress = { (sim2Sent.toFloat() / sim2Target.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = SimFlowColors.Sky
                        )

                        val savedPct = if (sequentialEstimateSec > 0 && elapsedSec > 0) {
                            (((sequentialEstimateSec - elapsedSec).toFloat() / sequentialEstimateSec.toFloat()) * 100f).toInt().coerceIn(0, 99)
                        } else 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Đã chạy: ${elapsedSec}s (Tuần tự: ~${sequentialEstimateSec}s)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SimFlowColors.TextPrimary
                            )
                            if (savedPct > 0) {
                                Text(
                                    text = "Nhanh hơn ~$savedPct%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SimFlowColors.Primary
                                )
                            }
                        }
                    }
                }

                // Event Log
                if (events.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 70.dp, max = 120.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F172A))
                            .padding(8.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            items(events) { line ->
                                Text(
                                    text = line,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isRunning) {
                        isRunning = false
                    } else {
                        sim1Sent = 0
                        sim2Sent = 0
                        sim1Cooldown = 0
                        sim2Cooldown = 0
                        modemGuard = 0
                        elapsedSec = 0
                        events = emptyList()
                        isRunning = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) SimFlowColors.Rose else SimFlowColors.Primary,
                    contentColor = Color.White
                )
            ) {
                Text(if (isRunning) "Dừng test" else "Chạy mô phỏng")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                isRunning = false
                onDismiss()
            }) {
                Text("Đóng")
            }
        }
    )
}
