package com.multiverse.continuity.data.remote.manifest

import com.multiverse.continuity.core.model.EarthId
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Url

@Serializable
data class RemoteTimelineManifestDto(
    val schemaVersion: Int = 1,
    val updatedAt: String? = null,
    val overrides: List<ManifestOverrideItemDto> = emptyList()
)

@Serializable
data class ManifestOverrideItemDto(
    val tmdbId: String,
    val title: String? = null,
    val earthId: EarthId,
    val inUniverseYearStart: Int,
    val chronologicalSortKey: Double,
    val narrativeMultiverseSortKey: Double,
    val placementReasoning: String
)

interface RemoteManifestApiService {
    @GET
    suspend fun fetchManifest(@Url rawJsonUrl: String): RemoteTimelineManifestDto
}
