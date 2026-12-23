package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// ======================== TMDB API v3 (Optional Key) ========================

interface TmdbApi {
    @GET("search/multi")
    suspend fun searchMulti(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("language") language: String = "es-ES",
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPagedResponse

    @GET("trending/all/week")
    suspend fun getTrendingAll(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "es-ES"
    ): TmdbPagedResponse

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "es-ES",
        @Query("region") region: String = "ES"
    ): TmdbPagedResponse

    @GET("tv/on_the_air")
    suspend fun getOnTheAirTv(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "es-ES"
    ): TmdbPagedResponse

    @GET("{mediaType}/{id}/watch/providers")
    suspend fun getWatchProviders(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbWatchProvidersResponse

    @GET("{mediaType}/{id}/videos")
    suspend fun getVideos(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "es-ES"
    ): TmdbVideosResponse
}

@JsonClass(generateAdapter = true)
data class TmdbPagedResponse(
    val results: List<TmdbMediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbMediaDto(
    val id: Int,
    @Json(name = "media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double? = null,
    @Json(name = "genre_ids") val genreIds: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbWatchProvidersResponse(
    val results: Map<String, TmdbCountryProvidersDto> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class TmdbCountryProvidersDto(
    val link: String? = null,
    val flatrate: List<TmdbProviderDto> = emptyList(),
    val rent: List<TmdbProviderDto> = emptyList(),
    val buy: List<TmdbProviderDto> = emptyList(),
    val free: List<TmdbProviderDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbProviderDto(
    @Json(name = "provider_id") val providerId: Int = 0,
    @Json(name = "provider_name") val providerName: String = "",
    @Json(name = "logo_path") val logoPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbVideosResponse(
    val results: List<TmdbVideoDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbVideoDto(
    val key: String? = null,
    val site: String? = null,
    val type: String? = null,
    val official: Boolean? = null
)

// ======================== TVMaze API (Open, No Key) ========================

interface TvMazeApi {
    @GET("search/shows")
    suspend fun searchShows(@Query("q") query: String): List<TvMazeSearchResultDto>

    @GET("shows")
    suspend fun getShows(@Query("page") page: Int = 0): List<TvMazeShowDto>

    @GET("schedule/web")
    suspend fun getWebSchedule(@Query("date") date: String? = null): List<TvMazeWebEpisodeDto>
}

@JsonClass(generateAdapter = true)
data class TvMazeSearchResultDto(
    val score: Double = 0.0,
    val show: TvMazeShowDto
)

@JsonClass(generateAdapter = true)
data class TvMazeShowDto(
    val id: Int,
    val name: String = "",
    val summary: String? = null,
    val premiered: String? = null,
    val genres: List<String> = emptyList(),
    val runtime: Int? = null,
    val averageRuntime: Int? = null,
    val officialSite: String? = null,
    val rating: TvMazeRatingDto? = null,
    val image: TvMazeImageDto? = null,
    val network: TvMazeNetworkDto? = null,
    val webChannel: TvMazeNetworkDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeRatingDto(val average: Double? = null)

@JsonClass(generateAdapter = true)
data class TvMazeImageDto(val medium: String? = null, val original: String? = null)

@JsonClass(generateAdapter = true)
data class TvMazeNetworkDto(val name: String? = null)

@JsonClass(generateAdapter = true)
data class TvMazeWebEpisodeDto(
    val id: Int,
    val name: String? = null,
    val airdate: String? = null,
    @Json(name = "_embedded") val embedded: TvMazeEmbeddedDto? = null
)

@JsonClass(generateAdapter = true)
data class TvMazeEmbeddedDto(
    val show: TvMazeShowDto? = null
)

// ======================== iTunes Search API (Open, No Key) ========================

interface ItunesApi {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("media") media: String,
        @Query("entity") entity: String? = null,
        @Query("country") country: String = "es",
        @Query("limit") limit: Int = 18
    ): ItunesSearchResponse
}

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ItunesItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesItemDto(
    val trackId: Long? = null,
    val collectionId: Long? = null,
    val trackName: String? = null,
    val collectionName: String? = null,
    val artistName: String? = null,
    val primaryGenreName: String? = null,
    val releaseDate: String? = null,
    val artworkUrl100: String? = null,
    val previewUrl: String? = null,
    val trackViewUrl: String? = null,
    val collectionViewUrl: String? = null,
    val longDescription: String? = null,
    val shortDescription: String? = null,
    val description: String? = null,
    val trackTimeMillis: Long? = null,
    val trackCount: Int? = null,
    val trackPrice: Double? = null,
    val collectionPrice: Double? = null,
    val trackRentalPrice: Double? = null,
    val currency: String? = null
)

// ======================== Open Library API (Open, No Key) ========================

interface OpenLibraryApi {
    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 18
    ): OpenLibrarySearchResponse
}

@JsonClass(generateAdapter = true)
data class OpenLibrarySearchResponse(
    val docs: List<OpenLibraryDocDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenLibraryDocDto(
    val key: String? = null,
    val title: String? = null,
    @Json(name = "author_name") val authorName: List<String> = emptyList(),
    @Json(name = "first_publish_year") val firstPublishYear: Int? = null,
    @Json(name = "cover_i") val coverId: Long? = null,
    @Json(name = "number_of_pages_median") val medianPages: Int? = null,
    @Json(name = "ratings_average") val ratingsAverage: Double? = null,
    val subject: List<String> = emptyList(),
    @Json(name = "ebook_access") val ebookAccess: String? = null
)

// ======================== CheapShark & FreeToGame APIs (Open, No Key) ========================

interface CheapSharkApi {
    @GET("deals")
    suspend fun getDeals(
        @Query("pageSize") pageSize: Int = 20,
        @Query("sortBy") sortBy: String = "Metacritic",
        @Query("title") title: String? = null
    ): List<CheapSharkDealDto>

    @GET("stores")
    suspend fun getStores(): List<CheapSharkStoreDto>
}

@JsonClass(generateAdapter = true)
data class CheapSharkDealDto(
    val dealID: String = "",
    val title: String = "",
    val storeID: String = "1",
    val gameID: String = "",
    val salePrice: String? = null,
    val normalPrice: String? = null,
    val savings: String? = null,
    val metacriticScore: String? = null,
    val steamRatingPercent: String? = null,
    val releaseDate: Long? = null,
    val thumb: String? = null
)

@JsonClass(generateAdapter = true)
data class CheapSharkStoreDto(
    val storeID: String = "",
    val storeName: String = "",
    val isActive: Int = 1
)

interface FreeToGameApi {
    @GET("games")
    suspend fun getGames(
        @Query("sort-by") sortBy: String = "popularity"
    ): List<FreeToGameDto>
}

@JsonClass(generateAdapter = true)
data class FreeToGameDto(
    val id: Int = 0,
    val title: String = "",
    val thumbnail: String = "",
    @Json(name = "short_description") val shortDescription: String = "",
    @Json(name = "game_url") val gameUrl: String = "",
    val genre: String = "",
    val platform: String = "",
    val publisher: String = "",
    val developer: String = "",
    @Json(name = "release_date") val releaseDate: String = ""
)
