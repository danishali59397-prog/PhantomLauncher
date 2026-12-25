package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
 * Dual-PIN aware Secret Notes Vault.
 * - Real notes are encrypted on disk with AES-256-GCM backed by an Android Keystore key.
 * - Decoy notes live separately in a lightweight harmless JSON file with pre-seeded everyday notes.
 * All crypto and disk I/O run strictly on Dispatchers.IO.
 */
class NotesVaultRepository(private val context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "phantom_notes_aes256_gcm_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128

        fun encodeNotesJson(notes: List<VaultNote>): String {
            val array = JSONArray()
            notes.forEach { note ->
                array.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("title", note.title)
                        put("content", note.content)
                        put("updated", note.updatedAtMillis)
                    },
                )
            }
            return array.toString()
        }

        fun decodeNotesJson(json: String): List<VaultNote> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            VaultNote(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                title = obj.optString("title", "Untitled"),
                                content = obj.optString("content", ""),
                                updatedAtMillis = obj.optLong("updated", 0L),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        @Suppress("unused")
        fun encodeBase64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private val vaultDir: File by lazy {
        File(context.filesDir, "vault").apply { if (!exists()) mkdirs() }
    }

    private val realNotesFile: File by lazy { File(vaultDir, "notes_real.enc") }
    private val decoyNotesFile: File by lazy { File(vaultDir, "notes_decoy.json") }

    private val _realNotesFlow = MutableStateFlow<List<VaultNote>>(emptyList())
    val realNotesFlow: StateFlow<List<VaultNote>> = _realNotesFlow.asStateFlow()

    private val _decoyNotesFlow = MutableStateFlow<List<VaultNote>>(emptyList())
    val decoyNotesFlow: StateFlow<List<VaultNote>> = _decoyNotesFlow.asStateFlow()

    suspend fun loadRealNotes(): List<VaultNote> = withContext(Dispatchers.IO) {
        val notes = readRealNotesInternal()
        _realNotesFlow.value = notes
        notes
    }

    suspend fun loadDecoyNotes(): List<VaultNote> = withContext(Dispatchers.IO) {
        val notes = readDecoyNotesInternal()
        _decoyNotesFlow.value = notes
        notes
    }

    suspend fun saveRealNote(existingId: String?, title: String, content: String) =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim().ifEmpty { "Untitled" }
            val current = readRealNotesInternal().toMutableList()
            val now = System.currentTimeMillis()
            if (existingId != null) {
                val idx = current.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    current[idx] = current[idx].copy(
                        title = cleanTitle,
                        content = content,
                        updatedAtMillis = now,
                    )
                } else {
                    current.add(0, VaultNote(UUID.randomUUID().toString(), cleanTitle, content, now))
                }
            } else {
                current.add(0, VaultNote(UUID.randomUUID().toString(), cleanTitle, content, now))
            }
            writeRealNotesInternal(current)
            _realNotesFlow.value = current
        }

    suspend fun deleteRealNote(id: String) = withContext(Dispatchers.IO) {
        val next = readRealNotesInternal().filterNot { it.id == id }
        writeRealNotesInternal(next)
        _realNotesFlow.value = next
    }

    suspend fun saveDecoyNote(existingId: String?, title: String, content: String) =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim().ifEmpty { "Note" }
            val current = readDecoyNotesInternal().toMutableList()
            val now = System.currentTimeMillis()
            if (existingId != null) {
                val idx = current.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    current[idx] = current[idx].copy(
                        title = cleanTitle,
                        content = content,
                        updatedAtMillis = now,
                    )
                } else {
                    current.add(0, VaultNote(UUID.randomUUID().toString(), cleanTitle, content, now))
                }
            } else {
                current.add(0, VaultNote(UUID.randomUUID().toString(), cleanTitle, content, now))
            }
            writeDecoyNotesInternal(current)
            _decoyNotesFlow.value = current
        }

    suspend fun deleteDecoyNote(id: String) = withContext(Dispatchers.IO) {
        val next = readDecoyNotesInternal().filterNot { it.id == id }
        writeDecoyNotesInternal(next)
        _decoyNotesFlow.value = next
    }

    suspend fun replaceAllNotesFromBackup(realNotes: List<VaultNote>, decoyNotes: List<VaultNote>) =
        withContext(Dispatchers.IO) {
            writeRealNotesInternal(realNotes)
            _realNotesFlow.value = realNotes
            writeDecoyNotesInternal(decoyNotes)
            _decoyNotesFlow.value = decoyNotes
        }

    private fun readRealNotesInternal(): List<VaultNote> {
        if (!realNotesFile.exists()) return emptyList()
        return runCatching {
            val raw = realNotesFile.readBytes()
            if (raw.size <= GCM_IV_BYTES) return emptyList()
            val iv = raw.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = raw.copyOfRange(GCM_IV_BYTES, raw.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            decodeNotesJson(plaintext)
        }.getOrDefault(emptyList())
    }

    private fun writeRealNotesInternal(notes: List<VaultNote>) {
        runCatching {
            val jsonBytes = encodeNotesJson(notes).toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(jsonBytes)
            val output = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, output, 0, iv.size)
            System.arraycopy(ciphertext, 0, output, iv.size, ciphertext.size)
            realNotesFile.writeBytes(output)
        }
    }

    private fun readDecoyNotesInternal(): List<VaultNote> {
        if (!decoyNotesFile.exists()) {
            val seeded = defaultDecoyNotes()
            writeDecoyNotesInternal(seeded)
            return seeded
        }
        return runCatching {
            decodeNotesJson(decoyNotesFile.readText(Charsets.UTF_8))
        }.getOrDefault(defaultDecoyNotes())
    }

    private fun writeDecoyNotesInternal(notes: List<VaultNote>) {
        runCatching {
            decoyNotesFile.writeText(encodeNotesJson(notes), Charsets.UTF_8)
        }
    }

    private fun defaultDecoyNotes(): List<VaultNote> {
        val now = System.currentTimeMillis()
        return listOf(
            VaultNote(
                id = "decoy_groceries",
                title = "Groceries",
                content = "• Milk & eggs\n• Whole wheat bread\n• Tomatoes, onions, apples\n• Dish soap",
                updatedAtMillis = now - 3_600_000L,
            ),
            VaultNote(
                id = "decoy_reminders",
                title = "Weekend Reminders",
                content = "• Pick up laundry\n• Call electrician about porch light\n• Water balcony plants",
                updatedAtMillis = now - 86_400_000L,
            ),
        )
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

}
