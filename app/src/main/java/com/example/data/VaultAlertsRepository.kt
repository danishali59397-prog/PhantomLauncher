package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM encrypted Vault Alerts inbox storing intercepted notifications.
 * Automatically FIFO-pruned to the latest 50 entries to stay tiny on 64GB devices.
 */
class VaultAlertsRepository(private val context: Context) {

    companion object {
        private const val MAX_ALERTS = 50
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "phantom_alerts_aes256_gcm_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }

    private val vaultDir: File by lazy {
        File(context.filesDir, "vault").apply { if (!exists()) mkdirs() }
    }

    private val alertsFile: File by lazy { File(vaultDir, "alerts_real.enc") }

    private val _alertsFlow = MutableStateFlow<List<VaultAlertEntry>>(emptyList())
    val alertsFlow: StateFlow<List<VaultAlertEntry>> = _alertsFlow.asStateFlow()

    suspend fun loadAlerts(): List<VaultAlertEntry> = withContext(Dispatchers.IO) {
        val list = readAlertsInternal()
        _alertsFlow.value = list
        list
    }

    suspend fun addAlert(
        packageName: String,
        appName: String,
        title: String,
        text: String,
    ) = withContext(Dispatchers.IO) {
        val current = readAlertsInternal().toMutableList()
        current.add(
            0,
            VaultAlertEntry(
                id = UUID.randomUUID().toString(),
                packageName = packageName,
                appName = appName.ifBlank { packageName },
                title = title.ifBlank { "New alert" },
                text = text.take(400),
                timestampMillis = System.currentTimeMillis(),
            ),
        )
        if (current.size > MAX_ALERTS) {
            current.subList(MAX_ALERTS, current.size).clear()
        }
        writeAlertsInternal(current)
        _alertsFlow.value = current
    }

    suspend fun clearAllAlerts() = withContext(Dispatchers.IO) {
        runCatching { alertsFile.delete() }
        _alertsFlow.value = emptyList()
    }

    private fun readAlertsInternal(): List<VaultAlertEntry> {
        if (!alertsFile.exists()) return emptyList()
        return runCatching {
            val raw = alertsFile.readBytes()
            if (raw.size <= GCM_IV_BYTES) return emptyList()
            val iv = raw.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = raw.copyOfRange(GCM_IV_BYTES, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val json = String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        VaultAlertEntry(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            packageName = obj.optString("pkg", ""),
                            appName = obj.optString("app", ""),
                            title = obj.optString("title", ""),
                            text = obj.optString("text", ""),
                            timestampMillis = obj.optLong("ts", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeAlertsInternal(items: List<VaultAlertEntry>) {
        runCatching {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("pkg", item.packageName)
                        put("app", item.appName)
                        put("title", item.title)
                        put("text", item.text)
                        put("ts", item.timestampMillis)
                    },
                )
            }
            val bytes = array.toString().toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(bytes)
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            alertsFile.writeBytes(combined)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }
}
