package com.simflow.sms.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.simflow.sms.MainActivity
import com.simflow.sms.R

object AppNotificationHelper {
    private const val ALERT_CHANNEL_ID = "putie_alerts_channel"
    private const val CAMPAIGN_DONE_ID = 3001
    private const val REPLY_BASE_ID = 3100

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(ALERT_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    ALERT_CHANNEL_ID,
                    "Thông báo Putie Debt",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo hoàn tất đợt gửi SMS và tin nhắn phản hồi từ khách hàng"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return true
    }

    private fun mainPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notifyCampaignComplete(context: Context, successCount: Int, failedCount: Int) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val total = successCount + failedCount
        val body = if (failedCount > 0) {
            "Thành công $successCount/$total tin · $failedCount số lỗi. Chạm để xem & gửi lại."
        } else {
            "Đã gửi thành công $successCount/$total tin nhắn. Chạm để xem báo cáo."
        }
        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.putie_logo)
            .setContentTitle("Putie Debt · Hoàn tất đợt gửi SMS")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, CAMPAIGN_DONE_ID))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(CAMPAIGN_DONE_ID, notification)
        }
    }

    fun notifyCustomerReply(context: Context, customerName: String, phone: String, replyBody: String) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val notifId = REPLY_BASE_ID + (phone.hashCode() and 0xFF)
        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.putie_logo)
            .setContentTitle("Khách $customerName vừa rep SMS")
            .setContentText("$phone: $replyBody")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$phone:\n$replyBody"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, notifId))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun notifySimPausedAlert(context: Context, simSlot: Int, reason: String) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val notifId = 3200 + simSlot
        val body = "SIM $simSlot lỗi liên tiếp ($reason) — Có thể hết gói S5 / hết tiền. Đã TẠM DỪNG để tránh gửi lỗi hàng loạt."
        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.putie_logo)
            .setContentTitle("Cảnh báo SIM $simSlot · Đã tạm dừng gửi")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, notifId))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}
