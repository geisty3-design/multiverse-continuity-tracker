package com.multiverse.continuity.data.repository

import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class MasterVaultPayload(
    val schemaVersion: Int = 9,
    val appVersionName: String = "9.0.0",
    val exportedAtEpochMs: Long,
    val activeProfileId: String = "default",
    val activeProfileName: String = "Primary Canon",
    val activeProfileBadge: String = "616",
    val activeWatchStates: List<UserWatchStateEntity>,
    val allViewerProfiles: List<ViewerProfileEntity> = emptyList(),
    val customWatchlists: List<CustomWatchlistEntity> = emptyList(),
    val savedWatcherThreads: List<SavedWatcherThreadEntity> = emptyList(),
    val ticketStubMemoriesJson: String = "",
    val eloRankingsJson: String = "",
    val tierOverridesJson: String = "",
    val fourPillarRatingsJson: String = "",
    val selectedAlternateCutsJson: String = "",
    val disabledMultiverseBranchesCsv: String = "",
    val readComicIssuesJson: String = "",
    val reviewJournalEntriesJson: String = "",
    val bookmarkedMomentsJson: String = "",
    val watchedCommentaryIdsCsv: String = "",
    val customChronologyPacksJson: String = "",
    val activeChronologyCutPackId: String = "",
    val spottedCreatorCameoIdsCsv: String = "",
    val completedQuizIdsCsv: String = "",
    val bestAllTimeQuizStreak: Int = 0
)

@Serializable
data class MasterVaultEnvelope(
    val magic: String = MAGIC_HEADER,
    val isEncrypted: Boolean,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int = PBKDF2_ITERATIONS,
    val cipher: String = "AES/GCM/NoPadding",
    val saltB64: String = "",
    val ivB64: String = "",
    val payloadB64: String,
    val exportedAtEpochMs: Long,
    val profileCount: Int = 1,
    val watchedEntryCount: Int = 0
) {
    companion object {
        const val MAGIC_HEADER = "MCTVAULT1"
        const val PBKDF2_ITERATIONS = 120_000
    }
}

data class MasterVaultRestoreSummary(
    val wasEncrypted: Boolean,
    val restoredProfilesCount: Int,
    val activeWatchStatesCount: Int,
    val watchlistsCount: Int,
    val watcherThreadsCount: Int
)

/**
 * Major Wave 20 (`v9.0.0`) #7:
 * Unified Encrypted `.mctvault` Master Archive Engine.
 *
 * Packages every household viewer profile, active watch state, custom watchlist, saved Watcher thread,
 * ticket stub memory, Elo ranking, Tier list, 4-Pillar review, Alternate Cut, Comic checklist,
 * Review journal, Scene bookmark, Audio commentary, and `.mctpack` Chronology Cut into a single
 * `AES-256-GCM` encrypted (or GZIP-compressed) `.mctvault` archive file.
 */
object MasterVaultArchiveEngine {

    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val AES_KEY_BITS = 256

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val secureRandom = SecureRandom()

    fun encodeMasterVaultArchive(
        payload: MasterVaultPayload,
        passphrase: String = ""
    ): String {
        val cleanPass = passphrase.trim()
        require(cleanPass.isEmpty() || cleanPass.length >= 4) {
            "Master Vault encryption passphrase must be at least 4 characters (or leave blank for unencrypted GZIP .mctvault)."
        }

        val rawBytes = compactJson.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val gzipped = gzipCompress(rawBytes)
        val b64 = Base64.getEncoder()

        val envelope = if (cleanPass.isNotEmpty()) {
            val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
            val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
            val secretKey = deriveAes256Key(cleanPass, salt, MasterVaultEnvelope.PBKDF2_ITERATIONS)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val aad = "${MasterVaultEnvelope.MAGIC_HEADER}|${payload.exportedAtEpochMs}".toByteArray(Charsets.UTF_8)
            cipher.updateAAD(aad)
            val ciphertext = cipher.doFinal(gzipped)

            MasterVaultEnvelope(
                isEncrypted = true,
                saltB64 = b64.encodeToString(salt),
                ivB64 = b64.encodeToString(iv),
                payloadB64 = b64.encodeToString(ciphertext),
                exportedAtEpochMs = payload.exportedAtEpochMs,
                profileCount = maxOf(1, payload.allViewerProfiles.size),
                watchedEntryCount = payload.activeWatchStates.count { it.isWatched }
            )
        } else {
            MasterVaultEnvelope(
                isEncrypted = false,
                payloadB64 = b64.encodeToString(gzipped),
                exportedAtEpochMs = payload.exportedAtEpochMs,
                profileCount = maxOf(1, payload.allViewerProfiles.size),
                watchedEntryCount = payload.activeWatchStates.count { it.isWatched }
            )
        }

        return json.encodeToString(envelope)
    }

    fun decodeMasterVaultArchive(
        rawArchiveText: String,
        passphrase: String = ""
    ): Pair<MasterVaultPayload, Boolean> {
        val trimmed = rawArchiveText.trim()
        val envelope = runCatching {
            compactJson.decodeFromString<MasterVaultEnvelope>(trimmed)
        }.getOrElse {
            error("Selected file is not a valid .mctvault Master Archive.")
        }

        require(envelope.magic == MasterVaultEnvelope.MAGIC_HEADER) {
            "Unsupported .mctvault header: ${envelope.magic}"
        }

        val b64 = Base64.getDecoder()
        val payloadBytes = b64.decode(envelope.payloadB64)

        val gzippedBytes = if (envelope.isEncrypted) {
            val cleanPass = passphrase.trim()
            require(cleanPass.isNotEmpty()) {
                "This .mctvault archive is AES-256-GCM encrypted. Enter your Vault Encryption Passphrase first."
            }
            val salt = b64.decode(envelope.saltB64)
            val iv = b64.decode(envelope.ivB64)
            val key = deriveAes256Key(cleanPass, salt, envelope.iterations.coerceIn(10_000, 600_000))
            runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                val aad = "${envelope.magic}|${envelope.exportedAtEpochMs}".toByteArray(Charsets.UTF_8)
                cipher.updateAAD(aad)
                cipher.doFinal(payloadBytes)
            }.getOrElse {
                error("Master Vault decryption failed — check your Vault Encryption Passphrase.")
            }
        } else {
            payloadBytes
        }

        val plainJson = String(gzipDecompress(gzippedBytes), Charsets.UTF_8)
        val payload = compactJson.decodeFromString<MasterVaultPayload>(plainJson)
        return payload to envelope.isEncrypted
    }

    private fun deriveAes256Key(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, AES_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun gzipCompress(raw: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(raw) }
        return bos.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray {
        return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }
}
