package com.multiverse.continuity.data.remote.tmdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class TmdbDiscoverResponseDto<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages")
    val totalPages: Int = 1
)

@Serializable
data class TmdbDiscoverMovieItemDto(
    val id: Int,
    val title: String,
    val overview: String = "",
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("release_date")
    val releaseDate: String? = null
)

@Serializable
data class TmdbDiscoverTvItemDto(
    val id: Int,
    val name: String,
    val overview: String = "",
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("first_air_date")
    val firstAirDate: String? = null
)

@Serializable
data class TmdbMovieDetailDto(
    val id: Int,
    val title: String,
    val overview: String = "",
    val runtime: Int? = null,
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("release_date")
    val releaseDate: String? = null,
    @SerialName("belongs_to_collection")
    val belongsToCollection: TmdbCollectionSummaryDto? = null,
    @SerialName("production_companies")
    val productionCompanies: List<TmdbCompanyDto> = emptyList(),
    val credits: TmdbCreditsDto? = null
)

@Serializable
data class TmdbTvDetailDto(
    val id: Int,
    val name: String,
    val overview: String = "",
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("first_air_date")
    val firstAirDate: String? = null,
    @SerialName("production_companies")
    val productionCompanies: List<TmdbCompanyDto> = emptyList(),
    val seasons: List<TmdbSeasonSummaryDto> = emptyList(),
    val credits: TmdbCreditsDto? = null
)

@Serializable
data class TmdbSeasonSummaryDto(
    val id: Int,
    @SerialName("season_number")
    val seasonNumber: Int,
    val name: String = "",
    val overview: String = "",
    @SerialName("air_date")
    val airDate: String? = null,
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("episode_count")
    val episodeCount: Int = 0
)

@Serializable
data class TmdbCollectionSummaryDto(
    val id: Int,
    val name: String
)

@Serializable
data class TmdbCompanyDto(
    val id: Int,
    val name: String
)

@Serializable
data class TmdbCreditsDto(
    val cast: List<TmdbCastMemberDto> = emptyList()
)

@Serializable
data class TmdbCastMemberDto(
    val name: String,
    val character: String? = null
)

@Serializable
data class TmdbWatchProvidersResponseDto(
    val id: Int = 0,
    val results: Map<String, TmdbCountryWatchProvidersDto> = emptyMap()
)

@Serializable
data class TmdbCountryWatchProvidersDto(
    val link: String? = null,
    val flatrate: List<TmdbWatchProviderItemDto> = emptyList(),
    val free: List<TmdbWatchProviderItemDto> = emptyList(),
    val ads: List<TmdbWatchProviderItemDto> = emptyList(),
    val rent: List<TmdbWatchProviderItemDto> = emptyList(),
    val buy: List<TmdbWatchProviderItemDto> = emptyList()
)

@Serializable
data class TmdbWatchProviderItemDto(
    @SerialName("provider_id")
    val providerId: Int = 0,
    @SerialName("provider_name")
    val providerName: String = ""
)

@Serializable
data class TmdbSeasonDetailDto(
    val id: Int = 0,
    @SerialName("season_number")
    val seasonNumber: Int = 1,
    val name: String = "",
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

@Serializable
data class TmdbEpisodeDto(
    val id: Int = 0,
    @SerialName("episode_number")
    val episodeNumber: Int,
    val name: String = "",
    val overview: String = "",
    @SerialName("air_date")
    val airDate: String? = null,
    val runtime: Int? = null,
    @SerialName("still_path")
    val stillPath: String? = null
)

@Serializable
data class TmdbVideosResponseDto(
    val id: Int = 0,
    val results: List<TmdbVideoItemDto> = emptyList()
)

@Serializable
data class TmdbVideoItemDto(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false
)

interface TmdbApiService {

    @GET("3/discover/movie")
    suspend fun discoverMovies(
        @Header("Authorization") bearerAuth: String,
        @Query("with_companies") withCompaniesPipeOr: String? = null,
        @Query("with_keywords") withKeywords: String? = null,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("sort_by") sortBy: String = "primary_release_date.desc",
        @Query("page") page: Int = 1
    ): TmdbDiscoverResponseDto<TmdbDiscoverMovieItemDto>

    @GET("3/discover/tv")
    suspend fun discoverTv(
        @Header("Authorization") bearerAuth: String,
        @Query("with_companies") withCompaniesPipeOr: String? = null,
        @Query("with_keywords") withKeywords: String? = null,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("sort_by") sortBy: String = "first_air_date.desc",
        @Query("page") page: Int = 1
    ): TmdbDiscoverResponseDto<TmdbDiscoverTvItemDto>

    @GET("3/movie/{movie_id}")
    suspend fun getMovieDetails(
        @Header("Authorization") bearerAuth: String,
        @Path("movie_id") movieId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,keywords"
    ): TmdbMovieDetailDto

    @GET("3/tv/{series_id}")
    suspend fun getTvDetails(
        @Header("Authorization") bearerAuth: String,
        @Path("series_id") seriesId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,keywords"
    ): TmdbTvDetailDto

    @GET("3/tv/{series_id}/season/{season_number}")
    suspend fun getTvSeasonDetails(
        @Header("Authorization") bearerAuth: String,
        @Path("series_id") seriesId: Int,
        @Path("season_number") seasonNumber: Int
    ): TmdbSeasonDetailDto

    @GET("3/movie/{movie_id}/watch/providers")
    suspend fun getMovieWatchProviders(
        @Header("Authorization") bearerAuth: String,
        @Path("movie_id") movieId: Int
    ): TmdbWatchProvidersResponseDto

    @GET("3/tv/{series_id}/watch/providers")
    suspend fun getTvWatchProviders(
        @Header("Authorization") bearerAuth: String,
        @Path("series_id") seriesId: Int
    ): TmdbWatchProvidersResponseDto

    @GET("3/movie/{movie_id}/videos")
    suspend fun getMovieVideos(
        @Header("Authorization") bearerAuth: String,
        @Path("movie_id") movieId: Int
    ): TmdbVideosResponseDto

    @GET("3/tv/{series_id}/videos")
    suspend fun getTvVideos(
        @Header("Authorization") bearerAuth: String,
        @Path("series_id") seriesId: Int
    ): TmdbVideosResponseDto

    companion object {
        const val BASE_URL = "https://api.themoviedb.org/"
        const val IMAGE_W500_PREFIX = "https://image.tmdb.org/t/p/w500"
        const val IMAGE_W780_PREFIX = "https://image.tmdb.org/t/p/w780"
        const val IMAGE_W1280_PREFIX = "https://image.tmdb.org/t/p/w1280"

        // Marvel Studios (420), Marvel Entertainment (7505), Marvel Animation (13252), Marvel Television (38679)
        const val MARVEL_COMPANIES_PIPE_QUERY = "420|7505|13252|38679"

        // Marvel Comics keyword (180547)
        const val MARVEL_COMICS_KEYWORD_ID = "180547"

        val TRACKED_MARVEL_COMPANY_IDS = setOf(420, 7505, 13252, 38679)

        fun buildPosterUrl(posterPath: String?): String? =
            posterPath?.takeIf { it.startsWith("/") }?.let { "$IMAGE_W500_PREFIX$it" }

        fun buildBackdropUrl(backdropPath: String?): String? =
            backdropPath?.takeIf { it.startsWith("/") }?.let { "$IMAGE_W1280_PREFIX$it" }

        fun buildEpisodeStillUrl(stillPath: String?): String? =
            stillPath?.takeIf { it.startsWith("/") }?.let { "$IMAGE_W780_PREFIX$it" }
    }
}
