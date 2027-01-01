package com.multiverse.continuity.data.repository

import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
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
data class MultiDeviceDeltaPayload(
    val schemaVersion: Int = 1,
    val sourceDeviceLabel: String = "Android Phone",
    val profileId: String = "default",
    val profileName: String = "Primary Canon",
    val profileBadge: String = "616",
    val baseSyncEpochMs: Long = 0L,
    val exportedAtEpochMs: Long,
    val isFullCheckpoint: Boolean = true,
    val deltaWatchStates: List<UserWatchStateEntity>,
    val customWatchlists: List<CustomWatchlistEntity> = emptyList(),
    val eloRankingsJson: String = "",
    val tierOverridesJson: String = "",
    val fourPillarRatingsJson: String = "",
    val ticketStubMemoriesJson: String = ""
)

@Serializable
data class EncryptedVaultEnvelope(
    val magic: String = MAGIC_HEADER,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int = PBKDF2_ITERATIONS,
    val cipher: String = "AES/GCM/NoPadding",
    val saltB64: String,
    val ivB64: String,
    val ciphertextB64: String,
    val exportedAtEpochMs: Long,
    val sourceDeviceLabel: String = "Android Phone",
    val deltaCount: Int = 0
) {
    companion object {
        const val MAGIC_HEADER = "MCTENC1"
        const val PBKDF2_ITERATIONS = 120_000
    }
}

data class DeltaMergeSummary(
    val sourceDeviceLabel: String,
    val incomingDeltaCount: Int,
    val appliedWatchStateCount: Int,
    val newlyWatchedCount: Int,
    val episodeAdvancesCount: Int,
    val watchlistsMergedCount: Int,
    val syncedAtEpochMs: Long
)

/**
 * Major Wave 15 (`v8.0.0`) #5:
 * End-to-End Client-Encrypted Multi-Device Delta Vault Sync (`AES-256-GCM` + `PBKDF2-HMAC-SHA256` + `GZIP`).
 *
 * Mirrors Phone, Tablet, Android TV (`:tv`), and Pixel Watch 4 watch logs via Private GitHub Gist,
 * SAF Cloud Folders, or compact `MCTENC1:` clipboard/QR packets without ever exposing plaintext watch
 * notes, ratings, or household profiles to remote servers.
 */
object EncryptedDeltaVaultSyncEngine {

    const val COMPACT_PREFIX = "MCTENC1:"
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val AES_KEY_BITS = 256

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val secureRandom = SecureRandom()

    fun isEncryptedPayload(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.startsWith(COMPACT_PREFIX, ignoreCase = true)) return true
        return trimmed.startsWith("{") && trimmed.contains("\"magic\"") && trimmed.contains("MCTENC1")
    }

    /**
     * Filters changed/meaningful [UserWatchStateEntity] entries for delta transmission.
     */
    fun buildDeltaPayload(
        allLocalWatchStates: List<UserWatchStateEntity>,
        customWatchlists: List<CustomWatchlistEntity> = emptyList(),
        sourceDeviceLabel: String = "Android Phone",
        profileId: String = "default",
        profileName: String = "Primary Canon",
        profileBadge: String = "616",
        baseSyncEpochMs: Long = 0L,
        includeFullCheckpoint: Boolean = true,
        eloRankingsJson: String = "",
        tierOverridesJson: String = "",
        fourPillarRatingsJson: String = "",
        ticketStubMemoriesJson: String = "",
        nowEpochMs: Long = System.currentTimeMillis()
    ): MultiDeviceDeltaPayload {
        val meaningful = allLocalWatchStates.filter { ws ->
            ws.isWatched ||
                ws.watchedEpisodesCount > 0 ||
                ws.checkedEpisodeNumbers.isNotEmpty() ||
                ws.starredEpisodeNumbers.isNotEmpty() ||
                ws.personalRating != null ||
                ws.continuityNotes.isNotBlank() ||
                ws.episodeNotesJson.length > 2 ||
                ws.ownedFormats.isNotEmpty() ||
                ws.customSortOverrideKey != null ||
                ws.rewatchCount > 0
        }
        return MultiDeviceDeltaPayload(
            sourceDeviceLabel = sourceDeviceLabel,
            profileId = profileId,
            profileName = profileName,
            profileBadge = profileBadge,
            baseSyncEpochMs = baseSyncEpochMs,
            exportedAtEpochMs = nowEpochMs,
            isFullCheckpoint = includeFullCheckpoint,
            deltaWatchStates = meaningful,
            customWatchlists = customWatchlists,
            eloRankingsJson = eloRankingsJson,
            tierOverridesJson = tierOverridesJson,
            fourPillarRatingsJson = fourPillarRatingsJson,
            ticketStubMemoriesJson = ticketStubMemoriesJson
        )
    }

    /**
     * Compresses [payload] with GZIP and encrypts with AES-256-GCM using a key derived from [passphrase].
     * Returns both the structured JSON [EncryptedVaultEnvelope] (for Private GitHub Gist / SAF files)
     * and a compact single-line `MCTENC1:<base64>` token (for Android TV / clipboard / multi-device transfer).
     */
    fun encryptDeltaPayload(
        payload: MultiDeviceDeltaPayload,
        passphrase: String,
        asCompactSingleLine: Boolean = false
    ): String {
        val cleanPass = passphrase.trim()
        require(cleanPass.length >= 4) { "Vault encryption passphrase must be at least 4 characters." }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val secretKey = deriveAes256Key(cleanPass, salt, EncryptedVaultEnvelope.PBKDF2_ITERATIONS)

        val plainJsonBytes = jsonCodec.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val gzippedBytes = gzipCompress(plainJsonBytes)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val aad = "${EncryptedVaultEnvelope.MAGIC_HEADER}|${payload.exportedAtEpochMs}".toByteArray(Charsets.UTF_8)
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(gzippedBytes)

        val b64Encoder = Base64.getEncoder()
        val envelope = EncryptedVaultEnvelope(
            saltB64 = b64Encoder.encodeToString(salt),
            ivB64 = b64Encoder.encodeToString(iv),
            ciphertextB64 = b64Encoder.encodeToString(ciphertext),
            exportedAtEpochMs = payload.exportedAtEpochMs,
            sourceDeviceLabel = payload.sourceDeviceLabel,
            deltaCount = payload.deltaWatchStates.size
        )

        val envelopeJson = jsonCodec.encodeToString(envelope)
        return if (asCompactSingleLine) {
            COMPACT_PREFIX + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(envelopeJson.toByteArray(Charsets.UTF_8))
        } else {
            envelopeJson
        }
    }

    /**
     * Decrypts either a JSON [EncryptedVaultEnvelope] or a compact `MCTENC1:<base64>` single-line packet.
     */
    fun decryptDeltaPayload(
        rawEncryptedText: String,
        passphrase: String
    ): MultiDeviceDeltaPayload {
        val cleanPass = passphrase.trim()
        require(cleanPass.isNotEmpty()) { "Enter your Vault Encryption Passphrase to decrypt this sync packet." }

        val trimmed = rawEncryptedText.trim()
        val envelopeJson = if (trimmed.startsWith(COMPACT_PREFIX, ignoreCase = true)) {
            val encodedPart = trimmed.substring(COMPACT_PREFIX.length).trim()
            val decodedBytes = runCatching {
                Base64.getUrlDecoder().decode(encodedPart)
            }.getOrElse {
                Base64.getDecoder().decode(encodedPart)
            }
            String(decodedBytes, Charsets.UTF_8)
        } else {
            trimmed
        }

        val envelope = runCatching {
            jsonCodec.decodeFromString<EncryptedVaultEnvelope>(envelopeJson)
        }.getOrElse {
            error("Invalid encrypted vault envelope format.")
        }

        require(envelope.magic == EncryptedVaultEnvelope.MAGIC_HEADER) {
            "Unsupported encrypted vault version: ${envelope.magic}"
        }

        val b64Decoder = Base64.getDecoder()
        val salt = b64Decoder.decode(envelope.saltB64)
        val iv = b64Decoder.decode(envelope.ivB64)
        val ciphertext = b64Decoder.decode(envelope.ciphertextB64)

        val secretKey = deriveAes256Key(cleanPass, salt, envelope.iterations.coerceIn(10_000, 600_000))
        val plainGzipped = runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val aad = "${envelope.magic}|${envelope.exportedAtEpochMs}".toByteArray(Charsets.UTF_8)
            cipher.updateAAD(aad)
            cipher.doFinal(ciphertext)
        }.getOrElse {
            error("Decryption failed — check your Vault Encryption Passphrase.")
        }

        val decompressedJson = String(gzipDecompress(plainGzipped), Charsets.UTF_8)
        return jsonCodec.decodeFromString<MultiDeviceDeltaPayload>(decompressedJson)
    }

    /**
     * Conflict-free CRDT-style union/delta merge combining local [existingStates] with incoming
     * [deltaPayload] from another household device (Phone, Tablet, Android TV, or Pixel Watch 4).
     */
    fun mergeIncomingDelta(
        existingStates: List<UserWatchStateEntity>,
        existingWatchlists: List<CustomWatchlistEntity>,
        deltaPayload: MultiDeviceDeltaPayload
    ): Triple<List<UserWatchStateEntity>, List<CustomWatchlistEntity>, DeltaMergeSummary> {
        val localById = existingStates.associateBy { it.tmdbId }.toMutableMap()
        var newlyWatched = 0
        var episodeAdvances = 0

        for (inc in deltaPayload.deltaWatchStates) {
            val cur = localById[inc.tmdbId]
            if (cur == null) {
                localById[inc.tmdbId] = inc
                if (inc.isWatched) newlyWatched++
                if (inc.watchedEpisodesCount > 0 || inc.checkedEpisodeNumbers.isNotEmpty()) {
                    episodeAdvances++
                }
                continue
            }

            if (!cur.isWatched && inc.isWatched) newlyWatched++

            val mergedChecked = (cur.checkedEpisodeNumbers + inc.checkedEpisodeNumbers).distinct().sorted()
            val mergedStarred = (cur.starredEpisodeNumbers + inc.starredEpisodeNumbers).distinct().sorted()
            val mergedEpCount = maxOf(cur.watchedEpisodesCount, inc.watchedEpisodesCount, mergedChecked.size)
            if (mergedEpCount > cur.watchedEpisodesCount || mergedChecked.size > cur.checkedEpisodeNumbers.size) {
                episodeAdvances++
            }

            val mergedTags = (cur.watchedWithTags + inc.watchedWithTags).distinct()
            val mergedOwned = (cur.ownedFormats + inc.ownedFormats).distinct()
            val mergedRewatchDates = (cur.rewatchHistoryDates + inc.rewatchHistoryDates).distinct().sorted()
            val mergedRewatchCount = maxOf(cur.rewatchCount, inc.rewatchCount, mergedRewatchDates.size)

            val mergedEpNotesJson = mergeEpisodeNotesJson(cur.episodeNotesJson, inc.episodeNotesJson)
            val mergedContinuityNotes = when {
                inc.continuityNotes.isNotBlank() && cur.continuityNotes.isBlank() -> inc.continuityNotes
                cur.continuityNotes.isNotBlank() && inc.continuityNotes.isBlank() -> cur.continuityNotes
                inc.continuityNotes.isNotBlank() && !cur.continuityNotes.contains(inc.continuityNotes) ->
                    "${cur.continuityNotes}\n${inc.continuityNotes}".trim()
                else -> cur.continuityNotes
            }

            localById[inc.tmdbId] = cur.copy(
                isWatched = cur.isWatched || inc.isWatched,
                watchedDate = inc.watchedDate?.takeIf { it.isNotBlank() } ?: cur.watchedDate,
                watchedWithTags = mergedTags,
                personalRating = inc.personalRating ?: cur.personalRating,
                continuityNotes = mergedContinuityNotes,
                customSortOverrideKey = inc.customSortOverrideKey ?: cur.customSortOverrideKey,
                watchedEpisodesCount = mergedEpCount,
                checkedEpisodeNumbers = mergedChecked,
                starredEpisodeNumbers = mergedStarred,
                episodeNotesJson = mergedEpNotesJson,
                ownedFormats = mergedOwned,
                rewatchCount = mergedRewatchCount,
                rewatchHistoryDates = mergedRewatchDates,
                midCreditsWatched = cur.midCreditsWatched || inc.midCreditsWatched,
                postCreditsWatched = cur.postCreditsWatched || inc.postCreditsWatched
            )
        }

        val watchlistsById = existingWatchlists.associateBy { it.listId }.toMutableMap()
        var mergedListsCount = 0
        for (incList in deltaPayload.customWatchlists) {
            val curList = watchlistsById[incList.listId]
            if (curList == null) {
                watchlistsById[incList.listId] = incList
                mergedListsCount++
            } else {
                val combinedIds = (curList.tmdbIds + incList.tmdbIds).distinct()
                watchlistsById[incList.listId] = curList.copy(tmdbIds = combinedIds)
                mergedListsCount++
            }
        }

        val mergedStates = localById.values.toList()
        val mergedLists = watchlistsById.values.toList()
        val summary = DeltaMergeSummary(
            sourceDeviceLabel = deltaPayload.sourceDeviceLabel,
            incomingDeltaCount = deltaPayload.deltaWatchStates.size,
            appliedWatchStateCount = mergedStates.size,
            newlyWatchedCount = newlyWatched,
            episodeAdvancesCount = episodeAdvances,
            watchlistsMergedCount = mergedListsCount,
            syncedAtEpochMs = System.currentTimeMillis()
        )
        return Triple(mergedStates, mergedLists, summary)
    }

    private fun mergeEpisodeNotesJson(localJson: String, incomingJson: String): String {
        val localMap = runCatching {
            if (localJson.isBlank() || localJson == "{}") emptyMap()
            else jsonCodec.decodeFromString<Map<String, String>>(localJson)
        }.getOrDefault(emptyMap())
        val incMap = runCatching {
            if (incomingJson.isBlank() || incomingJson == "{}") emptyMap()
            else jsonCodec.decodeFromString<Map<String, String>>(incomingJson)
        }.getOrDefault(emptyMap())
        if (localMap.isEmpty() && incMap.isEmpty()) return "{}"
        val combined = LinkedHashMap<String, String>()
        combined.putAll(localMap)
        for ((epKey, note) in incMap) {
            if (note.isNotBlank()) {
                val existing = combined[epKey]
                combined[epKey] = if (existing.isNullOrBlank() || existing == note) {
                    note
                } else if (existing.contains(note)) {
                    existing
                } else {
                    "$existing • $note"
                }
            }
        }
        return runCatching { jsonCodec.encodeToString(combined) }.getOrDefault(localJson)
    }

    private fun deriveAes256Key(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, AES_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun gzipCompress(input: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(input) }
        return bos.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray {
        return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }
}
