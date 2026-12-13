package com.simflow.sms.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.simflow.sms.model.SimSlotInfo

object SimScanner {

    @SuppressLint("MissingPermission")
    fun scanActiveSims(context: Context): List<SimSlotInfo> {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val hasPhoneNumbers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_NUMBERS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (!hasPhoneState && !hasPhoneNumbers) {
            return emptyList()
        }

        val manager: SubscriptionManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SubscriptionManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SubscriptionManager.from(context)
            }
        } else {
            null
        }

        val infoList: List<SubscriptionInfo> = try {
            manager?.activeSubscriptionInfoList ?: emptyList()
        } catch (t: Throwable) {
            Log.e("SimScanner", "activeSubscriptionInfoList failed", t)
            emptyList()
        }

        Log.d(
            "SimScanner",
            "activeSubscriptionInfoList size=${infoList.size}: " +
                infoList.joinToString { "sub=${it.subscriptionId},slot=${it.simSlotIndex},carrier=${it.carrierName},disp=${it.displayName}" }
        )

        val merged = LinkedHashMap<Int, SubscriptionInfo>()
        infoList.filter { it.simSlotIndex >= 0 }.forEach { info ->
            merged.putIfAbsent(info.simSlotIndex, info)
        }

        if (manager != null) {
            val maxSlots = try {
                maxOf(manager.activeSubscriptionInfoCountMax, 2)
            } catch (_: Throwable) {
                2
            }
            for (slot in 0 until maxSlots) {
                if (!merged.containsKey(slot)) {
                    try {
                        val slotInfo = manager.getActiveSubscriptionInfoForSimSlotIndex(slot)
                        Log.d(
                            "SimScanner",
                            "getActiveSubscriptionInfoForSimSlotIndex($slot) -> ${slotInfo?.let { "sub=${it.subscriptionId},carrier=${it.carrierName}" } ?: "null"}"
                        )
                        if (slotInfo != null) {
                            merged[slot] = slotInfo
                        }
                    } catch (t: Throwable) {
                        Log.e("SimScanner", "getActiveSubscriptionInfoForSimSlotIndex($slot) failed", t)
                    }
                }
            }
        }

        return merged.values
            .sortedBy { it.simSlotIndex }
            .map { info ->
                val carrierStr = info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                    ?: info.displayName?.toString()?.takeIf { it.isNotBlank() }
                    ?: "SIM ${info.simSlotIndex + 1}"

                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                val rawNumber = try {
                    val fromSub = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && manager != null) {
                        manager.getPhoneNumber(info.subscriptionId)
                    } else {
                        @Suppress("DEPRECATION")
                        info.number.orEmpty()
                    }
                    val fromTm = if (fromSub.isBlank() && tm != null) {
                        @Suppress("DEPRECATION")
                        tm.createForSubscriptionId(info.subscriptionId).line1Number.orEmpty()
                    } else {
                        ""
                    }
                    (fromSub.ifBlank { fromTm }).trim().let { num ->
                        if (num.startsWith("+84")) "0" + num.removePrefix("+84") else num
                    }
                } catch (_: SecurityException) {
                    ""
                } catch (_: Throwable) {
                    ""
                }
                Log.d("SimScanner", "slot=${info.simSlotIndex} sub=${info.subscriptionId} carrier=$carrierStr number='$rawNumber'")

                SimSlotInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex.coerceAtLeast(0),
                    displayName = info.displayName?.toString() ?: "SIM ${info.simSlotIndex + 1}",
                    carrierName = carrierStr,
                    phoneNumber = rawNumber.ifBlank { "Đã kết nối · Sẵn sàng" },
                    detectedCarrier = VietnamCarrierDetector.detectCarrierFromName(carrierStr)
                )
            }
    }
}
