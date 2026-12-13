package com.simflow.sms.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.simflow.sms.R

val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold)
)

object SimFlowColors {
    val Background = Color(0xFFF5F7FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFF0F4F8)
    val Border = Color(0xFFE2E8F0)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)

    // VPBank Finance Brand Tokens (Navy -> Vivid Green + Crimson Red)
    val Primary = Color(0xFF00B14F)
    val PrimaryDark = Color(0xFF0F3E7A)
    val PrimaryMid = Color(0xFF008A5E)
    val MintGlow = Color(0xFF34D399)
    val PrimaryContainer = Color(0xFFE6F7EE)

    // SIM 1 = Vivid Green (#00B14F), SIM 2 = Crimson Red (#E60012)
    val Emerald = Color(0xFF00B14F)
    val EmeraldContainer = Color(0xFFE6F7EE)
    val Sky = Color(0xFFE60012)
    val SkyContainer = Color(0xFFFFF0F1)
    val Amber = Color(0xFFD97706)
    val AmberContainer = Color(0xFFFFFBEB)
    val Rose = Color(0xFFE60012)
    val RoseContainer = Color(0xFFFFF0F1)
    val Violet = Color(0xFF7C3AED)
}

private val SimFlowColorScheme = lightColorScheme(
    primary = SimFlowColors.Primary,
    onPrimary = Color.White,
    primaryContainer = SimFlowColors.PrimaryContainer,
    onPrimaryContainer = SimFlowColors.Primary,
    secondary = SimFlowColors.Sky,
    onSecondary = Color.White,
    secondaryContainer = SimFlowColors.SkyContainer,
    onSecondaryContainer = SimFlowColors.Sky,
    background = SimFlowColors.Background,
    onBackground = SimFlowColors.TextPrimary,
    surface = SimFlowColors.Surface,
    onSurface = SimFlowColors.TextPrimary,
    surfaceVariant = SimFlowColors.SurfaceElevated,
    onSurfaceVariant = SimFlowColors.TextSecondary,
    outline = SimFlowColors.Border,
    error = SimFlowColors.Rose,
    onError = Color.White
)

private val SimFlowTypography = Typography(
    headlineSmall = TextStyle(fontFamily = BeVietnamPro, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = SimFlowColors.TextPrimary),
    titleLarge = TextStyle(fontFamily = BeVietnamPro, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SimFlowColors.TextPrimary),
    titleMedium = TextStyle(fontFamily = BeVietnamPro, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = SimFlowColors.TextPrimary),
    bodyLarge = TextStyle(fontFamily = BeVietnamPro, fontSize = 15.sp, fontWeight = FontWeight.Normal, color = SimFlowColors.TextPrimary),
    bodyMedium = TextStyle(fontFamily = BeVietnamPro, fontSize = 14.sp, fontWeight = FontWeight.Normal, color = SimFlowColors.TextPrimary),
    bodySmall = TextStyle(fontFamily = BeVietnamPro, fontSize = 12.sp, fontWeight = FontWeight.Normal, color = SimFlowColors.TextSecondary),
    labelLarge = TextStyle(fontFamily = BeVietnamPro, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = BeVietnamPro, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = BeVietnamPro, fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun SimFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimFlowColorScheme,
        typography = SimFlowTypography,
        content = content
    )
}
