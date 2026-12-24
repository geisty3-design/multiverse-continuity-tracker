package com.multiverse.continuity.data.repository

import android.content.Context
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BundledSeedEnvelopeDto(
    val schemaVersion: Int = 1,
    val items: List<MediaCatalogEntity> = emptyList()
)

class SeedCatalogLoader(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    suspend fun loadBundledSeedEnvelope(): BundledSeedEnvelopeDto = withContext(Dispatchers.IO) {
        val raw = context.assets.open(SEED_ASSET_PATH).bufferedReader().use { it.readText() }
        json.decodeFromString<BundledSeedEnvelopeDto>(raw)
    }

    suspend fun loadBundledSeed(): List<MediaCatalogEntity> =
        loadBundledSeedEnvelope().items

    companion object {
        const val SEED_ASSET_PATH = "multiverse_seed.json"
    }
}
