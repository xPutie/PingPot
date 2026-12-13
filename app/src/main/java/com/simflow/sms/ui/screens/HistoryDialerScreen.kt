package com.simflow.sms.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.UiState
import com.simflow.sms.ui.components.VpGradientButton
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun HistoryDialerScreen(
    state: UiState,
    viewModel: MainViewModel,
    onExportCallHistory: () -> Unit
) {
    var dialCountInput by remember { mutableStateOf("10") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Nhật ký SMS & Quay số",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = SimFlowColors.TextPrimary
                )
                Text(
                    text = "Theo dõi kết quả gửi từng SIM và danh sách gọi nhanh",
                    fontSize = 12.sp,
                    color = SimFlowColors.TextSecondary
                )
            }
        }

        // Quick Dialer & Call History Export Card
        item {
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
                        Text("Quay số & Gọi danh sách", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${state.callHistory.size} lịch sử gọi", fontSize = 11.sp, color = SimFlowColors.Sky)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = dialCountInput,
                            onValueChange = { dialCountInput = it },
                            label = { Text("Số lượng") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )
                        VpGradientButton(
                            text = "Lấy danh sách gọi",
                            onClick = { viewModel.buildDialQueue(dialCountInput.toIntOrNull() ?: 10) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (state.dialQueue.isNotEmpty()) {
                        state.dialQueue.take(5).forEach { target ->
                            Surface(
                                color = SimFlowColors.SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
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
                                        Text(target.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(target.normalizedPhone, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SimFlowColors.TextSecondary)
                                    }
                                    Button(
                                        onClick = { viewModel.callContact(target) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SimFlowColors.Emerald,
                                            contentColor = androidx.compose.ui.graphics.Color.White
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Gọi", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Gọi", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onExportCallHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SimFlowColors.Border)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = SimFlowColors.Sky)
                        Spacer(Modifier.width(6.dp))
                        Text("Xuất Excel lịch sử gọi (.xlsx)", color = SimFlowColors.Sky, fontSize = 12.sp)
                    }
                }
            }
        }

        // Cloud Voicebot AI Auto-Call Card (Option B)
        item {
            val selectedCount = state.contacts.count { it.selected }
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
                        Text("Bot AI Gọi tự động (Cloud Voicebot)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Surface(
                            color = if (state.voicebotEndpoint.isNotBlank() && state.voicebotApiKey.isNotBlank()) {
                                SimFlowColors.EmeraldContainer
                            } else SimFlowColors.AmberContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (state.voicebotEndpoint.isNotBlank() && state.voicebotApiKey.isNotBlank()) "Sẵn sàng" else "Chưa cài API",
                                color = if (state.voicebotEndpoint.isNotBlank() && state.voicebotApiKey.isNotBlank()) SimFlowColors.Emerald else SimFlowColors.Amber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        "Đẩy danh sách khách đang chọn lên tổng đài AI (Vbee / Stringee / OMICall) để Bot tự gọi đọc kịch bản.",
                        fontSize = 12.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    if (state.voicebotRunning) {
                        Text(
                            text = state.voicebotStatus,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SimFlowColors.PrimaryDark
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (state.voicebotTotal > 0) state.voicebotDone.toFloat() / state.voicebotTotal.toFloat() else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = SimFlowColors.Primary
                        )
                        Button(
                            onClick = { viewModel.stopVoicebotCampaign() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Rose, contentColor = androidx.compose.ui.graphics.Color.White)
                        ) {
                            Text("Dừng Bot gọi", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        VpGradientButton(
                            text = "Bot AI gọi $selectedCount khách đang chọn",
                            onClick = { viewModel.startVoicebotCampaign() },
                            leadingIcon = {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "LỊCH SỬ GỬI SMS (${state.logs.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SimFlowColors.TextSecondary,
                letterSpacing = 0.8.sp
            )
        }

        if (state.logs.isEmpty()) {
            item {
                Surface(
                    color = SimFlowColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SimFlowColors.Border)
                ) {
                    Text(
                        text = "Chưa có nhật ký gửi SMS nào. Hãy chạy một chiến dịch ở tab Gửi SMS.",
                        fontSize = 13.sp,
                        color = SimFlowColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.logs.take(100), key = { it.id }) { log ->
                val isFailed = log.status == "FAILED"
                val badgeBg = if (isFailed) SimFlowColors.RoseContainer else SimFlowColors.EmeraldContainer
                val badgeFg = if (isFailed) SimFlowColors.Rose else SimFlowColors.Emerald

                Surface(
                    color = SimFlowColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SimFlowColors.Border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(log.timestamp, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SimFlowColors.TextSecondary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${log.phone} · ${log.simLabel}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SimFlowColors.TextSecondary)
                            Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                Text(log.status, color = badgeFg, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        if (log.detail.isNotBlank()) {
                            Text(log.detail, fontSize = 11.sp, color = if (isFailed) SimFlowColors.Rose else SimFlowColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
