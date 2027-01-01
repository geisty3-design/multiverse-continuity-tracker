package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.multiverse.continuity.data.local.entity.MultiverseSearchFtsEntity

@Dao
interface MultiverseSearchFtsDao {

    @Insert
    suspend fun insertAll(docs: List<MultiverseSearchFtsEntity>)

    @Query("DELETE FROM multiverse_search_fts")
    suspend fun clearFtsIndex()

    @Query("SELECT COUNT(*) FROM multiverse_search_fts")
    suspend fun countIndexedDocs(): Int

    @Query(
        """
        SELECT docKey, category, targetId, title, subtitle, bodyText, earthName
        FROM multiverse_search_fts
        WHERE multiverse_search_fts MATCH :ftsMatchQuery
        LIMIT :limit
        """
    )
    suspend fun searchFts(
        ftsMatchQuery: String,
        limit: Int = 60
    ): List<MultiverseSearchFtsEntity>

    @Transaction
    suspend fun rebuildFtsIndex(docs: List<MultiverseSearchFtsEntity>) {
        clearFtsIndex()
        if (docs.isNotEmpty()) {
            insertAll(docs)
        }
    }
}
