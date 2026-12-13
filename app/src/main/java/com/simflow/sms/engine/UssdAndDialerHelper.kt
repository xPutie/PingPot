package com.simflow.sms.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

object UssdAndDialerHelper {

    @SuppressLint("MissingPermission")
    fun runUssdCheck(
        context: Context,
        ussdCode: String,
        subscriptionId: Int,
        onResult: (String) -> Unit
    ) {
        val hasPhoneState = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val hasCallPhone = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPhoneState && hasCallPhone) {
            try {
                val baseTm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                val tm = if (subscriptionId > 0) baseTm.createForSubscriptionId(subscriptionId) else baseTm
                tm.sendUssdRequest(
                    ussdCode,
                    object : TelephonyManager.UssdResponseCallback() {
                        override fun onReceiveUssdResponse(telephonyManager: TelephonyManager, request: String, response: CharSequence) {
                            onResult(response.toString())
                        }

                        override fun onReceiveUssdResponseFailed(telephonyManager: TelephonyManager, request: String, failureCode: Int) {
                            onResult("Không nhận được phản hồi USSD (mã $failureCode). Đang mở trình quay số...")
                            openDialer(context, ussdCode)
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
                return
            } catch (_: Throwable) {
            }
        }
        openDialer(context, ussdCode)
        onResult("Đã mở trình quay số với mã $ussdCode")
    }

    fun sendCarrierSmsCheck(
        context: Context,
        targetNumber: String,
        keyword: String,
        subscriptionId: Int
    ): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return "Chưa cấp quyền SEND_SMS"
        }
        return try {
            val sms = if (subscriptionId > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)!!.createForSubscriptionId(subscriptionId)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                }
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            sms.sendTextMessage(targetNumber, null, keyword, null, null)
            "Đã gửi '$keyword' tới $targetNumber (kiểm tra hộp thư đến để xem phản hồi)"
        } catch (t: Throwable) {
            "Lỗi gửi kiểm tra gói: ${t.message}"
        }
    }

    fun placeCall(context: Context, phone: String) {
        val hasCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val action = if (hasCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(phone)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun openDialer(context: Context, code: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(code)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
