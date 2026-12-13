package com.simflow.sms.data

import android.content.Context
import com.simflow.sms.engine.VietnamCarrierDetector
import com.simflow.sms.model.AiApiKeyEntry
import com.simflow.sms.model.CallHistoryEntry
import com.simflow.sms.model.Carrier
import com.simflow.sms.model.ContactItem
import com.simflow.sms.model.ContactSendStatus
import com.simflow.sms.model.DelayMode
import com.simflow.sms.model.FailedBatch
import com.simflow.sms.model.SendConfig
import com.simflow.sms.model.SimRoutingMode
import com.simflow.sms.model.SmsLogEntry
import com.simflow.sms.model.SmsTemplate
import com.simflow.sms.model.UssdCheckConfig
import com.simflow.sms.model.ZaloContactItem
import com.simflow.sms.model.ZaloScanStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PersistedState(
    val fileName: String = "Chưa chọn file Excel",
    val contacts: List<ContactItem> = emptyList(),
    val templates: List<SmsTemplate> = defaultTemplates(),
    val selectedTemplateId: String = "tpl_nhacno_1",
    val sendConfig: SendConfig = SendConfig(),
    val failedBatches: List<FailedBatch> = emptyList(),
    val logs: List<SmsLogEntry> = emptyList(),
    val ussdConfigs: List<UssdCheckConfig> = defaultUssdConfigs(),
    val callHistory: List<CallHistoryEntry> = emptyList(),
    val zaloFileName: String = "Chưa chọn file Zalo",
    val zaloContacts: List<ZaloContactItem> = emptyList(),
    val zaloMessageTemplate: String = "Chao bbb (CCCD: aaa, SDT: ccc), vui long kiem tra thong bao thanh toan dung han.",
    val recentSentPhones: Map<String, Long> = emptyMap(),
    val geminiApiKey: String = "",
    val aiApiKeys: List<AiApiKeyEntry> = emptyList(),
    val voicebotEndpoint: String = "",
    val voicebotApiKey: String = "",
    val voicebotCampaignId: String = "",
    val voicebotScript: String = "Chao bbb, khoan vay cua quy khach tai SEasy da den han thanh toan truoc ngay {ngay_mai}. Vui long lien he Zalo 0346843857 de duoc ho tro.",
    val christmasMode: Boolean = true
) {
    companion object {
        fun defaultTemplates(): List<SmsTemplate> = listOf(
            SmsTemplate(
                id = "tpl_seasy_ten",
                name = "SEasy · Chỉ Tên",
                body = "Qua kiem tra va doi chieu xac minh tai dia phuong, ghi nhan Ong/Ba bbb van phat sinh thu nhap nhung khong thuc hien nghia vu thanh toan doi voi khoan vay qua han tai SEasy. Hien chung toi da hoan tat ho so de tien hanh xu ly theo Luat hoa Nghi Quyet 42, trong qua trinh xu ly neu co thac mac vui long lien he ve ZL: 0346843857 truoc ngay {ngay_mai} de duoc ho tro."
            ),
            SmsTemplate(
                id = "tpl_seasy_full",
                name = "SEasy · Full thông tin",
                body = "Qua kiem tra va doi chieu xac minh tai dia phuong, ghi nhan Ong/Ba bbb (CCCD: aaa, SDT: ccc) van phat sinh thu nhap nhung khong thuc hien nghia vu thanh toan doi voi khoan vay qua han tai SEasy. Hien chung toi da hoan tat ho so de tien hanh xu ly theo Luat hoa Nghi Quyet 42, trong qua trinh xu ly neu co thac mac vui long lien he ve ZL: 0346843857 truoc ngay {ngay_mai} de duoc ho tro."
            ),
            SmsTemplate(
                id = "tpl_nhacno_1",
                name = "Nhắc nợ kỳ hạn",
                body = "TB den bbb (CCCD: aaa, SDT: ccc): Khoan vay da den han thanh toan. Vui long thanh toan dung han de tranh phat sinh phi."
            ),
            SmsTemplate(
                id = "tpl_nhacno_2",
                name = "Thông báo quá hạn",
                body = "Kinh gui Ong/Ba bbb (CCCD: aaa), ho so cua Quy khach hien dang qua han thanh toan. Vui long lien he lai SDT nay hoac thanh toan ngay trong hom nay."
            ),
            SmsTemplate(
                id = "tpl_nhacno_3",
                name = "Đối chiếu hồ sơ",
                body = "Chao bbb (CCCD: aaa, SDT: ccc), chung toi da ghi nhan ho so can doi chieu. Vui long phan hoi som de duoc ho tro phuong an thanh toan."
            )
        )

        fun defaultUssdConfigs(): List<UssdCheckConfig> = listOf(
            UssdCheckConfig(id = "ussd_1", label = "Kiểm tra tài khoản (*101#)", code = "*101#", simSlot = 1, isUssd = true),
            UssdCheckConfig(id = "ussd_2", label = "Kiểm tra gói Viettel (KTTK → 191)", code = "KTTK", simSlot = 1, isUssd = false, targetNumber = "191"),
            UssdCheckConfig(id = "ussd_3", label = "Kiểm tra gói MobiFone (KT ALL → 999)", code = "KT ALL", simSlot = 2, isUssd = false, targetNumber = "999")
        )
    }
}

class AppRepository(context: Context) {

    private val stateFile = File(context.filesDir, "simflow_state.json")

    fun load(): PersistedState {
        if (!stateFile.exists()) return PersistedState()
        val loaded = try {
            fromJson(stateFile.readText(Charsets.UTF_8))
        } catch (_: Throwable) {
            PersistedState()
        }
        val existingIds = loaded.templates.map { it.id }.toSet()
        val missingDefaults = PersistedState.defaultTemplates().filter { it.id !in existingIds }
        val upgradedTemplates = (missingDefaults + loaded.templates).map { t ->
            if ((t.id == "tpl_seasy_ten" || t.id == "tpl_seasy_full") && t.body.contains("10/12/2026")) {
                t.copy(body = t.body.replace("10/12/2026", "{ngay_mai}"))
            } else t
        }
        return loaded.copy(templates = upgradedTemplates)
    }

    fun save(state: PersistedState) {
        try {
            stateFile.writeText(toJson(state), Charsets.UTF_8)
        } catch (_: Throwable) {
            // Keep app resilient if storage is temporarily tight
        }
    }

    fun exportBackupJson(state: PersistedState): String = toJson(state)

    fun importBackupJson(raw: String): PersistedState = fromJson(raw)

    fun nowTimestamp(): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
    }

    private fun toJson(state: PersistedState): String {
        val root = JSONObject()
        root.put("fileName", state.fileName)
        root.put("selectedTemplateId", state.selectedTemplateId)

        val contactsArr = JSONArray()
        state.contacts.forEach { c -> contactsArr.put(contactToJson(c)) }
        root.put("contacts", contactsArr)

        val tplArr = JSONArray()
        state.templates.forEach { t ->
            tplArr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("body", t.body)
                put("isLockedSpam", t.isLockedSpam)
            })
        }
        root.put("templates", tplArr)

        root.put("sendConfig", JSONObject().apply {
            put("delayMode", state.sendConfig.delayMode.name)
            put("fixedDelaySec", state.sendConfig.fixedDelaySec)
            put("minDelaySec", state.sendConfig.minDelaySec)
            put("maxDelaySec", state.sendConfig.maxDelaySec)
            put("stripDiacritics", state.sendConfig.stripDiacritics)
            put("simRoutingMode", state.sendConfig.simRoutingMode.name)
            put("batchRotateCount", state.sendConfig.batchRotateCount)
            put("sim1MaxPerRun", state.sendConfig.sim1MaxPerRun)
            put("sim2MaxPerRun", state.sendConfig.sim2MaxPerRun)
            put("cooldownEveryCount", state.sendConfig.cooldownEveryCount)
            put("cooldownPauseSec", state.sendConfig.cooldownPauseSec)
            put("enableAutoBatchCooldown", state.sendConfig.enableAutoBatchCooldown)
            put("autoBatchSize", state.sendConfig.autoBatchSize)
            put("autoBatchCooldownMinutes", state.sendConfig.autoBatchCooldownMinutes)
            put("autoStopEnabled", state.sendConfig.autoStopEnabled)
            put("autoStopMaxErrors", state.sendConfig.autoStopMaxErrors)
            put("screenOffSend", state.sendConfig.screenOffSend)
            put("vibrateOnComplete", state.sendConfig.vibrateOnComplete)
        })

        val fbArr = JSONArray()
        state.failedBatches.forEach { fb ->
            fbArr.put(JSONObject().apply {
                put("id", fb.id)
                put("timestamp", fb.timestamp)
                val itemsArr = JSONArray()
                fb.items.forEach { itemsArr.put(contactToJson(it)) }
                put("items", itemsArr)
            })
        }
        root.put("failedBatches", fbArr)

        val logArr = JSONArray()
        state.logs.take(500).forEach { l ->
            logArr.put(JSONObject().apply {
                put("id", l.id)
                put("timestamp", l.timestamp)
                put("name", l.name)
                put("phone", l.phone)
                put("simLabel", l.simLabel)
                put("messagePreview", l.messagePreview)
                put("status", l.status)
                put("detail", l.detail)
            })
        }
        root.put("logs", logArr)

        val ussdArr = JSONArray()
        state.ussdConfigs.forEach { u ->
            ussdArr.put(JSONObject().apply {
                put("id", u.id)
                put("label", u.label)
                put("code", u.code)
                put("simSlot", u.simSlot)
                put("isUssd", u.isUssd)
                put("targetNumber", u.targetNumber)
            })
        }
        root.put("ussdConfigs", ussdArr)

        val callArr = JSONArray()
        state.callHistory.take(300).forEach { ch ->
            callArr.put(JSONObject().apply {
                put("id", ch.id)
                put("timestamp", ch.timestamp)
                put("name", ch.name)
                put("phone", ch.phone)
                put("simSlot", ch.simSlot)
            })
        }
        root.put("callHistory", callArr)
        root.put("zaloFileName", state.zaloFileName)
        root.put("zaloMessageTemplate", state.zaloMessageTemplate)
        root.put("geminiApiKey", state.geminiApiKey)
        val aiArr = JSONArray()
        state.aiApiKeys.forEach { entry ->
            aiArr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("provider", entry.provider)
                    put("apiKey", entry.apiKey)
                }
            )
        }
        root.put("aiApiKeys", aiArr)
        root.put("voicebotEndpoint", state.voicebotEndpoint)
        root.put("voicebotApiKey", state.voicebotApiKey)
        root.put("voicebotCampaignId", state.voicebotCampaignId)
        root.put("voicebotScript", state.voicebotScript)
        root.put("christmasMode", state.christmasMode)

        val recentObj = JSONObject()
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        state.recentSentPhones.forEach { (phone, ts) ->
            if (ts >= cutoff) recentObj.put(phone, ts)
        }
        root.put("recentSentPhones", recentObj)

        val zaloArr = JSONArray()
        state.zaloContacts.forEach { z ->
            zaloArr.put(JSONObject().apply {
                put("id", z.id)
                put("name", z.name)
                put("phone", z.phone)
                put("selected", z.selected)
                put("zaloStatus", z.zaloStatus.name)
                put("note", z.note)
            })
        }
        root.put("zaloContacts", zaloArr)

        return root.toString(2)
    }

    private fun contactToJson(c: ContactItem): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("cccd", c.cccd)
        put("name", c.name)
        put("phone", c.phone)
        put("normalizedPhone", c.normalizedPhone)
        put("carrier", c.carrier.name)
        put("assignedSimSlot", c.assignedSimSlot)
        put("selected", c.selected)
        put("status", c.status.name)
        put("note", c.note)
        put("lastError", c.lastError)
        put("replyText", c.replyText)
        put("replyTimestamp", c.replyTimestamp)
    }

    private fun contactFromJson(obj: JSONObject): ContactItem {
        val phone = obj.optString("phone", "")
        val norm = obj.optString("normalizedPhone", VietnamCarrierDetector.normalizePhone(phone))
        val carrierName = obj.optString("carrier", "")
        val carrier = runCatching { Carrier.valueOf(carrierName) }
            .getOrElse { VietnamCarrierDetector.detectCarrier(norm) }
        val status = runCatching { ContactSendStatus.valueOf(obj.optString("status", "PENDING")) }
            .getOrDefault(ContactSendStatus.PENDING)
        return ContactItem(
            id = obj.optString("id"),
            cccd = obj.optString("cccd", ""),
            name = obj.optString("name", "Khách hàng"),
            phone = phone,
            normalizedPhone = norm,
            carrier = carrier,
            assignedSimSlot = obj.optInt("assignedSimSlot", 1).coerceIn(1, 2),
            selected = obj.optBoolean("selected", true),
            status = status,
            note = obj.optString("note", ""),
            lastError = obj.optString("lastError", ""),
            replyText = obj.optString("replyText", ""),
            replyTimestamp = obj.optString("replyTimestamp", "")
        )
    }

    private fun fromJson(raw: String): PersistedState {
        val root = JSONObject(raw)
        val contacts = mutableListOf<ContactItem>()
        val cArr = root.optJSONArray("contacts")
        if (cArr != null) {
            for (i in 0 until cArr.length()) contacts.add(contactFromJson(cArr.getJSONObject(i)))
        }

        val templates = mutableListOf<SmsTemplate>()
        val tArr = root.optJSONArray("templates")
        if (tArr != null) {
            for (i in 0 until tArr.length()) {
                val o = tArr.getJSONObject(i)
                templates.add(
                    SmsTemplate(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        body = o.optString("body"),
                        isLockedSpam = o.optBoolean("isLockedSpam", false)
                    )
                )
            }
        }

        val cfgObj = root.optJSONObject("sendConfig")
        val sendConfig = if (cfgObj != null) {
            SendConfig(
                delayMode = runCatching { DelayMode.valueOf(cfgObj.optString("delayMode", "RANDOM")) }.getOrDefault(DelayMode.RANDOM),
                fixedDelaySec = cfgObj.optInt("fixedDelaySec", 35),
                minDelaySec = cfgObj.optInt("minDelaySec", 25),
                maxDelaySec = cfgObj.optInt("maxDelaySec", 50),
                stripDiacritics = cfgObj.optBoolean("stripDiacritics", true),
                simRoutingMode = runCatching { SimRoutingMode.valueOf(cfgObj.optString("simRoutingMode", "ALTERNATE")) }.getOrDefault(SimRoutingMode.ALTERNATE),
                batchRotateCount = cfgObj.optInt("batchRotateCount", 5),
                sim1MaxPerRun = cfgObj.optInt("sim1MaxPerRun", 150),
                sim2MaxPerRun = cfgObj.optInt("sim2MaxPerRun", 150),
                cooldownEveryCount = cfgObj.optInt("cooldownEveryCount", 20),
                cooldownPauseSec = cfgObj.optInt("cooldownPauseSec", 90),
                enableAutoBatchCooldown = cfgObj.optBoolean("enableAutoBatchCooldown", false),
                autoBatchSize = cfgObj.optInt("autoBatchSize", 40),
                autoBatchCooldownMinutes = cfgObj.optInt("autoBatchCooldownMinutes", 10),
                autoStopEnabled = cfgObj.optBoolean("autoStopEnabled", true),
                autoStopMaxErrors = cfgObj.optInt("autoStopMaxErrors", 5),
                screenOffSend = cfgObj.optBoolean("screenOffSend", true),
                vibrateOnComplete = cfgObj.optBoolean("vibrateOnComplete", true)
            )
        } else SendConfig()

        val failedBatches = mutableListOf<FailedBatch>()
        val fbArr = root.optJSONArray("failedBatches")
        if (fbArr != null) {
            for (i in 0 until fbArr.length()) {
                val o = fbArr.getJSONObject(i)
                val items = mutableListOf<ContactItem>()
                val ia = o.optJSONArray("items")
                if (ia != null) {
                    for (j in 0 until ia.length()) items.add(contactFromJson(ia.getJSONObject(j)))
                }
                failedBatches.add(
                    FailedBatch(
                        id = o.optString("id"),
                        timestamp = o.optString("timestamp"),
                        items = items
                    )
                )
            }
        }

        val logs = mutableListOf<SmsLogEntry>()
        val lArr = root.optJSONArray("logs")
        if (lArr != null) {
            for (i in 0 until lArr.length()) {
                val o = lArr.getJSONObject(i)
                logs.add(
                    SmsLogEntry(
                        id = o.optString("id"),
                        timestamp = o.optString("timestamp"),
                        name = o.optString("name"),
                        phone = o.optString("phone"),
                        simLabel = o.optString("simLabel"),
                        messagePreview = o.optString("messagePreview"),
                        status = o.optString("status"),
                        detail = o.optString("detail")
                    )
                )
            }
        }

        val ussdConfigs = mutableListOf<UssdCheckConfig>()
        val uArr = root.optJSONArray("ussdConfigs")
        if (uArr != null) {
            for (i in 0 until uArr.length()) {
                val o = uArr.getJSONObject(i)
                ussdConfigs.add(
                    UssdCheckConfig(
                        id = o.optString("id"),
                        label = o.optString("label"),
                        code = o.optString("code"),
                        simSlot = o.optInt("simSlot", 1),
                        isUssd = o.optBoolean("isUssd", true),
                        targetNumber = o.optString("targetNumber", "")
                    )
                )
            }
        }

        val callHistory = mutableListOf<CallHistoryEntry>()
        val chArr = root.optJSONArray("callHistory")
        if (chArr != null) {
            for (i in 0 until chArr.length()) {
                val o = chArr.getJSONObject(i)
                callHistory.add(
                    CallHistoryEntry(
                        id = o.optString("id"),
                        timestamp = o.optString("timestamp"),
                        name = o.optString("name"),
                        phone = o.optString("phone"),
                        simSlot = o.optInt("simSlot", 1)
                    )
                )
            }
        }

        val zaloContacts = mutableListOf<ZaloContactItem>()
        val zArr = root.optJSONArray("zaloContacts")
        if (zArr != null) {
            for (i in 0 until zArr.length()) {
                val o = zArr.getJSONObject(i)
                val st = runCatching { ZaloScanStatus.valueOf(o.optString("zaloStatus", "UNSCANNED")) }.getOrDefault(ZaloScanStatus.UNSCANNED)
                zaloContacts.add(
                    ZaloContactItem(
                        id = o.optString("id"),
                        name = o.optString("name", "Khách hàng"),
                        phone = o.optString("phone", ""),
                        selected = o.optBoolean("selected", true),
                        zaloStatus = st,
                        note = o.optString("note", "")
                    )
                )
            }
        }

        val recentMap = mutableMapOf<String, Long>()
        root.optJSONObject("recentSentPhones")?.let { rObj ->
            val keys = rObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                recentMap[k] = rObj.optLong(k, 0L)
            }
        }

        val legacyGemini = root.optString("geminiApiKey", "")
        val aiKeys = mutableListOf<AiApiKeyEntry>()
        root.optJSONArray("aiApiKeys")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("apiKey", "").trim()
                if (key.isNotBlank()) {
                    aiKeys.add(
                        AiApiKeyEntry(
                            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            provider = o.optString("provider", "Gemini"),
                            apiKey = key
                        )
                    )
                }
            }
        }
        if (aiKeys.isEmpty() && legacyGemini.isNotBlank()) {
            aiKeys.add(AiApiKeyEntry(provider = "Gemini", apiKey = legacyGemini))
        }

        return PersistedState(
            fileName = root.optString("fileName", "Chưa chọn file Excel"),
            contacts = contacts,
            templates = templates.ifEmpty { PersistedState.defaultTemplates() },
            selectedTemplateId = root.optString("selectedTemplateId", "tpl_cskh"),
            sendConfig = sendConfig,
            failedBatches = failedBatches,
            logs = logs,
            ussdConfigs = ussdConfigs.ifEmpty { PersistedState.defaultUssdConfigs() },
            callHistory = callHistory,
            zaloFileName = root.optString("zaloFileName", "Chưa chọn file Zalo"),
            zaloContacts = zaloContacts,
            zaloMessageTemplate = root.optString("zaloMessageTemplate", "Chao {ten}, ben minh gui thong tin ho tro qua Zalo cho ban nhe!"),
            recentSentPhones = recentMap,
            geminiApiKey = legacyGemini,
            aiApiKeys = aiKeys,
            voicebotEndpoint = root.optString("voicebotEndpoint", ""),
            voicebotApiKey = root.optString("voicebotApiKey", ""),
            voicebotCampaignId = root.optString("voicebotCampaignId", ""),
            voicebotScript = root.optString(
                "voicebotScript",
                "Chao bbb, khoan vay cua quy khach tai SEasy da den han thanh toan truoc ngay {ngay_mai}. Vui long lien he Zalo 0346843857 de duoc ho tro."
            ),
            christmasMode = root.optBoolean("christmasMode", true)
        )
    }
}
