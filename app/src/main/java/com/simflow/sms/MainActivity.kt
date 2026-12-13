package com.simflow.sms

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simflow.sms.ui.AppTab
import com.simflow.sms.ui.MainViewModel
import com.simflow.sms.ui.components.ChristmasStarAccent
import com.simflow.sms.ui.screens.HistoryDialerScreen
import com.simflow.sms.ui.screens.HomeScreen
import com.simflow.sms.ui.screens.SettingsScreen
import com.simflow.sms.ui.screens.SmsWorkflowScreen
import com.simflow.sms.ui.screens.ZaloScreen
import com.simflow.sms.ui.theme.SimFlowColors
import com.simflow.sms.ui.theme.SimFlowTheme
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SimFlowTheme {
                val vm: MainViewModel = viewModel()
                val uiState by vm.uiState.collectAsState()
                val progress by vm.campaignProgress.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    vm.refreshSims()
                    vm.refreshSyncedCount()
                }

                val requestRuntimePermissions = {
                    val perms = buildList {
                        add(Manifest.permission.SEND_SMS)
                        add(Manifest.permission.READ_SMS)
                        add(Manifest.permission.RECEIVE_SMS)
                        add(Manifest.permission.READ_PHONE_STATE)
                        add(Manifest.permission.READ_CONTACTS)
                        add(Manifest.permission.WRITE_CONTACTS)
                        add(Manifest.permission.CALL_PHONE)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            add(Manifest.permission.READ_PHONE_NUMBERS)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }.toTypedArray()
                    permissionLauncher.launch(perms)
                }

                val excelPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) vm.importExcelUri(uri)
                }

                val backupPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) vm.restoreBackupUri(uri)
                }

                val zaloExcelPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) vm.importZaloExcelUri(uri)
                }

                @SuppressLint("BatteryLife")
                fun requestIgnoreBatteryIfNeeded() {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                        if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:$packageName")
                            )
                            runCatching { startActivity(intent) }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    requestRuntimePermissions()
                    requestIgnoreBatteryIfNeeded()
                }

                var activeBannerMessage by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(uiState.toastMessage) {
                    uiState.toastMessage?.let { msg ->
                        activeBannerMessage = msg
                        vm.clearToast()
                    }
                }

                LaunchedEffect(activeBannerMessage) {
                    if (activeBannerMessage != null) {
                        delay(2800)
                        activeBannerMessage = null
                    }
                }

                fun shareFile(file: File, mime: String) {
                    val uri = FileProvider.getUriForFile(this@MainActivity, "${packageName}.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(intent, "Chia sẻ / Lưu tệp"))
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = SimFlowColors.Background,
                        bottomBar = {
                        NavigationBar(
                            containerColor = SimFlowColors.Surface,
                            contentColor = SimFlowColors.TextPrimary
                        ) {
                            AppTab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    AppTab.HOME -> Icons.Rounded.Home
                                    AppTab.SMS -> Icons.Rounded.Sms
                                    AppTab.ZALO -> Icons.AutoMirrored.Rounded.Send
                                    AppTab.HISTORY -> Icons.Rounded.History
                                    AppTab.SETTINGS -> Icons.Rounded.Settings
                                }
                                val isSelected = uiState.currentTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { vm.selectTab(tab) },
                                    icon = {
                                        Box {
                                            Icon(icon, contentDescription = tab.label)
                                            if (uiState.christmasMode && isSelected) {
                                                ChristmasStarAccent(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 6.dp, y = (-4).dp)
                                                )
                                            }
                                        }
                                    },
                                    label = { Text(tab.label, fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = if (uiState.christmasMode) Color(0xFFE60012) else SimFlowColors.Primary,
                                        selectedTextColor = if (uiState.christmasMode) Color(0xFFE60012) else SimFlowColors.Primary,
                                        indicatorColor = if (uiState.christmasMode) Color(0xFFFDE8EA) else SimFlowColors.PrimaryContainer,
                                        unselectedIconColor = SimFlowColors.TextSecondary,
                                        unselectedTextColor = SimFlowColors.TextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (uiState.currentTab) {
                            AppTab.HOME -> HomeScreen(
                                state = uiState,
                                viewModel = vm,
                                onPickExcel = {
                                    excelPicker.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                onExportExcel = {
                                    coroutineScope.launch {
                                        val file = vm.exportContactsXlsxFile()
                                        shareFile(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                                    }
                                },
                                onExportBackup = {
                                    coroutineScope.launch {
                                        val file = vm.exportBackupJsonFile()
                                        shareFile(file, "application/json")
                                    }
                                },
                                onRestoreBackup = {
                                    backupPicker.launch(arrayOf("application/json", "*/*"))
                                }
                            )

                            AppTab.SMS -> SmsWorkflowScreen(
                                state = uiState,
                                progress = progress,
                                viewModel = vm,
                                onPickExcel = {
                                    excelPicker.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "text/csv",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                }
                            )

                            AppTab.ZALO -> ZaloScreen(
                                state = uiState,
                                viewModel = vm,
                                onPickZaloExcel = {
                                    zaloExcelPicker.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "text/csv",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                onExportZaloExcel = {
                                    coroutineScope.launch {
                                        val file = vm.exportZaloXlsxFile()
                                        shareFile(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                                    }
                                }
                            )

                            AppTab.HISTORY -> HistoryDialerScreen(
                                state = uiState,
                                viewModel = vm,
                                onExportCallHistory = {
                                    coroutineScope.launch {
                                        val file = vm.exportCallHistoryXlsxFile()
                                        shareFile(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                                    }
                                }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                state = uiState,
                                viewModel = vm,
                                onRequestAllPermissions = requestRuntimePermissions
                            )
                        }
                    }
                    }

                    AnimatedVisibility(
                        visible = activeBannerMessage != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        val msg = activeBannerMessage.orEmpty()
                        val isAlert = msg.contains("lỗi", ignoreCase = true) ||
                            msg.contains("chưa", ignoreCase = true) ||
                            msg.contains("không", ignoreCase = true) ||
                            msg.contains("dừng", ignoreCase = true)
                        val containerBg = if (isAlert) SimFlowColors.Rose else SimFlowColors.PrimaryDark
                        val iconBg = if (isAlert) Color.White.copy(alpha = 0.2f) else SimFlowColors.MintGlow.copy(alpha = 0.2f)
                        val iconTint = if (isAlert) Color.White else SimFlowColors.MintGlow
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = containerBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(iconBg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Thông báo",
                                        tint = iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = msg,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Đóng",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { activeBannerMessage = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
