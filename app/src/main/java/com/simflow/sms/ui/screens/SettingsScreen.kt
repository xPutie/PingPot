package com.simflow.sms.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.UiState
import com.simflow.sms.ui.components.DualSimInterleavedLabDialog
import com.simflow.sms.ui.components.VpGradientButton
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun SettingsScreen(
    state: UiState,
    viewModel: MainViewModel,
    onRequestAllPermissions: () -> Unit
) {
    val context = LocalContext.current
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showDualSimLabDialog by remember { mutableStateOf(false) }

    val smsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
    val phoneStateGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val batteryExempt = remember(state) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Cài đặt & Tương thích Android", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · Dual-SIM Ready",
                    fontSize = 12.sp,
                    color = SimFlowColors.Sky
                )
            }
        }

        // Christmas Theme Toggle Card
        item {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Hohoho Mode",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = SimFlowColors.TextPrimary
                        )
                        Text(
                            text = "Bật/tắt giao diện Giáng Sinh, tuyết rơi & vòng tuyết xoay",
                            fontSize = 11.sp,
                            color = SimFlowColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = state.christmasMode,
                        onCheckedChange = { viewModel.toggleChristmasMode(it) }
                    )
                }
            }
        }

        // Permissions Card
        item {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Quyền hệ thống bắt buộc", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    PermissionRow("Gửi & đọc trạng thái SMS", smsGranted)
                    PermissionRow("Quét thông tin SIM 1 / SIM 2", phoneStateGranted)
                    PermissionRow("Đồng bộ danh bạ", contactsGranted)
                    PermissionRow("Thông báo tiến trình nền", notifGranted)
                    PermissionRow("Miễn tối ưu hóa pin (Doze)", batteryExempt)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VpGradientButton(
                            text = "Cấp quyền ngay",
                            onClick = onRequestAllPermissions,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val directIntent = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                runCatching { context.startActivity(directIntent) }.onFailure {
                                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(fallback) }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SimFlowColors.Border)
                        ) {
                            Text("Tối ưu pin", fontSize = 12.sp, color = SimFlowColors.Sky)
                        }
                    }
                }
            }
        }

        // SMS Execution Settings Card
        item {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Cấu hình gửi SMS", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tắt màn hình vẫn gửi SMS", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Dùng Foreground Service + WakeLock", fontSize = 11.sp, color = SimFlowColors.TextSecondary)
                        }
                        Switch(
                            checked = state.sendConfig.screenOffSend,
                            onCheckedChange = { c -> viewModel.updateSendConfig { it.copy(screenOffSend = c) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Thông báo & rung khi xong", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Rung nhẹ báo hiệu hoàn thành chiến dịch", fontSize = 11.sp, color = SimFlowColors.TextSecondary)
                        }
                        Switch(
                            checked = state.sendConfig.vibrateOnComplete,
                            onCheckedChange = { c -> viewModel.updateSendConfig { it.copy(vibrateOnComplete = c) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tự động dừng khi lỗi liên tiếp", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Ngưỡng an toàn chống khóa SIM nhà mạng", fontSize = 11.sp, color = SimFlowColors.TextSecondary)
                        }
                        Switch(
                            checked = state.sendConfig.autoStopEnabled,
                            onCheckedChange = { c -> viewModel.updateSendConfig { it.copy(autoStopEnabled = c) } }
                        )
                    }

                    if (state.sendConfig.autoStopEnabled) {
                        OutlinedTextField(
                            value = state.sendConfig.autoStopMaxErrors.toString(),
                            onValueChange = { v ->
                                val n = v.toIntOrNull() ?: 1
                                viewModel.updateSendConfig { it.copy(autoStopMaxErrors = n.coerceIn(1, 50)) }
                            },
                            label = { Text("Số lỗi liên tiếp tối đa trước khi dừng") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Multi-Provider AI API Keys Card (Gemini + Groq + OpenRouter)
        item {
            var apiKeyInput by remember { mutableStateOf("") }
            var showPlainInput by remember { mutableStateOf(false) }

            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Trợ lý AI (Gemini · Groq · OpenRouter)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (state.aiApiKeys.isNotEmpty()) {
                            Surface(
                                color = SimFlowColors.EmeraldContainer,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, SimFlowColors.Emerald.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = SimFlowColors.Emerald,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        "${state.aiApiKeys.size} Key",
                                        color = SimFlowColors.Emerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "Dán Gemini (AIza...), Groq (gsk_...) hoặc OpenRouter (sk-or-...). Lưu xong sẽ ẩn bảo mật bên dưới và tự dự phòng cho nhau.",
                        fontSize = 11.sp,
                        color = SimFlowColors.TextSecondary
                    )

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Dán API Key mới (AIza... / gsk_...)") },
                        singleLine = true,
                        visualTransformation = if (showPlainInput) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPlainInput = !showPlainInput }) {
                                Icon(
                                    imageVector = if (showPlainInput) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Hiện/ẩn key"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    VpGradientButton(
                        text = "+ Thêm & Lưu API Key",
                        onClick = {
                            if (apiKeyInput.isNotBlank()) {
                                viewModel.addAiApiKey(apiKeyInput)
                                apiKeyInput = ""
                            } else {
                                viewModel.showToast("Vui lòng dán API Key trước khi lưu")
                            }
                        }
                    )

                    if (state.aiApiKeys.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.aiApiKeys.forEachIndexed { idx, entry ->
                                val masked = if (entry.apiKey.length > 8) {
                                    "${entry.apiKey.take(4)}••••••••••••${entry.apiKey.takeLast(4)}"
                                } else "••••••••"
                                Surface(
                                    color = SimFlowColors.SurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SimFlowColors.Border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    color = SimFlowColors.PrimaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = entry.provider,
                                                        color = SimFlowColors.PrimaryDark,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = if (idx == 0) "Ưu tiên" else "Dự phòng",
                                                    fontSize = 10.sp,
                                                    color = if (idx == 0) SimFlowColors.Emerald else SimFlowColors.TextSecondary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = masked,
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SimFlowColors.TextPrimary,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                        TextButton(onClick = { viewModel.removeAiApiKey(entry.id) }) {
                                            Text("Gỡ", color = SimFlowColors.Rose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Voicebot AI Call Config Card (Masked API Key)
        item {
            var endpointInput by remember(state.voicebotEndpoint) { mutableStateOf(state.voicebotEndpoint) }
            var campaignIdInput by remember(state.voicebotCampaignId) { mutableStateOf(state.voicebotCampaignId) }
            var scriptInput by remember(state.voicebotScript) { mutableStateOf(state.voicebotScript) }
            var vbKeyInput by remember { mutableStateOf("") }
            var isEditingVbKey by remember(state.voicebotApiKey) { mutableStateOf(state.voicebotApiKey.isBlank()) }
            var showVbPlain by remember { mutableStateOf(false) }

            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tổng đài Voicebot AI (Bot gọi tự động)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (state.voicebotApiKey.isNotBlank() && state.voicebotEndpoint.isNotBlank()) {
                            Surface(
                                color = SimFlowColors.EmeraldContainer,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, SimFlowColors.Emerald.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    "Đã kết nối",
                                    color = SimFlowColors.Emerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "Hỗ trợ Vbee AI Call, Stringee, OMICall hoặc API tổng đài nội bộ công ty (POST JSON).",
                        fontSize = 11.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        label = { Text("Endpoint URL tổng đài (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = campaignIdInput,
                        onValueChange = { campaignIdInput = it },
                        label = { Text("Campaign / Caller ID (nếu có)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scriptInput,
                        onValueChange = { scriptInput = it },
                        label = { Text("Kịch bản Bot đọc (bbb, aaa, {ngay_mai})") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isEditingVbKey && state.voicebotApiKey.isNotBlank()) {
                        val maskedVb = if (state.voicebotApiKey.length > 6) {
                            "${state.voicebotApiKey.take(3)}••••••••${state.voicebotApiKey.takeLast(3)}"
                        } else "••••••••"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("API Key: $maskedVb", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { isEditingVbKey = true }) {
                                Text("Đổi Key", fontSize = 12.sp)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = vbKeyInput,
                            onValueChange = { vbKeyInput = it },
                            label = { Text("Dán API Key / Token tổng đài") },
                            singleLine = true,
                            visualTransformation = if (showVbPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showVbPlain = !showVbPlain }) {
                                    Icon(
                                        imageVector = if (showVbPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Hiện/ẩn key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    VpGradientButton(
                        text = "Lưu cấu hình Voicebot AI",
                        onClick = {
                            val finalKey = if (vbKeyInput.isNotBlank()) vbKeyInput else state.voicebotApiKey
                            viewModel.updateVoicebotConfig(endpointInput, finalKey, campaignIdInput, scriptInput)
                            vbKeyInput = ""
                            if (finalKey.isNotBlank()) isEditingVbKey = false
                        }
                    )
                }
            }
        }

        // Dual-SIM Interleaved Sandbox Lab (Beta, isolated from main flow)
        item {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Phòng thử nghiệm · Gửi xen kẽ 2 SIM (Beta)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "Mô phỏng chạy song song lệch pha cho 2 SIM (không gửi SMS thật, không ảnh hưởng luồng chính).",
                        fontSize = 11.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    OutlinedButton(
                        onClick = { showDualSimLabDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SimFlowColors.Primary)
                    ) {
                        Text("Mở Lab Test Xen Kẽ 2 SIM", color = SimFlowColors.Primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Manual Customer Entry & Reset
        item {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Quản lý khách hàng nhanh", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    VpGradientButton(
                        text = "+ Thêm khách hàng thủ công",
                        onClick = { showAddCustomerDialog = true }
                    )
                    OutlinedButton(
                        onClick = { viewModel.clearAllContacts() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SimFlowColors.Rose)
                    ) {
                        Text("Xóa toàn bộ danh sách hiện tại", color = SimFlowColors.Rose)
                    }
                }
            }
        }
    }

    if (showDualSimLabDialog) {
        DualSimInterleavedLabDialog(onDismiss = { showDualSimLabDialog = false })
    }

    if (showAddCustomerDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var simSlot by remember { mutableIntStateOf(1) }

        AlertDialog(
            onDismissRequest = { showAddCustomerDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Thêm khách hàng mới", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Họ tên") }, singleLine = true)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Số điện thoại") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Ghi chú ({ghi_chu})") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { simSlot = 1 }) {
                            Text("SIM 1", color = if (simSlot == 1) SimFlowColors.Emerald else SimFlowColors.TextSecondary)
                        }
                        OutlinedButton(onClick = { simSlot = 2 }) {
                            Text("SIM 2", color = if (simSlot == 2) SimFlowColors.Sky else SimFlowColors.TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addManualContact(name, phone, note, simSlot)
                        showAddCustomerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Emerald)
                ) { Text("Thêm") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomerDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = SimFlowColors.TextPrimary)
        Text(
            text = if (granted) "Đã cấp" else "Chưa cấp",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (granted) SimFlowColors.Emerald else SimFlowColors.Amber
        )
    }
}
