package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaCatalogDao {

    @Transaction
    @Query("SELECT * FROM media_catalog ORDER BY narrativeMultiverseSortKey ASC")
    fun observeAllTimelineEntries(): Flow<List<TimelineEntryRelation>>

    @Transaction
    @Query("SELECT * FROM media_catalog ORDER BY narrativeMultiverseSortKey ASC")
    suspend fun getAllTimelineEntriesSnapshot(): List<TimelineEntryRelation>

    @Query("SELECT * FROM media_catalog ORDER BY chronologicalSortKey ASC")
    suspend fun getAllCatalogItemsSnapshot(): List<MediaCatalogEntity>

    @Query("SELECT * FROM media_catalog WHERE tmdbId = :tmdbId LIMIT 1")
    suspend fun getById(tmdbId: String): MediaCatalogEntity?

    @Query("SELECT COUNT(*) FROM media_catalog")
    suspend fun countCatalogItems(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: MediaCatalogEntity): Long

    @Query(
        """
        UPDATE media_catalog
        SET title = :title,
            posterUrl = COALESCE(:posterUrl, posterUrl),
            backdropUrl = COALESCE(:backdropUrl, backdropUrl),
            releaseDate = COALESCE(:releaseDate, releaseDate),
            productionStudio = CASE WHEN :productionStudio != '' THEN :productionStudio ELSE productionStudio END,
            overview = CASE WHEN :overview != '' THEN :overview ELSE overview END,
            rawTmdbNumericId = COALESCE(:rawTmdbNumericId, rawTmdbNumericId),
            parentSeriesTmdbId = COALESCE(:parentSeriesTmdbId, parentSeriesTmdbId),
            seasonNumber = COALESCE(:seasonNumber, seasonNumber),
            collectionId = COALESCE(:collectionId, collectionId),
            sagaName = CASE WHEN :sagaName != '' THEN :sagaName ELSE sagaName END,
            runtimeMinutes = CASE WHEN :runtimeMinutes > 0 THEN :runtimeMinutes ELSE runtimeMinutes END,
            totalEpisodes = CASE WHEN :totalEpisodes > 0 THEN :totalEpisodes ELSE totalEpisodes END,
            postCreditsCount = CASE WHEN :postCreditsCount >= 0 THEN :postCreditsCount ELSE postCreditsCount END,
            postCreditsHint = CASE WHEN :postCreditsHint != '' THEN :postCreditsHint ELSE postCreditsHint END,
            prerequisiteTmdbIds = CASE WHEN :updatePrerequisites = 1 THEN :prerequisiteTmdbIdsJson ELSE prerequisiteTmdbIds END,
            isExpandedLegacyLayer = :isExpandedLegacyLayer,
            episodeRangeLabel = :episodeRangeLabel,
            crossoverHandoffNote = :crossoverHandoffNote,
            lastUpdatedEpochMs = :updatedAtEpochMs
        WHERE tmdbId = :tmdbId
        """
    )
    suspend fun updateDescriptiveMetadataOnly(
        tmdbId: String,
        title: String,
        posterUrl: String?,
        releaseDate: String?,
        productionStudio: String,
        overview: String,
        rawTmdbNumericId: Int?,
        parentSeriesTmdbId: Int?,
        seasonNumber: Int?,
        collectionId: Int?,
        sagaName: String,
        runtimeMinutes: Int,
        totalEpisodes: Int,
        postCreditsCount: Int,
        postCreditsHint: String,
        prerequisiteTmdbIdsJson: String,
        updatePrerequisites: Boolean,
        isExpandedLegacyLayer: Boolean,
        episodeRangeLabel: String,
        crossoverHandoffNote: String,
        updatedAtEpochMs: Long,
        backdropUrl: String? = null
    )

    @Query(
        """
        UPDATE media_catalog
        SET earthId = :earthId,
            inUniverseYearStart = :inUniverseYearStart,
            chronologicalSortKey = :chronologicalSortKey,
            narrativeMultiverseSortKey = :narrativeMultiverseSortKey,
            placementSource = :placementSource,
            placementReasoning = :placementReasoning,
            isPlacementConfirmed = :isPlacementConfirmed,
            lastUpdatedEpochMs = :updatedAtEpochMs
        WHERE tmdbId = :tmdbId AND placementSource != 'USER_PINNED'
        """
    )
    suspend fun updatePlacementIfNotUserPinned(
        tmdbId: String,
        earthId: EarthId,
        inUniverseYearStart: Int,
        chronologicalSortKey: Double,
        narrativeMultiverseSortKey: Double,
        placementSource: PlacementSource,
        placementReasoning: String,
        isPlacementConfirmed: Boolean,
        updatedAtEpochMs: Long
    )

    @Query(
        """
        UPDATE media_catalog
        SET isPlacementConfirmed = 1,
            lastUpdatedEpochMs = :updatedAtEpochMs
        WHERE tmdbId = :tmdbId
        """
    )
    suspend fun confirmAutoPlacement(tmdbId: String, updatedAtEpochMs: Long)

    @Query(
        """
        UPDATE media_catalog
        SET chronologicalSortKey = :newChronologicalKey,
            narrativeMultiverseSortKey = :newNarrativeKey,
            placementSource = 'USER_PINNED',
            placementReasoning = :pinReason,
            isPlacementConfirmed = 1,
            lastUpdatedEpochMs = :updatedAtEpochMs
        WHERE tmdbId = :tmdbId
        """
    )
    suspend fun pinCustomPlacement(
        tmdbId: String,
        newChronologicalKey: Double,
        newNarrativeKey: Double,
        pinReason: String,
        updatedAtEpochMs: Long
    )

    @Query("DELETE FROM media_catalog WHERE tmdbId = :tmdbId AND isCustomUserEntry = 1")
    suspend fun deleteCustomUserEntry(tmdbId: String): Int

    @Query(
        """
        UPDATE media_catalog
        SET posterUrl = :posterUrl
        WHERE tmdbId = :tmdbId AND (posterUrl IS NULL OR posterUrl = '')
        """
    )
    suspend fun updatePosterUrlIfMissing(tmdbId: String, posterUrl: String)

    @Query(
        """
        UPDATE media_catalog
        SET backdropUrl = :backdropUrl
        WHERE tmdbId = :tmdbId AND (backdropUrl IS NULL OR backdropUrl = '')
        """
    )
    suspend fun updateBackdropUrlIfMissing(tmdbId: String, backdropUrl: String)

    /**
     * Safely merges seed, manifest, or TMDB-discovered items without ever issuing a SQLite DELETE
     * (protecting [com.multiverse.continuity.data.local.entity.UserWatchStateEntity]) and without
     * overwriting any item marked [PlacementSource.USER_PINNED].
     */
    @Transaction
    suspend fun upsertCatalogPreservingPins(
        items: List<MediaCatalogEntity>,
        overwriteExistingPlacement: Boolean,
        updatePrerequisites: Boolean = true
    ) {
        val converter = com.multiverse.continuity.data.local.RoomConverters()
        for (item in items) {
            val insertedRowId = insertIgnore(item)
            if (insertedRowId == -1L) {
                updateDescriptiveMetadataOnly(
                    tmdbId = item.tmdbId,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    releaseDate = item.releaseDate,
                    productionStudio = item.productionStudio,
                    overview = item.overview,
                    rawTmdbNumericId = item.rawTmdbNumericId,
                    parentSeriesTmdbId = item.parentSeriesTmdbId,
                    seasonNumber = item.seasonNumber,
                    collectionId = item.collectionId,
                    sagaName = item.sagaName,
                    runtimeMinutes = item.runtimeMinutes,
                    totalEpisodes = item.totalEpisodes,
                    postCreditsCount = item.postCreditsCount,
                    postCreditsHint = item.postCreditsHint,
                    prerequisiteTmdbIdsJson = converter.fromTagList(item.prerequisiteTmdbIds),
                    updatePrerequisites = updatePrerequisites,
                    isExpandedLegacyLayer = item.isExpandedLegacyLayer,
                    episodeRangeLabel = item.episodeRangeLabel,
                    crossoverHandoffNote = item.crossoverHandoffNote,
                    updatedAtEpochMs = item.lastUpdatedEpochMs,
                    backdropUrl = item.backdropUrl
                )
                if (overwriteExistingPlacement) {
                    updatePlacementIfNotUserPinned(
                        tmdbId = item.tmdbId,
                        earthId = item.earthId,
                        inUniverseYearStart = item.inUniverseYearStart,
                        chronologicalSortKey = item.chronologicalSortKey,
                        narrativeMultiverseSortKey = item.narrativeMultiverseSortKey,
                        placementSource = item.placementSource,
                        placementReasoning = item.placementReasoning,
                        isPlacementConfirmed = item.isPlacementConfirmed,
                        updatedAtEpochMs = item.lastUpdatedEpochMs
                    )
                }
            }
        }
    }
}
