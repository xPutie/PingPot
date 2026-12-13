package com.simflow.sms.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.engine.ZaloHelper
import com.simflow.sms.model.ZaloScanStatus
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.UiState
import com.simflow.sms.ui.components.VpGradientButton
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun ZaloScreen(
    state: UiState,
    viewModel: MainViewModel,
    onPickZaloExcel: () -> Unit,
    onExportZaloExcel: () -> Unit
) {
    val context = LocalContext.current
    val accessibilityReady = ZaloHelper.isAccessibilityEnabled(context)
    var showTemplateDialog by remember { mutableStateOf(false) }

    val filtered = remember(state.zaloContacts, state.zaloFilter, state.zaloSearch) {
        state.zaloContacts.filter { z ->
            val matchStatus = state.zaloFilter == null || z.zaloStatus == state.zaloFilter
            val q = state.zaloSearch.trim()
            val matchSearch = q.isEmpty() || z.name.contains(q, ignoreCase = true) || z.phone.contains(q)
            matchStatus && matchSearch
        }
    }
    val filteredIds = remember(filtered) { filtered.map { it.id }.toSet() }
    val allSelected = filtered.isNotEmpty() && filtered.all { it.selected }
    val selectedList = state.zaloContacts.filter { it.selected }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Quét & Gửi Zalo", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SimFlowColors.TextPrimary)
                Text(state.zaloFileName, fontSize = 11.sp, color = SimFlowColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { showTemplateDialog = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Text("Mẫu Zalo", fontSize = 12.sp, color = SimFlowColors.Primary)
            }
        }

        // Accessibility Service Status Banner
        Surface(
            color = if (accessibilityReady) SimFlowColors.EmeraldContainer else SimFlowColors.AmberContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, (if (accessibilityReady) SimFlowColors.Emerald else SimFlowColors.Amber).copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (accessibilityReady) "Trợ năng quét Zalo: Đã bật" else "Trợ năng tự động quét Zalo: Chưa bật",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (accessibilityReady) SimFlowColors.Emerald else SimFlowColors.Amber
                    )
                    Text(
                        text = if (accessibilityReady) "Hỗ trợ tự nhận diện Có Zalo / Không Zalo khi mở app." else "Vẫn mở trực tiếp zalo.me & copy sẵn tin nhắn bình thường.",
                        fontSize = 11.sp,
                        color = SimFlowColors.TextSecondary
                    )
                }
                if (!accessibilityReady) {
                    TextButton(onClick = { ZaloHelper.openAccessibilitySettings(context) }) {
                        Text("Bật ngay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Top Action Row: Import, Copy from SMS, Dedupe, Export
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(SimFlowColors.PrimaryDark, SimFlowColors.Primary)))
                    .clickable(onClick = onPickZaloExcel)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Nhập file", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            OutlinedButton(
                onClick = { viewModel.copySmsListToZalo() },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lấy từ DS SMS", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { viewModel.dedupeZaloContacts() },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lọc trùng", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onExportZaloExcel,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Xuất file", fontSize = 12.sp)
            }
        }

        // Search
        OutlinedTextField(
            value = state.zaloSearch,
            onValueChange = { viewModel.setZaloSearch(it) },
            placeholder = { Text("Tìm tên hoặc SĐT Zalo...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        // Status Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = state.zaloFilter == null,
                onClick = { viewModel.setZaloFilter(null) },
                label = { Text("Tất cả (${state.zaloContacts.size})", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SimFlowColors.PrimaryContainer)
            )
            ZaloScanStatus.entries.forEach { st ->
                val count = state.zaloContacts.count { it.zaloStatus == st }
                FilterChip(
                    selected = state.zaloFilter == st,
                    onClick = { viewModel.setZaloFilter(st) },
                    label = { Text("${st.label} ($count)", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SimFlowColors.PrimaryContainer)
                )
            }
        }

        // Select All / Delete Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { viewModel.toggleAllZalo(!allSelected, filteredIds) }
            ) {
                Checkbox(
                    checked = allSelected,
                    onCheckedChange = { viewModel.toggleAllZalo(it, filteredIds) },
                    colors = CheckboxDefaults.colors(checkedColor = SimFlowColors.Primary)
                )
                Text("Chọn tất cả (${filtered.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = { viewModel.deleteSelectedZalo() }) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = SimFlowColors.Rose, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Xóa đã chọn", color = SimFlowColors.Rose, fontSize = 12.sp)
            }
        }

        // Contact List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val (stBg, stFg) = when (item.zaloStatus) {
                    ZaloScanStatus.HAS_ZALO, ZaloScanStatus.SENT -> SimFlowColors.EmeraldContainer to SimFlowColors.Emerald
                    ZaloScanStatus.NO_ZALO -> SimFlowColors.RoseContainer to SimFlowColors.Rose
                    ZaloScanStatus.UNSCANNED -> Color(0xFFF1F5F9) to SimFlowColors.TextSecondary
                }
                Surface(
                    color = SimFlowColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (item.selected) SimFlowColors.Primary.copy(alpha = 0.45f) else SimFlowColors.Border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { viewModel.toggleZaloSelect(item.id) },
                                colors = CheckboxDefaults.colors(checkedColor = SimFlowColors.Primary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.phone, fontSize = 12.sp, color = SimFlowColors.TextSecondary)
                            }
                            Surface(color = stBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = item.zaloStatus.label,
                                    color = stFg,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.openZaloForContact(item, "SCAN") },
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) { Text("Quét Zalo", fontSize = 11.sp) }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(SimFlowColors.PrimaryDark, SimFlowColors.Primary)))
                                    .clickable { viewModel.openZaloForContact(item, "SEND") }
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Nhắn Zalo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            OutlinedButton(
                                onClick = {
                                    val next = when (item.zaloStatus) {
                                        ZaloScanStatus.UNSCANNED -> ZaloScanStatus.HAS_ZALO
                                        ZaloScanStatus.HAS_ZALO -> ZaloScanStatus.SENT
                                        ZaloScanStatus.SENT -> ZaloScanStatus.NO_ZALO
                                        ZaloScanStatus.NO_ZALO -> ZaloScanStatus.UNSCANNED
                                    }
                                    viewModel.markZaloStatus(item.id, next)
                                },
                                modifier = Modifier.heightIn(min = 38.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) { Text("Đổi trạng thái", fontSize = 10.sp) }
                        }
                    }
                }
            }
        }

        // Batch Zalo Scan & Send Controls
        val unscannedSelected = selectedList.count { it.zaloStatus == ZaloScanStatus.UNSCANNED }
        val hasZaloSelected = selectedList.count { it.zaloStatus == ZaloScanStatus.HAS_ZALO }
        val noZaloCount = state.zaloContacts.count { it.zaloStatus == ZaloScanStatus.NO_ZALO }

        if (state.zaloBatchRunning) {
            Surface(
                color = SimFlowColors.PrimaryContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SimFlowColors.Primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.zaloBatchStatus,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SimFlowColors.PrimaryDark,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.zaloBatchDone}/${state.zaloBatchTotal}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SimFlowColors.Primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (state.zaloBatchTotal > 0) {
                                state.zaloBatchDone.toFloat() / state.zaloBatchTotal.toFloat()
                            } else 0f
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = SimFlowColors.Primary,
                        trackColor = Color.White
                    )
                    Button(
                        onClick = { viewModel.stopZaloBatch() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Rose, contentColor = Color.White)
                    ) {
                        Text("Dừng chạy Zalo", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.startZaloBatch("SCAN") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.5.dp, SimFlowColors.PrimaryDark),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = SimFlowColors.PrimaryDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Quét Zalo ($unscannedSelected)",
                            color = SimFlowColors.PrimaryDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                    VpGradientButton(
                        text = "Gửi có Zalo ($hasZaloSelected)",
                        onClick = { viewModel.startZaloBatch("SEND") },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    )
                }
                if (noZaloCount > 0) {
                    OutlinedButton(
                        onClick = { viewModel.sendNoZaloToSmsTab() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SimFlowColors.Amber)
                    ) {
                        Text(
                            text = "Chuyển $noZaloCount số Không có Zalo sang tab SMS →",
                            color = SimFlowColors.Amber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showTemplateDialog) {
        var tplText by remember { mutableStateOf(state.zaloMessageTemplate) }
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Mẫu tin nhắn Zalo", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tplText,
                    onValueChange = { tplText = it },
                    label = { Text("Nội dung ({ten}, {sdt}, {ghi_chu})") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateZaloTemplate(tplText)
                        showTemplateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Primary, contentColor = Color.White)
                ) { Text("Lưu mẫu") }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Đóng") }
            }
        )
    }
}
