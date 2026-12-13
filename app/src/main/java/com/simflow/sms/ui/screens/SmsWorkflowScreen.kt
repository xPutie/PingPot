package com.simflow.sms.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.engine.VietnamCarrierDetector
import com.simflow.sms.model.CampaignProgress
import com.simflow.sms.model.Carrier
import com.simflow.sms.model.DelayMode
import com.simflow.sms.model.SimRoutingMode
import com.simflow.sms.model.ContactSendStatus
import com.simflow.sms.model.SmsTemplate
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.UiState
import com.simflow.sms.ui.components.CarrierBadge
import com.simflow.sms.ui.components.FestiveCompletionBurst
import com.simflow.sms.ui.components.SnowCapOverlay
import com.simflow.sms.ui.components.SnowfallOverlay
import com.simflow.sms.ui.components.SpinningSnowGauge
import com.simflow.sms.ui.components.StatusPill
import com.simflow.sms.ui.components.VpGradientButton
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun SmsWorkflowScreen(
    state: UiState,
    progress: CampaignProgress,
    viewModel: MainViewModel,
    onPickExcel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clean, compact, non-wrapping 3-Step Header
        Surface(
            color = SimFlowColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SimFlowColors.Border),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("1. Danh sách", "2. Mẫu & SIM", "3. Gửi tin").forEachIndexed { idx, label ->
                    val active = state.smsStep == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (active) {
                                    Modifier.background(
                                        Brush.horizontalGradient(
                                            listOf(SimFlowColors.PrimaryDark, SimFlowColors.Primary)
                                        )
                                    )
                                } else {
                                    Modifier.background(Color.Transparent)
                                }
                            )
                            .clickable { viewModel.setSmsStep(idx) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else SimFlowColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = state.smsStep,
            transitionSpec = {
                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                    fadeOut(spring(stiffness = Spring.StiffnessMedium))
            },
            label = "smsStepAnim"
        ) { step ->
            when (step) {
                0 -> StepFileAndSim(state, viewModel, onPickExcel)
                1 -> StepTemplateAndDelay(state, viewModel)
                else -> StepRunCampaign(state, progress, viewModel)
            }
        }
    }
}

@Composable
private fun StepFileAndSim(
    state: UiState,
    viewModel: MainViewModel,
    onPickExcel: () -> Unit
) {
    var showSimTools by remember { mutableStateOf(state.contacts.isEmpty()) }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, UNSENT, SENT, FAILED
    var showBatchDialog by remember { mutableStateOf(false) }
    var batchCountInput by remember { mutableStateOf("40") }
    var batchOnlyUnsent by remember { mutableStateOf(true) }

    val filteredContacts = remember(state.contacts, state.searchQuery, state.carrierFilter, statusFilter) {
        state.contacts.filter { c ->
            val matchCarrier = state.carrierFilter == null || c.carrier == state.carrierFilter
            val matchStatus = when (statusFilter) {
                "UNSENT" -> c.status != ContactSendStatus.SENT && c.status != ContactSendStatus.DELIVERED
                "SENT" -> c.status == ContactSendStatus.SENT || c.status == ContactSendStatus.DELIVERED
                "FAILED" -> c.status == ContactSendStatus.FAILED
                "REPLIED" -> c.replyText.isNotBlank()
                else -> true
            }
            val q = state.searchQuery.trim()
            val matchSearch = q.isEmpty() ||
                c.name.contains(q, ignoreCase = true) ||
                c.normalizedPhone.contains(q) ||
                c.cccd.contains(q, ignoreCase = true)
            matchCarrier && matchStatus && matchSearch
        }
    }
    val selectedContacts = state.contacts.filter { it.selected }
    val sim1Count = selectedContacts.count { it.assignedSimSlot == 1 }
    val sim2Count = selectedContacts.count { it.assignedSimSlot == 2 }
    val filteredIds = remember(filteredContacts) { filteredContacts.map { it.id }.toSet() }
    val allFilteredSelected = filteredContacts.isNotEmpty() && filteredContacts.all { it.selected }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Search + Collapsible SIM Tools Trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Tìm tên, SĐT, CCCD...", fontSize = 12.sp, maxLines = 1) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            Surface(
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .clickable { showSimTools = !showSimTools },
                color = if (showSimTools) SimFlowColors.PrimaryContainer else SimFlowColors.Surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (showSimTools) SimFlowColors.Primary else SimFlowColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Công cụ SIM",
                        tint = if (showSimTools) SimFlowColors.Primary else SimFlowColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "SIM",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showSimTools) SimFlowColors.Primary else SimFlowColors.TextPrimary
                    )
                    Icon(
                        if (showSimTools) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (showSimTools) SimFlowColors.Primary else SimFlowColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Collapsible SIM & Excel Control Drawer (keeps list spacious!)
        AnimatedVisibility(visible = showSimTools) {
            Surface(
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.fileName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SimFlowColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { viewModel.refreshSims() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Quét SIM", fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = onPickExcel,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Đổi Excel", fontSize = 11.sp)
                            }
                        }
                    }

                    // Interactive SIM 1 & SIM 2 Selector Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val s1 = state.sims.firstOrNull { it.slotNumber == 1 }
                        val s2 = state.sims.firstOrNull { it.slotNumber == 2 }
                        val onlySim1 = sim1Count > 0 && sim2Count == 0
                        val onlySim2 = sim2Count > 0 && sim1Count == 0
                        Surface(
                            color = SimFlowColors.EmeraldContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (onlySim1) 2.dp else 1.dp, if (onlySim1) SimFlowColors.Emerald else SimFlowColors.Emerald.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.assignSelectedToSim(1) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "SIM 1 · ${s1?.carrierName ?: "Trống"}",
                                    color = SimFlowColors.Emerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sim1Count số gán" + if (onlySim1) " · Chỉ SIM 1" else "",
                                    fontSize = 11.sp,
                                    color = SimFlowColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = SimFlowColors.SkyContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (onlySim2) 2.dp else 1.dp, if (onlySim2) SimFlowColors.Sky else SimFlowColors.Sky.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.assignSelectedToSim(2) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "SIM 2 · ${s2?.carrierName ?: "Trống"}",
                                    color = SimFlowColors.Sky,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sim2Count số gán" + if (onlySim2) " · Chỉ SIM 2" else "",
                                    fontSize = 11.sp,
                                    color = SimFlowColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.autoAssignSimsByCarrier() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Chia theo mạng", fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.splitSimsEvenly() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("Chia đều 2 SIM", fontSize = 11.sp, maxLines = 1)
                        }
                    }

                }
            }
        }

        // Carrier Filter Chips (synchronized with selected contacts!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = state.carrierFilter == null,
                onClick = { viewModel.selectOnlyCarrier(null) },
                label = { Text("Tất cả (${state.contacts.size})", fontSize = 11.sp, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SimFlowColors.Primary,
                    selectedLabelColor = Color.White
                )
            )
            Carrier.entries.forEach { carrier ->
                val count = state.contacts.count { it.carrier == carrier }
                if (count > 0) {
                    FilterChip(
                        selected = state.carrierFilter == carrier,
                        onClick = { viewModel.selectOnlyCarrier(carrier) },
                        label = { Text("${carrier.displayName} ($count)", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SimFlowColors.Primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Status Filter Row (Chưa gửi / Đã gửi / Lỗi / Đã rep)
        val sentTotal = state.contacts.count {
            it.status == ContactSendStatus.SENT || it.status == ContactSendStatus.DELIVERED
        }
        val unsentTotal = state.contacts.size - sentTotal
        val failedTotal = state.contacts.count { it.status == ContactSendStatus.FAILED }
        val repliedTotal = state.contacts.count { it.replyText.isNotBlank() }
        val recentDupTotal = state.contacts.count { it.recentlySentDaysAgo != null && it.selected }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("ALL", "Tất cả trạng thái", SimFlowColors.Primary),
                Triple("UNSENT", "Chưa gửi ($unsentTotal)", SimFlowColors.Amber),
                Triple("SENT", "Đã gửi ($sentTotal)", SimFlowColors.Emerald),
                Triple("REPLIED", "Đã rep ($repliedTotal)", SimFlowColors.PrimaryDark),
                Triple("FAILED", "Lỗi ($failedTotal)", SimFlowColors.Rose)
            ).forEach { (key, label, tint) ->
                val active = statusFilter == key
                Surface(
                    modifier = Modifier.clickable { statusFilter = key },
                    color = if (active) tint.copy(alpha = 0.14f) else SimFlowColors.Surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) tint else SimFlowColors.Border)
                ) {
                    Text(
                        text = label,
                        color = if (active) tint else SimFlowColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            if (recentDupTotal > 0) {
                Surface(
                    modifier = Modifier.clickable { viewModel.deselectRecentlySent() },
                    color = SimFlowColors.AmberContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SimFlowColors.Amber)
                ) {
                    Text(
                        text = "Bỏ $recentDupTotal số nhắc <3 ngày",
                        color = SimFlowColors.Amber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Quick Bar: Chọn tất / Chọn theo SL (40) / Xóa
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { viewModel.toggleAllFiltered(!allFilteredSelected, filteredIds) }
            ) {
                Checkbox(
                    checked = allFilteredSelected,
                    onCheckedChange = { viewModel.toggleAllFiltered(it, filteredIds) },
                    colors = CheckboxDefaults.colors(checkedColor = SimFlowColors.Primary)
                )
                Text("Chọn (${filteredContacts.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.clickable { showBatchDialog = true },
                    color = SimFlowColors.PrimaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SimFlowColors.Primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SimFlowColors.Primary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "Chọn SL (${batchCountInput.ifBlank { "40" }})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SimFlowColors.Primary
                        )
                    }
                }
                TextButton(
                    onClick = { viewModel.deleteSelectedContacts() },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = SimFlowColors.Rose, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Xóa (${selectedContacts.size})", color = SimFlowColors.Rose, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Full-height Scrollable Customer List
        if (filteredContacts.isEmpty()) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                color = SimFlowColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SimFlowColors.Border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Chưa có dữ liệu khách hàng", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Bấm nút bên dưới để chọn file Excel (.xlsx / .csv)", fontSize = 12.sp, color = SimFlowColors.TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onPickExcel,
                        colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Primary, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Excel ngay")
                    }
                }
            }
        } else {
            val haptic = LocalHapticFeedback.current
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(filteredContacts, key = { _, item -> item.id }) { idx, contact ->
                    @OptIn(ExperimentalMaterial3Api::class)
                    val swipeState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.assignContactSim(contact.id, 1)
                                }
                                SwipeToDismissBoxValue.EndToStart -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.assignContactSim(contact.id, 2)
                                }
                                else -> {}
                            }
                            false
                        }
                    )
                    @OptIn(ExperimentalMaterial3Api::class)
                    SwipeToDismissBox(
                        state = swipeState,
                        backgroundContent = {
                            val isRight = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                            val bg = if (isRight) SimFlowColors.Emerald else SimFlowColors.Rose
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd
                            ) {
                                Text(
                                    text = if (isRight) "Gán SIM 1" else "Gán SIM 2",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    ) {
                        Surface(
                            color = SimFlowColors.Surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (contact.selected) SimFlowColors.Primary.copy(alpha = 0.4f) else SimFlowColors.Border
                            )
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleSelectContact(contact.id) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = contact.selected,
                                onCheckedChange = { viewModel.toggleSelectContact(contact.id) },
                                colors = CheckboxDefaults.colors(checkedColor = SimFlowColors.Primary)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        fontSize = 11.sp,
                                        color = SimFlowColors.TextSecondary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = contact.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = contact.normalizedPhone,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = SimFlowColors.TextPrimary
                                    )
                                    CarrierBadge(contact.carrier)
                                    if (contact.cccd.isNotBlank()) {
                                        Text(
                                            text = contact.cccd,
                                            fontSize = 10.sp,
                                            color = SimFlowColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (contact.recentlySentDaysAgo != null) {
                                    Text(
                                        text = if (contact.recentlySentDaysAgo == 0) "Vừa nhắc hôm nay" else "Đã nhắc ${contact.recentlySentDaysAgo} ngày trước",
                                        fontSize = 10.sp,
                                        color = SimFlowColors.Amber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (contact.replyText.isNotBlank()) {
                                    Surface(
                                        color = SimFlowColors.PrimaryContainer,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = "Khách rep (${contact.replyTimestamp}): ${contact.replyText}",
                                            fontSize = 11.sp,
                                            color = SimFlowColors.PrimaryDark,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(contact.status)
                                val simColor = if (contact.assignedSimSlot == 1) SimFlowColors.Emerald else SimFlowColors.Sky
                                val simBg = if (contact.assignedSimSlot == 1) SimFlowColors.EmeraldContainer else SimFlowColors.SkyContainer
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .clickable { viewModel.toggleContactSim(contact.id) },
                                    color = simBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, simColor.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SIM ${contact.assignedSimSlot}",
                                            color = simColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                }
            }
        }

        // Sticky Bottom Bar (VPBank Pill Gradient)
        VpGradientButton(
            text = "Tiếp tục (${selectedContacts.size} số: SIM1 $sim1Count · SIM2 $sim2Count) →",
            onClick = { viewModel.setSmsStep(1) }
        )
    }

    if (showBatchDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            title = { Text("Chọn nhanh theo số lượng", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Nhập số khách hàng muốn rải đợt này (theo bộ lọc hiện tại):",
                        fontSize = 12.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("20", "40", "50", "100").forEach { preset ->
                            val active = batchCountInput == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { batchCountInput = preset },
                                color = if (active) SimFlowColors.Primary else SimFlowColors.SurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) SimFlowColors.Primary else SimFlowColors.Border)
                            ) {
                                Text(
                                    text = preset,
                                    color = if (active) Color.White else SimFlowColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = batchCountInput,
                        onValueChange = { input -> batchCountInput = input.filter { it.isDigit() } },
                        label = { Text("Số lượng người cần chọn") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { batchOnlyUnsent = !batchOnlyUnsent }
                    ) {
                        Checkbox(
                            checked = batchOnlyUnsent,
                            onCheckedChange = { batchOnlyUnsent = it },
                            colors = CheckboxDefaults.colors(checkedColor = SimFlowColors.Primary)
                        )
                        Text("Chỉ chọn số chưa gửi (bỏ qua số đã gửi)", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = batchCountInput.toIntOrNull() ?: 40
                        viewModel.selectBatchCount(n, batchOnlyUnsent, filteredIds)
                        showBatchDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Primary, contentColor = Color.White)
                ) {
                    Text("Chọn ngay")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun StepTemplateAndDelay(
    state: UiState,
    viewModel: MainViewModel
) {
    val selectedTemplate = state.templates.firstOrNull { it.id == state.selectedTemplateId }
        ?: state.templates.firstOrNull()
    val sampleContact = state.contacts.firstOrNull { it.selected } ?: state.contacts.firstOrNull()
    val previewText = VietnamCarrierDetector.renderMessage(
        template = selectedTemplate?.body ?: "",
        cccd = sampleContact?.cccd ?: "0481xxxx6770",
        name = sampleContact?.name ?: "Nguyễn Huỳnh Bảo Ngọc",
        phone = sampleContact?.normalizedPhone ?: "0935373099",
        note = sampleContact?.note ?: "",
        stripDiacritics = state.sendConfig.stripDiacritics
    )
    val segmentCount = VietnamCarrierDetector.countSegments(previewText)

    var editingTemplate by remember { mutableStateOf<SmsTemplate?>(null) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showAiToneDialog by remember { mutableStateOf(false) }
    val expiredDate = remember(selectedTemplate?.body) {
        VietnamCarrierDetector.findExpiredHardcodedDate(selectedTemplate?.body.orEmpty())
    }

    val s1 = state.sims.firstOrNull { it.slotNumber == 1 }
    val s2 = state.sims.firstOrNull { it.slotNumber == 2 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Khiên An Toàn SIM (Anti-Ban Score 0-100%)
        item {
            val avgDelay = if (state.sendConfig.delayMode == DelayMode.FIXED) {
                state.sendConfig.fixedDelaySec
            } else {
                (state.sendConfig.minDelaySec + state.sendConfig.maxDelaySec) / 2
            }
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            var safetyScore = 40
            if (avgDelay >= 25) safetyScore += 25 else if (avgDelay >= 12) safetyScore += 12
            if (state.sendConfig.delayMode == DelayMode.RANDOM) safetyScore += 10
            if (state.sendConfig.stripDiacritics) safetyScore += 10
            if (state.sendConfig.enableAutoBatchCooldown || state.contacts.count { it.selected } <= 40) safetyScore += 10
            if (hour in 8..20) safetyScore += 5
            val finalScore = safetyScore.coerceIn(0, 100)
            val isSafe = finalScore >= 80
            val scoreColor = if (isSafe) SimFlowColors.Emerald else if (finalScore >= 60) SimFlowColors.Amber else SimFlowColors.Rose
            val scoreBg = if (isSafe) SimFlowColors.EmeraldContainer else if (finalScore >= 60) SimFlowColors.AmberContainer else SimFlowColors.RoseContainer

            Surface(
                color = scoreBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Khiên An Toàn SIM: $finalScore/100 điểm",
                            color = scoreColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isSafe) "Nhịp gửi, giờ vàng & chống trùng đạt chuẩn an toàn." else "Nhịp gửi hơi nhanh hoặc chưa bật tự nghỉ 40 tin.",
                            color = SimFlowColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    if (!isSafe) {
                        Surface(
                            modifier = Modifier.clickable { viewModel.applySafeAntiBanOptimize() },
                            color = scoreColor,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Tối ưu ngay",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Template Picker & Manager Card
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
                        Text("Mẫu tin nhắn (${state.templates.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                editingTemplate = null
                                showTemplateEditor = true
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Thêm mẫu", tint = SimFlowColors.Emerald)
                            }
                            if (selectedTemplate != null) {
                                IconButton(onClick = {
                                    editingTemplate = selectedTemplate
                                    showTemplateEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Sửa mẫu", tint = SimFlowColors.Primary)
                                }
                                IconButton(onClick = { viewModel.deleteTemplate(selectedTemplate.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Xóa mẫu", tint = SimFlowColors.Rose)
                                }
                            }
                        }
                    }

                    VpGradientButton(
                        text = if (state.aiGenerating) "Gemini AI đang viết mẫu mới..." else "AI Tạo mẫu SMS mới (Gemini)",
                        onClick = { if (!state.aiGenerating) showAiToneDialog = true },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = SimFlowColors.MintGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.templates.forEach { tpl ->
                            FilterChip(
                                selected = tpl.id == selectedTemplate?.id,
                                onClick = { viewModel.selectTemplate(tpl.id) },
                                label = { Text(tpl.name, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SimFlowColors.Primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Surface(
                        color = SimFlowColors.PrimaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SimFlowColors.Primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Xem trước nội dung gửi", fontSize = 11.sp, color = SimFlowColors.Primary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${previewText.length} ký tự · $segmentCount SMS",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (segmentCount == 1) SimFlowColors.Emerald else SimFlowColors.Amber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(previewText, fontSize = 13.sp, color = SimFlowColors.TextPrimary)
                            Text(
                                text = "Biến từ Excel: aaa (CCCD), bbb (Tên), ccc (SĐT) · Ngày động: {hom_nay}, {ngay_mai}",
                                fontSize = 11.sp,
                                color = SimFlowColors.TextSecondary
                            )
                        }
                    }

                    if (expiredDate != null && selectedTemplate != null) {
                        Surface(
                            color = SimFlowColors.RoseContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SimFlowColors.Rose)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cảnh báo: Mẫu đang chứa ngày cũ $expiredDate!",
                                    color = SimFlowColors.Rose,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    modifier = Modifier.clickable {
                                        val fixed = VietnamCarrierDetector.replaceExpiredDatesWithTomorrow(selectedTemplate.body)
                                        viewModel.saveTemplate(selectedTemplate.id, selectedTemplate.name, fixed, selectedTemplate.isLockedSpam)
                                    },
                                    color = SimFlowColors.Rose,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Đổi thành {ngay_mai}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gửi SMS không dấu", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Tiết kiệm cước (160 ký tự/SMS) & tránh lỗi font", fontSize = 11.sp, color = SimFlowColors.TextSecondary)
                        }
                        Switch(
                            checked = state.sendConfig.stripDiacritics,
                            onCheckedChange = { checked ->
                                viewModel.updateSendConfig { it.copy(stripDiacritics = checked) }
                            }
                        )
                    }
                }
            }
        }

        // SIM Routing Mode Card (shows actual scanned SIM 1 & SIM 2 names!)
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
                        Text("Chọn SIM & Chiến lược rải SMS", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        TextButton(
                            onClick = { viewModel.refreshSims() },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Quét SIM", fontSize = 11.sp)
                        }
                    }

                    SimRoutingMode.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { mode ->
                                val selected = state.sendConfig.simRoutingMode == mode
                                val dynamicLabel = when (mode) {
                                    SimRoutingMode.SIM1_ONLY -> "SIM 1 (${s1?.carrierName ?: "Trống"})"
                                    SimRoutingMode.SIM2_ONLY -> "SIM 2 (${s2?.carrierName ?: "Trống"})"
                                    else -> mode.label
                                }
                                OutlinedButton(
                                    onClick = { viewModel.updateSendConfig { it.copy(simRoutingMode = mode) } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) SimFlowColors.Primary else SimFlowColors.Border),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = dynamicLabel,
                                        color = if (selected) SimFlowColors.Primary else SimFlowColors.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (state.sendConfig.simRoutingMode == SimRoutingMode.BATCH_ROTATE) {
                        NumericConfigField(
                            value = state.sendConfig.batchRotateCount,
                            min = 1,
                            max = 100,
                            label = "Số tin mỗi cụm trước khi đổi SIM (N)",
                            onValueValid = { n -> viewModel.updateSendConfig { it.copy(batchRotateCount = n) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericConfigField(
                            value = state.sendConfig.sim1MaxPerRun,
                            min = 1,
                            max = 2000,
                            label = "Trần SIM 1 / lượt",
                            onValueValid = { n -> viewModel.updateSendConfig { it.copy(sim1MaxPerRun = n) } },
                            modifier = Modifier.weight(1f)
                        )
                        NumericConfigField(
                            value = state.sendConfig.sim2MaxPerRun,
                            min = 1,
                            max = 2000,
                            label = "Trần SIM 2 / lượt",
                            onValueValid = { n -> viewModel.updateSendConfig { it.copy(sim2MaxPerRun = n) } },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericConfigField(
                            value = state.sendConfig.cooldownEveryCount,
                            min = 0,
                            max = 500,
                            label = "Nghỉ mỗi (K) tin",
                            onValueValid = { n -> viewModel.updateSendConfig { it.copy(cooldownEveryCount = n) } },
                            modifier = Modifier.weight(1f)
                        )
                        NumericConfigField(
                            value = state.sendConfig.cooldownPauseSec,
                            min = 0,
                            max = 1800,
                            label = "Nghỉ giải lao (giây)",
                            onValueValid = { n -> viewModel.updateSendConfig { it.copy(cooldownPauseSec = n) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Delay & Anti-Spam Card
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
                    Text("Thời gian chờ giữa các tin (Giây)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isFixed = state.sendConfig.delayMode == DelayMode.FIXED
                        OutlinedButton(
                            onClick = { viewModel.updateSendConfig { it.copy(delayMode = DelayMode.FIXED) } },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (isFixed) SimFlowColors.Primary else SimFlowColors.Border)
                        ) { Text("Cố định", color = if (isFixed) SimFlowColors.Primary else SimFlowColors.TextSecondary) }

                        OutlinedButton(
                            onClick = { viewModel.updateSendConfig { it.copy(delayMode = DelayMode.RANDOM) } },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (!isFixed) SimFlowColors.Primary else SimFlowColors.Border)
                        ) { Text("Ngẫu nhiên", color = if (!isFixed) SimFlowColors.Primary else SimFlowColors.TextSecondary) }
                    }

                    if (state.sendConfig.delayMode == DelayMode.FIXED) {
                        NumericConfigField(
                            value = state.sendConfig.fixedDelaySec,
                            min = 1,
                            max = 600,
                            label = "Giãn cách cố định (giây)",
                            onValueValid = { sec -> viewModel.updateSendConfig { it.copy(fixedDelaySec = sec) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NumericConfigField(
                                value = state.sendConfig.minDelaySec,
                                min = 1,
                                max = 600,
                                label = "Tối thiểu (s)",
                                onValueValid = { sec -> viewModel.updateSendConfig { it.copy(minDelaySec = sec) } },
                                modifier = Modifier.weight(1f)
                            )
                            NumericConfigField(
                                value = state.sendConfig.maxDelaySec,
                                min = 1,
                                max = 600,
                                label = "Tối đa (s)",
                                onValueValid = { sec -> viewModel.updateSendConfig { it.copy(maxDelaySec = sec) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = SimFlowColors.Border)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tự nghỉ giữa các đợt (Auto-Batch)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Tự nghỉ ${state.sendConfig.autoBatchCooldownMinutes} phút sau mỗi ${state.sendConfig.autoBatchSize} tin",
                                fontSize = 11.sp,
                                color = SimFlowColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = state.sendConfig.enableAutoBatchCooldown,
                            onCheckedChange = { enabled ->
                                viewModel.updateSendConfig { it.copy(enableAutoBatchCooldown = enabled) }
                            }
                        )
                    }

                    if (state.sendConfig.enableAutoBatchCooldown) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.sendConfig.autoBatchSize.toString(),
                                onValueChange = { v ->
                                    val n = v.toIntOrNull() ?: 40
                                    viewModel.updateSendConfig { it.copy(autoBatchSize = n.coerceIn(5, 200)) }
                                },
                                label = { Text("Số tin / đợt") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.sendConfig.autoBatchCooldownMinutes.toString(),
                                onValueChange = { v ->
                                    val m = v.toIntOrNull() ?: 10
                                    viewModel.updateSendConfig { it.copy(autoBatchCooldownMinutes = m.coerceIn(1, 120)) }
                                },
                                label = { Text("Nghỉ (phút)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            VpGradientButton(
                text = "Bắt đầu gửi ${state.contacts.count { it.selected }} tin nhắn ngay",
                onClick = { viewModel.startSmsCampaign() },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showAiToneDialog) {
        var customTone by remember { mutableStateOf("") }
        val aiTones = remember {
            listOf(
                "Nhắc nhẹ lịch sự",
                "Nghiêm túc theo Nghị quyết 42",
                "Ngắn gọn dưới 160 ký tự",
                "Hỗ trợ gia hạn & miễn giảm lãi",
                "Cảnh báo chuyển hồ sơ xử lý",
                "Xác minh địa phương & liên hệ Zalo",
                "Nhắc hạn chót trong ngày",
                "Chúc Giáng Sinh & nhắc thanh toán nhẹ"
            )
        }
        AlertDialog(
            onDismissRequest = { showAiToneDialog = false },
            containerColor = SimFlowColors.Surface,
            title = { Text("AI · Tạo mẫu SMS mới", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Chọn phong cách để AI tự sáng tạo mẫu mới (giữ nguyên bbb, aaa, ccc, {ngay_mai}):",
                        fontSize = 12.sp,
                        color = SimFlowColors.TextSecondary
                    )
                    aiTones.forEach { tone ->
                        VpGradientButton(
                            text = tone,
                            onClick = {
                                showAiToneDialog = false
                                viewModel.generateAiSmsTemplate(tone)
                            }
                        )
                    }
                    OutlinedTextField(
                        value = customTone,
                        onValueChange = { customTone = it },
                        label = { Text("Hoặc tự nhập phong cách riêng...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (customTone.isNotBlank()) {
                        VpGradientButton(
                            text = "Tạo mẫu theo yêu cầu riêng",
                            onClick = {
                                val promptTone = customTone.trim()
                                showAiToneDialog = false
                                viewModel.generateAiSmsTemplate(promptTone)
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAiToneDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showTemplateEditor) {
        var tplName by remember(editingTemplate) { mutableStateOf(editingTemplate?.name ?: "") }
        var tplBody by remember(editingTemplate) { mutableStateOf(editingTemplate?.body ?: "") }
        var spamLock by remember(editingTemplate) { mutableStateOf(editingTemplate?.isLockedSpam ?: false) }

        AlertDialog(
            onDismissRequest = { showTemplateEditor = false },
            containerColor = SimFlowColors.Surface,
            title = { Text(if (editingTemplate == null) "Thêm mẫu SMS mới" else "Chỉnh sửa mẫu SMS", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        label = { Text("Tên mẫu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tplBody,
                        onValueChange = { tplBody = it },
                        label = { Text("Nội dung (dùng aaa, bbb, ccc)") },
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { tplBody += " aaa" }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("+ aaa (CCCD)", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { tplBody += " bbb" }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("+ bbb (Tên)", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { tplBody += " ccc" }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("+ ccc (SĐT)", fontSize = 11.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Khóa kiểm tra spam", fontSize = 13.sp)
                        Switch(checked = spamLock, onCheckedChange = { spamLock = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveTemplate(editingTemplate?.id, tplName, tplBody, spamLock)
                        showTemplateEditor = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SimFlowColors.Primary, contentColor = Color.White)
                ) { Text("Lưu mẫu") }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateEditor = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun NumericConfigField(
    value: Int,
    min: Int,
    max: Int,
    label: String,
    onValueValid: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val digits = input.filter { it.isDigit() }
            text = digits
            digits.toIntOrNull()?.let { parsed ->
                onValueValid(parsed.coerceIn(min, max))
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun StepRunCampaign(
    state: UiState,
    progress: CampaignProgress,
    viewModel: MainViewModel
) {
    val selected = state.contacts.filter { it.selected }
    val total = if (progress.totalCount > 0) progress.totalCount else selected.size
    val ratio = if (total > 0) progress.processedCount.toFloat() / total.toFloat() else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "campaignProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "orbitAngle"
    )
    val rippleScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "rippleScale"
    )
    val avgDelaySec = if (state.sendConfig.delayMode == DelayMode.FIXED) {
        state.sendConfig.fixedDelaySec
    } else {
        (state.sendConfig.minDelaySec + state.sendConfig.maxDelaySec) / 2
    }
    val remainingCount = (total - progress.processedCount).coerceAtLeast(0)
    val etaMin = ((remainingCount * avgDelaySec) / 60.0).let { kotlin.math.ceil(it).toInt() }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Large Square Telemetry Box (Privacy-Safe: No Customer Data or SMS Content Exposed)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(26.dp))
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
                FestiveCompletionBurst(
                    visible = total > 0 && progress.processedCount >= total && !progress.isRunning,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Status Header Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    color = when {
                                        progress.isPaused -> Color(0xFFFBBF24)
                                        progress.isRunning -> SimFlowColors.MintGlow.copy(alpha = pulseAlpha)
                                        else -> Color.White.copy(alpha = 0.55f)
                                    },
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = when {
                                progress.isPaused -> "ĐANG TẠM DỪNG"
                                progress.isRunning -> "ĐANG GỬI TIN"
                                else -> "SẴN SÀNG GỬI TIN"
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                    if (progress.countdownSec > 0) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "Chờ ${progress.countdownSec}s",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Giant Centered Colorful Orbital Sweep Gauge
                Box(
                    modifier = Modifier.size(186.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val isLive = progress.isRunning && !progress.isPaused
                    if (state.christmasMode) {
                        SpinningSnowGauge(
                            animatedRatio = animatedRatio,
                            orbitAngle = orbitAngle,
                            rippleScale = rippleScale,
                            isLive = isLive,
                            isPaused = progress.isPaused,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val sweepBrush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF34D399), // Mint
                                Color(0xFF00B14F), // VPBank Green
                                Color(0xFF38BDF8), // Cyan
                                Color(0xFFFBBF24), // Amber Gold
                                Color(0xFFFF4D5E), // Crimson Coral
                                Color(0xFF34D399)
                            )
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 13.dp.toPx()
                            val outerRadius = size.minDimension / 2f

                            // Breathing pulse rings
                            if (isLive) {
                                drawCircle(
                                    color = Color(0xFF34D399).copy(alpha = (1f - rippleScale) * 0.45f),
                                    radius = outerRadius * rippleScale
                                )
                            }

                            // Background track
                            drawArc(
                                color = Color.White.copy(alpha = 0.14f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            // Rotating colorful orbital halo + 2 glowing SIM dots (Green & Crimson)
                            rotate(degrees = orbitAngle) {
                                drawArc(
                                    brush = sweepBrush,
                                    startAngle = 0f,
                                    sweepAngle = if (isLive) 120f else 70f,
                                    useCenter = false,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                                    alpha = if (isLive) 0.90f else 0.45f
                                )
                                drawCircle(
                                    color = Color(0xFF34D399),
                                    radius = 5.dp.toPx(),
                                    center = Offset(size.width / 2f + outerRadius - 4.dp.toPx(), size.height / 2f)
                                )
                                drawCircle(
                                    color = Color(0xFFFF4D5E),
                                    radius = 5.dp.toPx(),
                                    center = Offset(size.width / 2f - outerRadius + 4.dp.toPx(), size.height / 2f)
                                )
                            }

                            // Main Sweep-Gradient Progress Arc
                            if (animatedRatio > 0f) {
                                drawArc(
                                    brush = if (progress.isPaused) {
                                        Brush.sweepGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFFBBF24)))
                                    } else {
                                        sweepBrush
                                    },
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedRatio,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(animatedRatio * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${progress.processedCount} / $total tin",
                            color = SimFlowColors.MintGlow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Safe Status Line (no PII)
                Text(
                    text = if (progress.isRunning) {
                        "Đang xử lý SIM ${progress.currentSimSlot} · Ẩn thông tin khách hàng để bảo mật"
                    } else {
                        "Chế độ bảo mật: Ẩn nội dung SMS & thông tin khách khi chạy"
                    },
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 11.sp
                )

                // 2x2 Balanced Metrics Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(progress.successCount.toString(), color = SimFlowColors.MintGlow, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 20.sp)
                                Text("Thành công", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(progress.failedCount.toString(), color = Color(0xFFFF8A93), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 20.sp)
                                Text("Thất bại", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${progress.sim1SentCount} / ${progress.sim2SentCount}", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                                Text("SIM 1 / SIM 2", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (remainingCount > 0) "~${etaMin}p" else "Xong",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 16.sp
                                )
                                Text("Ước tính còn ($remainingCount)", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Floating Mini-HUD Toggle + Bottom Controls
        val context = LocalContext.current
        val canOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        OutlinedButton(
            onClick = {
                if (!canOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    runCatching { context.startActivity(intent) }
                } else {
                    runCatching {
                        context.startService(Intent(context, com.simflow.sms.engine.FloatingHudService::class.java))
                    }
                    viewModel.showToast("Đã bật Bong bóng Mini nổi (kéo di chuyển trên mọi app)")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .heightIn(min = 42.dp),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, if (canOverlay) SimFlowColors.Primary else SimFlowColors.Amber)
        ) {
            Text(
                text = if (canOverlay) "Bật Bong bóng Mini nổi khi lướt app khác" else "Cấp quyền Bong bóng Mini nổi trên app khác",
                color = if (canOverlay) SimFlowColors.PrimaryDark else SimFlowColors.Amber,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (progress.isRunning) {
                Button(
                    onClick = { viewModel.pauseOrResumeCampaign() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SimFlowColors.Amber,
                        contentColor = Color.White
                    )
                ) {
                    Icon(if (progress.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (progress.isPaused) "Tiếp tục" else "Tạm dừng", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { viewModel.stopCampaign() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SimFlowColors.Rose,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Dừng hẳn", fontWeight = FontWeight.Bold)
                }
            } else {
                VpGradientButton(
                    text = "Bắt đầu gửi ${selected.size} tin nhắn",
                    onClick = { viewModel.startSmsCampaign() },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                )
            }
        }
    }
}
