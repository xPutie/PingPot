package com.simflow.sms.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import com.simflow.sms.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.ui.AppTab
import com.simflow.sms.ui.DuplicateGroup
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.UiState
import com.simflow.sms.ui.components.AnimatedChristmasTreeBadge
import com.simflow.sms.ui.components.FestiveFairyLights
import com.simflow.sms.ui.components.KpiCard
import com.simflow.sms.ui.components.MerryXmasRibbonBadge
import com.simflow.sms.ui.components.SimStatusChip
import com.simflow.sms.ui.components.SnowCapOverlay
import com.simflow.sms.ui.components.SnowfallOverlay
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun HomeScreen(
    state: UiState,
    viewModel: MainViewModel,
    onPickExcel: () -> Unit,
    onExportExcel: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    var showDedupeDialog by remember { mutableStateOf(false) }
    var showFailedDialog by remember { mutableStateOf(false) }
    var showUssdDialog by remember { mutableStateOf(false) }
    var showContactsSyncDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var duplicates by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }

    val selectedCount = state.contacts.count { it.selected }
    val sim1Count = state.contacts.count { it.selected && it.assignedSimSlot == 1 }
    val sim2Count = state.contacts.count { it.selected && it.assignedSimSlot == 2 }
    val sim1Weight = if (selectedCount > 0) (sim1Count.toFloat() / selectedCount.toFloat()).coerceIn(0.08f, 0.92f) else 0.5f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.putie_logo),
                        contentDescription = "Logo Putie Debt",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ping",
                            color = SimFlowColors.PrimaryDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bot",
                            color = SimFlowColors.Primary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.christmasMode) {
                            Spacer(Modifier.width(6.dp))
                            AnimatedChristmasTreeBadge()
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val unreadCount = state.notifications.count { !it.read }
                    Surface(
                        modifier = Modifier.clickable {
                            showNotificationsDialog = true
                            viewModel.markAllNotificationsRead()
                        },
                        color = SimFlowColors.Surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, SimFlowColors.Border),
                        shadowElevation = 1.dp
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Icon(
                                imageVector = if (unreadCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = "Trung tâm thông báo",
                                tint = if (unreadCount > 0) SimFlowColors.Primary else SimFlowColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .background(SimFlowColors.Rose, CircleShape)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.clickable { viewModel.refreshSims() },
                        color = SimFlowColors.Surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, SimFlowColors.Border),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        if (state.sims.isNotEmpty()) SimFlowColors.Emerald else SimFlowColors.Amber,
                                        CircleShape
                                    )
                            )
                            Text(
                                text = if (state.sims.isNotEmpty()) "${state.sims.size} SIM" else "Quét SIM",
                                color = SimFlowColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
                if (state.christmasMode) {
                    FestiveFairyLights(modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // Emerald Cashflow Hero Bento Card
        item {
            val totalSelected = (sim1Count + sim2Count).coerceAtLeast(1)
            val sim1Weight = (sim1Count.toFloat() / totalSelected.toFloat()).coerceIn(0f, 1f)
            val sim2Weight = (sim2Count.toFloat() / totalSelected.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                SimFlowColors.PrimaryDark,
                                SimFlowColors.PrimaryMid,
                                SimFlowColors.Emerald
                            )
                        )
                    )
            ) {
                if (state.christmasMode) {
                    SnowfallOverlay(modifier = Modifier.matchParentSize())
                    SnowCapOverlay(modifier = Modifier.align(Alignment.TopCenter))
                }
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.christmasMode) {
                        MerryXmasRibbonBadge()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DANH SÁCH ĐANG MỞ",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = state.fileName,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "${state.contacts.size} khách",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Đã chọn $selectedCount",
                                    color = SimFlowColors.MintGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SIM 1 · $sim1Count số",
                                color = SimFlowColors.MintGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "SIM 2 · $sim2Count số",
                                color = Color(0xFFFF8A93),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            if (sim1Weight > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(sim1Weight.coerceAtLeast(0.02f))
                                        .background(SimFlowColors.MintGlow)
                                )
                            }
                            if (sim2Weight > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(sim2Weight.coerceAtLeast(0.02f))
                                        .background(Color(0xFFFF4D5E))
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onPickExcel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = SimFlowColors.PrimaryDark
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Chọn file Excel & Bắt đầu gửi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    if (state.contacts.isEmpty()) {
                        TextButton(
                            onClick = { viewModel.loadSampleDemoContacts() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hoặc nạp 5 khách hàng mẫu để thử ngay →",
                                color = SimFlowColors.MintGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Keep SIM Hardware details compact below Hero
        if (state.sims.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.sims.take(2).forEach { sim ->
                        val isViettel = sim.carrierName.contains("Viettel", ignoreCase = true)
                        val s5State = state.s5StatusBySlot[sim.slotNumber]
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SimStatusChip(
                                slotNumber = sim.slotNumber,
                                carrierName = sim.carrierName,
                                phoneNumber = sim.phoneNumber,
                                active = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isViettel) {
                                Surface(
                                    onClick = { viewModel.checkViettelS5(sim.slotNumber) },
                                    enabled = s5State?.isChecking != true,
                                    color = if (s5State?.remainingSms != null) {
                                        SimFlowColors.EmeraldContainer
                                    } else {
                                        SimFlowColors.Surface
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (s5State?.remainingSms != null) {
                                            SimFlowColors.Emerald.copy(alpha = 0.45f)
                                        } else {
                                            SimFlowColors.Border
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                s5State?.isChecking == true -> "SIM ${sim.slotNumber} · Đang KT..."
                                                s5State?.remainingSms != null -> "SIM ${sim.slotNumber} · Còn ${s5State.remainingSms} tin"
                                                else -> "SIM ${sim.slotNumber} · KT gói S5"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (s5State?.remainingSms != null) {
                                                SimFlowColors.PrimaryDark
                                            } else {
                                                SimFlowColors.Primary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "↻",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SimFlowColors.Primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2-Column Clean Action Grid
        item {
            Text(
                text = "CÔNG CỤ HỖ TRỢ",
                color = SimFlowColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        title = "Lọc trùng SĐT",
                        subtitle = "Quét & xóa bản lặp",
                        icon = Icons.Rounded.FilterList,
                        accent = SimFlowColors.Sky,
                        modifier = Modifier.weight(1f)
                    ) {
                        duplicates = viewModel.findDuplicates()
                        showDedupeDialog = true
                    }
                    ActionTile(
                        title = "Gửi lại SMS lỗi",
                        subtitle = "${state.failedBatches.size} lô cần xử lý",
                        icon = Icons.Rounded.Replay,
                        accent = SimFlowColors.Amber,
                        modifier = Modifier.weight(1f)
                    ) {
                        showFailedDialog = true
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        title = "Kiểm tra gói SIM",
                        subtitle = "USSD *101# / 191",
                        icon = Icons.Rounded.SimCard,
                        accent = SimFlowColors.Emerald,
                        modifier = Modifier.weight(1f)
                    ) {
                        showUssdDialog = true
                    }
                    ActionTile(
                        title = "Đồng bộ danh bạ",
                        subtitle = "Theo lô 50 (${state.syncedContactsCount} đã lưu)",
                        icon = Icons.Rounded.Contacts,
                        accent = SimFlowColors.Violet,
                        modifier = Modifier.weight(1f)
                    ) {
                        viewModel.refreshSyncedCount()
                        showContactsSyncDialog = true
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        title = "Xuất Excel (.xlsx)",
                        subtitle = "Báo cáo trạng thái",
                        icon = Icons.Rounded.FileDownload,
                        accent = SimFlowColors.Emerald,
                        modifier = Modifier.weight(1f),
                        onClick = onExportExcel
                    )
                    ActionTile(
                        title = "Quay số & Gọi",
                        subtitle = "${state.callHistory.size} cuộc gọi đã lưu",
                        icon = Icons.Rounded.PhoneInTalk,
                        accent = SimFlowColors.Sky,
                        modifier = Modifier.weight(1f)
                    ) {
                        viewModel.selectTab(AppTab.HISTORY)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionTile(
                        title = "Sao lưu dữ liệu",
                        subtitle = "Xuất file .json",
                        icon = Icons.Rounded.Backup,
                        accent = SimFlowColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onExportBackup
                    )
                    ActionTile(
                        title = "Khôi phục / Xóa",
                        subtitle = "Nạp lại .json backup",
                        icon = Icons.Rounded.DeleteSweep,
                        accent = SimFlowColors.Rose,
                        modifier = Modifier.weight(1f),
                        onClick = onRestoreBackup
                    )
                }
            }
        }
    }

    // Deduplicate Dialog
    if (showDedupeDialog) {
        AlertDialog(
            onDismissRequest = { showDedupeDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Lọc trùng số điện thoại", fontWeight = FontWeight.Bold) },
            text = {
                if (duplicates.isEmpty()) {
                    Text("Không phát hiện số điện thoại trùng lặp trong danh sách hiện tại.", color = SimFlowColors.TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Phát hiện ${duplicates.size} số điện thoại bị trùng:", color = SimFlowColors.Amber, fontSize = 13.sp)
                        duplicates.take(8).forEach { dup ->
                            Text(
                                text = "• ${dup.phone} — ${dup.count} dòng (dòng ${dup.rowNumbers.joinToString(", ")})",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = SimFlowColors.TextPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (duplicates.isNotEmpty()) {
                    Button(
                        onClick = {
                            viewModel.removeDuplicates()
                            showDedupeDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Emerald)
                    ) { Text("Xóa bản trùng") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDedupeDialog = false }) { Text("Đóng") }
            }
        )
    }

    // Failed SMS Batches Dialog
    if (showFailedDialog) {
        AlertDialog(
            onDismissRequest = { showFailedDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Gửi lại SMS lỗi", fontWeight = FontWeight.Bold) },
            text = {
                if (state.failedBatches.isEmpty()) {
                    Text("Chưa có lô gửi lỗi nào được ghi nhận.", color = SimFlowColors.TextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.failedBatches, key = { it.id }) { batch ->
                            Surface(
                                color = SimFlowColors.SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SimFlowColors.Border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${batch.timestamp} • ${batch.items.size} khách lỗi",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = SimFlowColors.Amber
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { viewModel.deleteFailedBatch(batch.id) }) {
                                            Text("Xóa", color = SimFlowColors.Rose)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                viewModel.restoreFailedBatch(batch.id)
                                                showFailedDialog = false
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Emerald)
                                        ) { Text("Đưa vào hàng đợi") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFailedDialog = false }) { Text("Đóng") }
            }
        )
    }

    // USSD & Package Check Dialog
    if (showUssdDialog) {
        var newLabel by remember { mutableStateOf("") }
        var newCode by remember { mutableStateOf("*101#") }
        var newSimSlot by remember { mutableIntStateOf(1) }
        var showAddForm by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showUssdDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Kiểm tra gói & Tài khoản SIM", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.ussdConfigs.forEach { cfg ->
                        Surface(
                            color = SimFlowColors.SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SimFlowColors.Border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cfg.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        text = if (cfg.isUssd) "SIM ${cfg.simSlot} · USSD ${cfg.code}" else "SIM ${cfg.simSlot} · SMS '${cfg.code}' → ${cfg.targetNumber}",
                                        fontSize = 11.sp,
                                        color = SimFlowColors.TextSecondary
                                    )
                                }
                                Button(
                                    onClick = { viewModel.runUssdConfig(cfg) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Emerald)
                                ) { Text("Chạy", fontSize = 12.sp) }
                            }
                        }
                    }

                    if (showAddForm) {
                        OutlinedTextField(
                            value = newLabel,
                            onValueChange = { newLabel = it },
                            label = { Text("Tên cấu hình (vd: Kiểm tra M090)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newCode,
                            onValueChange = { newCode = it },
                            label = { Text("Mã USSD (vd: *101#)") },
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { newSimSlot = 1 }) {
                                Text("SIM 1", color = if (newSimSlot == 1) SimFlowColors.Emerald else SimFlowColors.TextSecondary)
                            }
                            OutlinedButton(onClick = { newSimSlot = 2 }) {
                                Text("SIM 2", color = if (newSimSlot == 2) SimFlowColors.Sky else SimFlowColors.TextSecondary)
                            }
                            Button(onClick = {
                                viewModel.addUssdConfig(newLabel, newCode, newSimSlot, true, "")
                                showAddForm = false
                                newLabel = ""
                            }) { Text("Lưu") }
                        }
                    } else {
                        TextButton(onClick = { showAddForm = true }) {
                            Text("+ Thêm cấu hình USSD")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showUssdDialog = false }) { Text("Đóng") }
            }
        )
    }

    // USSD Live Result Dialog
    state.ussdResultText?.let { resp ->
        AlertDialog(
            onDismissRequest = { viewModel.clearUssdResult() },
            containerColor = SimFlowColors.Surface,
            title = { Text("Phản hồi nhà mạng", fontWeight = FontWeight.Bold) },
            text = { Text(resp, fontSize = 13.sp, color = SimFlowColors.TextPrimary) },
            confirmButton = {
                Button(onClick = { viewModel.clearUssdResult() }) { Text("Đã hiểu") }
            }
        )
    }

    // Contacts Sync Dialog
    if (showContactsSyncDialog) {
        AlertDialog(
            onDismissRequest = { showContactsSyncDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Đồng bộ danh bạ theo lô 50", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Số liên hệ hiện đang gắn nhãn [SIMFlow-Sync] trong danh bạ: ${state.syncedContactsCount}",
                        fontSize = 13.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    Button(
                        onClick = {
                            viewModel.syncNext50Contacts()
                            showContactsSyncDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Emerald)
                    ) { Text("Đồng bộ tối đa 50 số vào danh bạ") }
                    OutlinedButton(
                        onClick = {
                            viewModel.clearSyncedContacts()
                            showContactsSyncDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, SimFlowColors.Rose)
                    ) { Text("Xóa danh bạ đã đồng bộ", color = SimFlowColors.Rose) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContactsSyncDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("Trung tâm thông báo", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                if (state.notifications.isEmpty()) {
                    Text(
                        "Chưa có thông báo mới. Khi bạn nạp file, gửi xong đợt SMS hoặc có khách rep tin nhắn, thông báo sẽ lưu tại đây.",
                        fontSize = 12.sp,
                        color = SimFlowColors.TextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.notifications, key = { it.id }) { n ->
                            Surface(
                                color = if (n.isAlert) SimFlowColors.RoseContainer else SimFlowColors.SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (n.isAlert) SimFlowColors.Rose.copy(alpha = 0.3f) else SimFlowColors.Border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = n.title,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (n.isAlert) SimFlowColors.Rose else SimFlowColors.PrimaryDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(n.timestamp, fontSize = 10.sp, color = SimFlowColors.TextSecondary)
                                    }
                                    Text(n.message, fontSize = 12.sp, color = SimFlowColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("Đóng") }
            },
            dismissButton = {
                if (state.notifications.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearNotifications() }) {
                        Text("Xóa hết", color = SimFlowColors.Rose)
                    }
                }
            }
        )
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clickable(onClick = onClick),
        color = SimFlowColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SimFlowColors.Border),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = SimFlowColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = SimFlowColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
