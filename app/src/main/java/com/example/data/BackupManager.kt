package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local encrypted `.phantom` backup/restore engine using zero-permission SAF URIs.
 * Uses PBKDF2WithHmacSHA256 (120,000 iterations) + AES-256-GCM with random salt & IV.
 */
object BackupManager {

    private val MAGIC_HEADER = "PHANTOM2".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024 // 10MB safety cap

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
        passphrase: String,
        prefsRepo: PreferencesRepository,
        notesRepo: NotesVaultRepository,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
            val stored = prefsRepo.getSnapshot()
            val realNotes = notesRepo.loadRealNotes()
            val decoyNotes = notesRepo.loadDecoyNotes()

            val payload = JSONObject().apply {
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("hidden", JSONArray(stored.hiddenPackages.toList()))
                put("locked", JSONArray(stored.lockedPackages.toList()))
                put("guest", JSONArray(stored.guestShieldPackages.toList()))
                put("dock", JSONArray(stored.dockPackages))
                put("favorites", JSONArray(stored.favoritePackages))
                put("secretCode", stored.secretCode)
                put("fakeCrashMode", stored.fakeCrashMode)
                put("panicShakeEnabled", stored.panicShakeEnabled)
                put("panicExitAppFirst", stored.panicExitAppFirst)
                put("panicSensitivity", stored.panicSensitivity.key)
                put("intruderTrapEnabled", stored.intruderTrapEnabled)
                put("biometricEnabled", stored.biometricEnabled)
                put("doubleTapToLock", stored.doubleTapToLockEnabled)
                put("swipeLeftAction", stored.swipeLeftAction.key)
                put("swipeLeftApp", stored.swipeLeftAppPackage ?: "")
                put("swipeRightAction", stored.swipeRightAction.key)
                put("swipeRightApp", stored.swipeRightAppPackage ?: "")
                put("showFrequentRow", stored.showFrequentRow)
                put("gridColumns", stored.gridColumns)
                put("iconShape", stored.iconShape.key)
                put("iconSize", stored.iconSize.key)
                put("hideHomeLabels", stored.hideHomeLabels)
                put("relockTimer", stored.relockTimer.key)

                val overridesObj = JSONObject()
                stored.customOverrides.forEach { (pkg, ov) ->
                    overridesObj.put(
                        pkg,
                        JSONObject().apply {
                            ov.customName?.let { put("name", it) }
                            ov.disguiseIconKey?.let { put("disguise", it) }
                        },
                    )
                }
                put("overrides", overridesObj)
                put("realNotes", JSONArray(NotesVaultRepository.encodeNotesJson(realNotes)))
                put("decoyNotes", JSONArray(NotesVaultRepository.encodeNotesJson(decoyNotes)))
            }

            val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
            val key = deriveKey(passphrase, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            val ciphertext = cipher.doFinal(payload.toString().toByteArray(Charsets.UTF_8))

            val output = ByteArrayOutputStream(MAGIC_HEADER.size + SALT_BYTES + IV_BYTES + ciphertext.size).apply {
                write(MAGIC_HEADER)
                write(salt)
                write(iv)
                write(ciphertext)
            }.toByteArray()

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(output)
                stream.flush()
            } ?: error("Could not open backup destination")
        }
    }

    suspend fun importBackup(
        context: Context,
        uri: Uri,
        passphrase: String,
        prefsRepo: PreferencesRepository,
        notesRepo: NotesVaultRepository,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 4) { "Enter your backup passphrase" }
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_BACKUP_SIZE_BYTES) error("Backup file exceeds maximum size")
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: error("Could not read backup file")

            val minSize = MAGIC_HEADER.size + SALT_BYTES + IV_BYTES + 16
            require(bytes.size >= minSize) { "Invalid .phantom backup file" }
            val header = bytes.copyOfRange(0, MAGIC_HEADER.size)
            require(header.contentEquals(MAGIC_HEADER)) { "Unrecognized backup format" }

            val saltStart = MAGIC_HEADER.size
            val ivStart = saltStart + SALT_BYTES
            val dataStart = ivStart + IV_BYTES

            val salt = bytes.copyOfRange(saltStart, ivStart)
            val iv = bytes.copyOfRange(ivStart, dataStart)
            val ciphertext = bytes.copyOfRange(dataStart, bytes.size)

            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            val plaintext = runCatching {
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            }.getOrElse {
                error("Incorrect passphrase or corrupted backup file")
            }

            val root = JSONObject(plaintext)

            val overrides = mutableMapOf<String, CustomAppOverride>()
            root.optJSONObject("overrides")?.let { ovObj ->
                val keys = ovObj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val item = ovObj.optJSONObject(pkg) ?: continue
                    overrides[pkg] = CustomAppOverride(
                        customName = item.optString("name").takeIf { it.isNotBlank() },
                        disguiseIconKey = item.optString("disguise").takeIf { it.isNotBlank() },
                        customIconPath = null,
                    )
                }
            }

            prefsRepo.restoreFromBackup(
                hidden = jsonArrayToSet(root.optJSONArray("hidden")),
                locked = jsonArrayToSet(root.optJSONArray("locked")),
                guest = jsonArrayToSet(root.optJSONArray("guest")),
                dock = jsonArrayToList(root.optJSONArray("dock")),
                favorites = jsonArrayToList(root.optJSONArray("favorites")),
                overrides = overrides,
                secretCode = root.optString("secretCode", "#786#"),
                fakeCrashMode = root.optBoolean("fakeCrashMode", false),
                panicShakeEnabled = root.optBoolean("panicShakeEnabled", false),
                panicExitAppFirst = root.optBoolean("panicExitAppFirst", true),
                panicSensitivity = PanicSensitivity.fromKey(root.optString("panicSensitivity")),
                intruderTrapEnabled = root.optBoolean("intruderTrapEnabled", true),
                biometricEnabled = root.optBoolean("biometricEnabled", true),
                doubleTapToLock = root.optBoolean("doubleTapToLock", true),
                swipeLeftAction = GestureAction.fromKey(root.optString("swipeLeftAction")),
                swipeLeftApp = root.optString("swipeLeftApp").takeIf { it.isNotBlank() },
                swipeRightAction = GestureAction.fromKey(root.optString("swipeRightAction")),
                swipeRightApp = root.optString("swipeRightApp").takeIf { it.isNotBlank() },
                showFrequentRow = root.optBoolean("showFrequentRow", true),
                gridColumns = root.optInt("gridColumns", 4).coerceIn(4, 5),
                iconShape = IconShapeOption.fromKey(root.optString("iconShape")),
                iconSize = IconSizeOption.fromKey(root.optString("iconSize")),
                hideHomeLabels = root.optBoolean("hideHomeLabels", false),
                relockTimer = RelockTimer.fromKey(root.optString("relockTimer")),
            )

            val realNotes = root.optJSONArray("realNotes")?.let {
                NotesVaultRepository.decodeNotesJson(it.toString())
            } ?: emptyList()
            val decoyNotes = root.optJSONArray("decoyNotes")?.let {
                NotesVaultRepository.decodeNotesJson(it.toString())
            } ?: emptyList()
            notesRepo.replaceAllNotesFromBackup(realNotes, decoyNotes)
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun jsonArrayToList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return List(array.length()) { idx -> array.optString(idx) }.filter { it.isNotBlank() }
    }

    private fun jsonArrayToSet(array: JSONArray?): Set<String> = jsonArrayToList(array).toSet()
}
