package com.simflow.sms.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simflow.sms.model.Carrier
import com.simflow.sms.model.ContactSendStatus
import com.simflow.sms.ui.theme.BeVietnamPro
import com.simflow.sms.ui.theme.SimFlowColors

@Composable
fun CarrierBadge(carrier: Carrier) {
    val (bg, fg) = when (carrier) {
        Carrier.VIETTEL -> SimFlowColors.EmeraldContainer to SimFlowColors.Emerald
        Carrier.VINAPHONE -> SimFlowColors.SkyContainer to SimFlowColors.Sky
        Carrier.MOBIFONE -> SimFlowColors.AmberContainer to SimFlowColors.Amber
        Carrier.VIETNAMOBILE -> SimFlowColors.RoseContainer to SimFlowColors.Rose
        Carrier.OTHER -> Color(0xFFF1F5F9) to SimFlowColors.TextSecondary
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.30f))
    ) {
        Text(
            text = carrier.displayName,
            color = fg,
            fontFamily = BeVietnamPro,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusPill(status: ContactSendStatus) {
    val (bg, fg) = when (status) {
        ContactSendStatus.SENT, ContactSendStatus.DELIVERED -> SimFlowColors.EmeraldContainer to SimFlowColors.Emerald
        ContactSendStatus.FAILED -> SimFlowColors.RoseContainer to SimFlowColors.Rose
        ContactSendStatus.QUEUED, ContactSendStatus.SENDING -> SimFlowColors.AmberContainer to SimFlowColors.Amber
        ContactSendStatus.PENDING -> Color(0xFFF1F5F9) to SimFlowColors.TextSecondary
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Text(
            text = status.label,
            color = fg,
            fontFamily = BeVietnamPro,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color = SimFlowColors.Primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SimFlowColors.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SimFlowColors.Border),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = SimFlowColors.TextSecondary,
                fontFamily = BeVietnamPro,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                color = accent,
                fontFamily = BeVietnamPro,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = SimFlowColors.TextSecondary,
                fontFamily = BeVietnamPro,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SimStatusChip(
    slotNumber: Int,
    carrierName: String,
    phoneNumber: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (slotNumber == 1) SimFlowColors.Emerald else SimFlowColors.Sky
    val bg = if (slotNumber == 1) SimFlowColors.EmeraldContainer else SimFlowColors.SkyContainer
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SIM $slotNumber · $carrierName",
                    color = accent,
                    fontFamily = BeVietnamPro,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (active) SimFlowColors.Emerald else SimFlowColors.TextSecondary, CircleShape)
                )
            }
            Text(
                text = if (phoneNumber.startsWith("0") || phoneNumber.startsWith("+")) {
                    "$phoneNumber · Sẵn sàng"
                } else {
                    phoneNumber
                },
                color = if (active) SimFlowColors.TextPrimary else SimFlowColors.TextSecondary,
                fontFamily = BeVietnamPro,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VpGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(SimFlowColors.PrimaryDark, SimFlowColors.Primary)
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                color = Color.White,
                fontFamily = BeVietnamPro,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
