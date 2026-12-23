package com.example.data.remote

import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.AccessType
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PlatformAvailability
import com.example.data.model.ReleaseEvent
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "CatalogRepository"
private const val CACHE_MAX_ENTRIES = 64

class CatalogRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "boxMedia-Android/1.0")
                .build()
            chain.proceed(request)
        }
        .build()

    private fun buildRetrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val tmdbApi: TmdbApi by lazy { buildRetrofit("https://api.themoviedb.org/3/").create(TmdbApi::class.java) }
    private val tvMazeApi: TvMazeApi by lazy { buildRetrofit("https://api.tvmaze.com/").create(TvMazeApi::class.java) }
    private val itunesApi: ItunesApi by lazy { buildRetrofit("https://itunes.apple.com/").create(ItunesApi::class.java) }
    private val openLibraryApi: OpenLibraryApi by lazy { buildRetrofit("https://openlibrary.org/").create(OpenLibraryApi::class.java) }
    private val cheapSharkApi: CheapSharkApi by lazy { buildRetrofit("https://www.cheapshark.com/api/1.0/").create(CheapSharkApi::class.java) }
    private val freeToGameApi: FreeToGameApi by lazy { buildRetrofit("https://www.freetogame.com/api/").create(FreeToGameApi::class.java) }

    private val searchCache = object : LinkedHashMap<String, List<MediaItem>>(CACHE_MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<MediaItem>>?): Boolean =
            size > CACHE_MAX_ENTRIES
    }

    @Volatile
    private var storeNamesMap: Map<String, String> = defaultStoreMap()

    val isTmdbConfigured: Boolean
        get() {
            val key = BuildConfig.TMDB_API_KEY.trim()
            return key.isNotEmpty() && !key.equals("OPTIONAL_TMDB_API_KEY", ignoreCase = true)
        }

    suspend fun loadTrendingCatalog(
        filterType: MediaType?,
        regionCode: String
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val cacheKey = "trending_${filterType?.name ?: "ALL"}_$regionCode"
        synchronized(searchCache) {
            searchCache[cacheKey]?.let { return@withContext it }
        }

        val results = coroutineScope {
            val moviesDeferred = if (filterType == null || filterType == MediaType.MOVIE) {
                async { safeCall("movies_trending") { fetchTrendingMovies(regionCode) } }
            } else null

            val seriesDeferred = if (filterType == null || filterType == MediaType.SERIES) {
                async { safeCall("series_trending") { fetchTrendingSeries(regionCode) } }
            } else null

            val booksDeferred = if (filterType == null || filterType == MediaType.BOOK) {
                async { safeCall("books_trending") { searchBooks("science fiction bestseller") } }
            } else null

            val musicDeferred = if (filterType == null || filterType == MediaType.MUSIC) {
                async { safeCall("music_trending") { searchMusic("soundtrack album", regionCode) } }
            } else null

            val gamesDeferred = if (filterType == null || filterType == MediaType.GAME) {
                async { safeCall("games_trending") { fetchTrendingGames() } }
            } else null

            buildList {
                moviesDeferred?.await()?.let { addAll(it) }
                seriesDeferred?.await()?.let { addAll(it) }
                booksDeferred?.await()?.let { addAll(it) }
                musicDeferred?.await()?.let { addAll(it) }
                gamesDeferred?.await()?.let { addAll(it) }
            }.distinctBy { it.id }
        }

        if (results.isNotEmpty()) {
            synchronized(searchCache) { searchCache[cacheKey] = results }
        }
        results
    }

    suspend fun searchCatalog(
        query: String,
        filterType: MediaType?,
        regionCode: String
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext loadTrendingCatalog(filterType, regionCode)

        val cacheKey = "search_${filterType?.name ?: "ALL"}_${regionCode}_${trimmed.lowercase()}"
        synchronized(searchCache) {
            searchCache[cacheKey]?.let { return@withContext it }
        }

        val results = coroutineScope {
            val moviesDeferred = if (filterType == null || filterType == MediaType.MOVIE) {
                async { safeCall("movies_search") { searchMovies(trimmed, regionCode) } }
            } else null

            val seriesDeferred = if (filterType == null || filterType == MediaType.SERIES) {
                async { safeCall("series_search") { searchSeries(trimmed, regionCode) } }
            } else null

            val booksDeferred = if (filterType == null || filterType == MediaType.BOOK) {
                async { safeCall("books_search") { searchBooks(trimmed) } }
            } else null

            val musicDeferred = if (filterType == null || filterType == MediaType.MUSIC) {
                async { safeCall("music_search") { searchMusic(trimmed, regionCode) } }
            } else null

            val gamesDeferred = if (filterType == null || filterType == MediaType.GAME) {
                async { safeCall("games_search") { searchGames(trimmed) } }
            } else null

            buildList {
                moviesDeferred?.await()?.let { addAll(it) }
                seriesDeferred?.await()?.let { addAll(it) }
                booksDeferred?.await()?.let { addAll(it) }
                musicDeferred?.await()?.let { addAll(it) }
                gamesDeferred?.await()?.let { addAll(it) }
            }.distinctBy { it.id }
        }

        if (results.isNotEmpty()) {
            synchronized(searchCache) { searchCache[cacheKey] = results }
        }
        results
    }

    suspend fun enrichItemDetails(item: MediaItem, regionCode: String): MediaItem = withContext(Dispatchers.IO) {
        if (!isTmdbConfigured) return@withContext item
        if (!item.id.startsWith("tmdb_movie_") && !item.id.startsWith("tmdb_tv_")) {
            return@withContext item
        }
        val tmdbId = item.id.substringAfterLast("_").toIntOrNull() ?: return@withContext item
        val pathType = if (item.mediaType == MediaType.SERIES) "tv" else "movie"
        val apiKey = BuildConfig.TMDB_API_KEY.trim()

        coroutineScope {
            val providersDef = async {
                safeCallNullable("tmdb_providers") {
                    tmdbApi.getWatchProviders(pathType, tmdbId, apiKey)
                }
            }
            val videosDef = async {
                safeCallNullable("tmdb_videos") {
                    tmdbApi.getVideos(pathType, tmdbId, apiKey, language = "es-ES")
                }
            }

            val providersResp = providersDef.await()
            val videosResp = videosDef.await()

            val countryData = providersResp?.results?.get(regionCode.uppercase())
                ?: providersResp?.results?.get("ES")
                ?: providersResp?.results?.get("US")

            val resolvedProviders = buildList {
                countryData?.flatrate?.forEach { p ->
                    add(
                        PlatformAvailability(
                            name = p.providerName,
                            accessType = AccessType.SUBSCRIPTION,
                            deepLinkUrl = countryData.link,
                            logoUrl = p.logoPath?.let { "https://image.tmdb.org/t/p/w92$it" }
                        )
                    )
                }
                countryData?.free?.forEach { p ->
                    add(
                        PlatformAvailability(
                            name = p.providerName,
                            accessType = AccessType.FREE,
                            deepLinkUrl = countryData.link,
                            logoUrl = p.logoPath?.let { "https://image.tmdb.org/t/p/w92$it" }
                        )
                    )
                }
                countryData?.rent?.forEach { p ->
                    add(
                        PlatformAvailability(
                            name = p.providerName,
                            accessType = AccessType.RENT,
                            deepLinkUrl = countryData.link,
                            logoUrl = p.logoPath?.let { "https://image.tmdb.org/t/p/w92$it" }
                        )
                    )
                }
                countryData?.buy?.forEach { p ->
                    add(
                        PlatformAvailability(
                            name = p.providerName,
                            accessType = AccessType.BUY,
                            deepLinkUrl = countryData.link,
                            logoUrl = p.logoPath?.let { "https://image.tmdb.org/t/p/w92$it" }
                        )
                    )
                }
            }.distinctBy { "${it.name}_${it.accessType.name}" }

            val youtubeVideo = videosResp?.results
                ?.sortedWith(
                    compareByDescending<TmdbVideoDto> { it.type == "Trailer" }
                        .thenByDescending { it.official == true }
                )
                ?.firstOrNull { it.site.equals("YouTube", ignoreCase = true) && !it.key.isNullOrBlank() }

            val resolvedTrailer = youtubeVideo?.key?.let { "https://www.youtube.com/watch?v=$it" }
                ?: item.trailerUrl.ifBlank { buildYouTubeSearchTrailerUrl(item.title, item.mediaType) }

            item.copy(
                availability = if (resolvedProviders.isNotEmpty()) resolvedProviders else item.availability,
                trailerUrl = resolvedTrailer
            )
        }
    }

    suspend fun loadReleasesFeed(regionCode: String): List<ReleaseEvent> = withContext(Dispatchers.IO) {
        coroutineScope {
            val tmdbMoviesDef = async {
                if (isTmdbConfigured) {
                    safeCall("tmdb_upcoming") {
                        val resp = tmdbApi.getUpcomingMovies(
                            apiKey = BuildConfig.TMDB_API_KEY.trim(),
                            region = regionCode.uppercase()
                        )
                        resp.results.take(10).map { dto ->
                            val item = mapTmdbDto(dto, MediaType.MOVIE)
                            ReleaseEvent(
                                mediaItem = item,
                                releaseDateLabel = dto.releaseDate?.ifBlank { "Próximamente" } ?: "Próximamente",
                                platformBadge = "Cines y Streaming",
                                isUpcoming = true
                            )
                        }
                    }
                } else emptyList()
            }

            val tvWebScheduleDef = async {
                safeCall("tvmaze_web_schedule") {
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val episodes = tvMazeApi.getWebSchedule(today)
                    episodes.mapNotNull { ep ->
                        val show = ep.embedded?.show ?: return@mapNotNull null
                        val channel = show.webChannel?.name ?: show.network?.name ?: "Streaming"
                        val item = mapTvMazeShow(show)
                        ReleaseEvent(
                            mediaItem = item.copy(releaseDateLabel = ep.airdate ?: today),
                            releaseDateLabel = ep.airdate ?: "Estreno hoy",
                            platformBadge = channel,
                            isUpcoming = true
                        )
                    }.distinctBy { it.mediaItem.id }.take(12)
                }
            }

            val gamesDef = async {
                safeCall("games_releases") {
                    freeToGameApi.getGames(sortBy = "release-date").take(8).map { g ->
                        val item = mapFreeToGame(g)
                        ReleaseEvent(
                            mediaItem = item,
                            releaseDateLabel = g.releaseDate.ifBlank { "Reciente" },
                            platformBadge = g.platform.ifBlank { "PC" },
                            isUpcoming = false
                        )
                    }
                }
            }

            val itunesMoviesDef = async {
                if (!isTmdbConfigured) {
                    safeCall("itunes_new_movies") {
                        searchMovies("2025", regionCode).take(6).map { movie ->
                            ReleaseEvent(
                                mediaItem = movie,
                                releaseDateLabel = movie.releaseDateLabel.ifBlank { movie.releaseYear },
                                platformBadge = movie.platformNames.firstOrNull() ?: "Apple TV",
                                isUpcoming = false
                            )
                        }
                    }
                } else emptyList()
            }

            buildList {
                addAll(tmdbMoviesDef.await())
                addAll(tvWebScheduleDef.await())
                addAll(itunesMoviesDef.await())
                addAll(gamesDef.await())
            }.distinctBy { it.mediaItem.id }
        }
    }

    // ======================== Private Source Fetchers ========================

    private suspend fun fetchTrendingMovies(regionCode: String): List<MediaItem> {
        if (isTmdbConfigured) {
            val resp = tmdbApi.getTrendingAll(BuildConfig.TMDB_API_KEY.trim())
            val movies = resp.results.filter { it.mediaType == "movie" }.take(14)
            if (movies.isNotEmpty()) {
                return movies.map { mapTmdbDto(it, MediaType.MOVIE) }
            }
        }
        return searchMovies("dune inception interstel", regionCode).ifEmpty {
            searchMovies("cinema", regionCode)
        }
    }

    private suspend fun fetchTrendingSeries(regionCode: String): List<MediaItem> {
        if (isTmdbConfigured) {
            val resp = tmdbApi.getOnTheAirTv(BuildConfig.TMDB_API_KEY.trim())
            val shows = resp.results.take(14)
            if (shows.isNotEmpty()) {
                return shows.map { mapTmdbDto(it, MediaType.SERIES) }
            }
        }
        val shows = tvMazeApi.getShows(page = 0)
        return shows
            .sortedByDescending { it.rating?.average ?: 0.0 }
            .take(14)
            .map { mapTvMazeShow(it) }
    }

    private suspend fun searchMovies(query: String, regionCode: String): List<MediaItem> {
        if (isTmdbConfigured) {
            val resp = tmdbApi.searchMulti(BuildConfig.TMDB_API_KEY.trim(), query)
            val movies = resp.results.filter { it.mediaType == "movie" }.take(14)
            if (movies.isNotEmpty()) return movies.map { mapTmdbDto(it, MediaType.MOVIE) }
        }
        val country = regionCode.lowercase().ifBlank { "es" }
        val resp = itunesApi.search(term = query, media = "movie", country = country, limit = 14)
        return resp.results.mapNotNull { dto ->
            val title = dto.trackName?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val id = "itunes_movie_${dto.trackId ?: title.hashCode()}"
            val artwork = upgradeItunesArtwork(dto.artworkUrl100)
            val year = dto.releaseDate?.take(4).orEmpty()
            val minutes = ((dto.trackTimeMillis ?: 7_200_000L) / 60_000L).toInt().coerceIn(30, 360)
            val platforms = buildList {
                dto.trackRentalPrice?.let { price ->
                    add(
                        PlatformAvailability(
                            name = "Apple TV",
                            accessType = AccessType.RENT,
                            priceLabel = formatPrice(price, dto.currency),
                            deepLinkUrl = dto.trackViewUrl
                        )
                    )
                }
                add(
                    PlatformAvailability(
                        name = "Apple TV",
                        accessType = AccessType.BUY,
                        priceLabel = dto.trackPrice?.let { formatPrice(it, dto.currency) },
                        deepLinkUrl = dto.trackViewUrl
                    )
                )
            }
            MediaItem(
                id = id,
                mediaType = MediaType.MOVIE,
                title = title,
                creator = dto.artistName.orEmpty(),
                overview = dto.longDescription ?: dto.shortDescription ?: "",
                releaseYear = year,
                releaseDateLabel = dto.releaseDate?.take(10).orEmpty(),
                posterUrl = artwork,
                backdropUrl = artwork,
                trailerUrl = dto.previewUrl?.takeIf { it.isNotBlank() }
                    ?: buildYouTubeSearchTrailerUrl(title, MediaType.MOVIE),
                communityRating = 7.6,
                genres = listOfNotNull(dto.primaryGenreName),
                availability = platforms,
                progressTotal = minutes,
                estimatedMinutes = minutes,
                sourceLabel = "iTunes Movies"
            )
        }
    }

    private suspend fun searchSeries(query: String, regionCode: String): List<MediaItem> {
        if (isTmdbConfigured) {
            val resp = tmdbApi.searchMulti(BuildConfig.TMDB_API_KEY.trim(), query)
            val tv = resp.results.filter { it.mediaType == "tv" }.take(14)
            if (tv.isNotEmpty()) return tv.map { mapTmdbDto(it, MediaType.SERIES) }
        }
        return tvMazeApi.searchShows(query).take(14).map { mapTvMazeShow(it.show) }
    }

    private suspend fun searchBooks(query: String): List<MediaItem> {
        val resp = openLibraryApi.searchBooks(query = query, limit = 14)
        return resp.docs.mapNotNull { doc ->
            val title = doc.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rawKey = doc.key?.substringAfterLast("/") ?: title.hashCode().toString()
            val coverUrl = doc.coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg" }.orEmpty()
            val pages = doc.medianPages ?: 320
            val estimatedMinutes = (pages * 1.5).toInt().coerceIn(60, 4000)
            val bookUrl = doc.key?.let { "https://openlibrary.org$it" }
            val availability = buildList {
                if (doc.ebookAccess == "public" || doc.ebookAccess == "borrowable") {
                    add(PlatformAvailability("Open Library", AccessType.FREE, "Lectura digital", bookUrl))
                } else {
                    add(PlatformAvailability("Open Library", AccessType.FREE, "Ficha y préstamo", bookUrl))
                }
                add(PlatformAvailability("Kindle", AccessType.BUY, null, "https://www.amazon.es/s?k=${Uri.encode(title)}&i=digital-text"))
            }
            MediaItem(
                id = "ol_book_$rawKey",
                mediaType = MediaType.BOOK,
                title = title,
                creator = doc.authorName.take(2).joinToString(", "),
                overview = if (doc.subject.isNotEmpty()) {
                    "Temáticas destacadas: ${doc.subject.take(5).joinToString(" · ")}."
                } else {
                    "Obra disponible en el catálogo internacional de Open Library."
                },
                releaseYear = doc.firstPublishYear?.toString().orEmpty(),
                releaseDateLabel = doc.firstPublishYear?.toString().orEmpty(),
                posterUrl = coverUrl,
                backdropUrl = coverUrl,
                trailerUrl = buildYouTubeSearchTrailerUrl("$title book review", MediaType.BOOK),
                communityRating = ((doc.ratingsAverage ?: 4.0) * 2.0).coerceIn(0.0, 10.0),
                genres = doc.subject.take(4),
                availability = availability,
                progressTotal = pages,
                estimatedMinutes = estimatedMinutes,
                sourceLabel = "Open Library"
            )
        }
    }

    private suspend fun searchMusic(query: String, regionCode: String): List<MediaItem> {
        val country = regionCode.lowercase().ifBlank { "es" }
        val resp = itunesApi.search(term = query, media = "music", entity = "album", country = country, limit = 14)
        return resp.results.mapNotNull { dto ->
            val title = (dto.collectionName ?: dto.trackName)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val artist = dto.artistName.orEmpty()
            val id = "itunes_music_${dto.collectionId ?: dto.trackId ?: title.hashCode()}"
            val artwork = upgradeItunesArtwork(dto.artworkUrl100)
            val tracks = dto.trackCount ?: 12
            val availability = listOf(
                PlatformAvailability(
                    name = "Apple Music",
                    accessType = AccessType.SUBSCRIPTION,
                    priceLabel = dto.collectionPrice?.let { formatPrice(it, dto.currency) },
                    deepLinkUrl = dto.collectionViewUrl ?: dto.trackViewUrl
                ),
                PlatformAvailability(
                    name = "Spotify",
                    accessType = AccessType.SUBSCRIPTION,
                    deepLinkUrl = "https://open.spotify.com/search/${Uri.encode("$title $artist")}"
                ),
                PlatformAvailability(
                    name = "YouTube Music",
                    accessType = AccessType.FREE,
                    deepLinkUrl = "https://music.youtube.com/search?q=${Uri.encode("$title $artist")}"
                )
            )
            MediaItem(
                id = id,
                mediaType = MediaType.MUSIC,
                title = title,
                creator = artist,
                overview = "Álbum de $artist · $tracks pistas${dto.primaryGenreName?.let { " · $it" }.orEmpty()}.",
                releaseYear = dto.releaseDate?.take(4).orEmpty(),
                releaseDateLabel = dto.releaseDate?.take(10).orEmpty(),
                posterUrl = artwork,
                backdropUrl = artwork,
                trailerUrl = buildYouTubeSearchTrailerUrl("$artist $title official audio", MediaType.MUSIC),
                communityRating = 8.1,
                genres = listOfNotNull(dto.primaryGenreName),
                availability = availability,
                progressTotal = tracks,
                estimatedMinutes = (tracks * 4).coerceIn(20, 180),
                sourceLabel = "iTunes Music"
            )
        }
    }

    private suspend fun fetchTrendingGames(): List<MediaItem> {
        ensureStoresLoaded()
        val deals = safeCall("cheapshark_top") { cheapSharkApi.getDeals(pageSize = 10, sortBy = "Metacritic") }
        val freeGames = safeCall("freetogame_top") { freeToGameApi.getGames(sortBy = "popularity").take(6) }
        return buildList {
            addAll(deals.map { mapCheapSharkDeal(it) })
            addAll(freeGames.map { mapFreeToGame(it) })
        }.distinctBy { it.id }
    }

    private suspend fun searchGames(query: String): List<MediaItem> {
        ensureStoresLoaded()
        val deals = safeCall("cheapshark_search") {
            cheapSharkApi.getDeals(pageSize = 14, sortBy = "Savings", title = query)
        }
        val freeMatches = safeCall("freetogame_search") {
            freeToGameApi.getGames(sortBy = "popularity")
                .filter { it.title.contains(query, ignoreCase = true) || it.genre.contains(query, ignoreCase = true) }
                .take(6)
        }
        return buildList {
            addAll(deals.map { mapCheapSharkDeal(it) })
            addAll(freeMatches.map { mapFreeToGame(it) })
        }.distinctBy { it.id }
    }

    private suspend fun ensureStoresLoaded() {
        if (storeNamesMap.size > 10) return
        val stores = safeCall("cheapshark_stores") { cheapSharkApi.getStores() }
        if (stores.isNotEmpty()) {
            storeNamesMap = stores.associate { it.storeID to it.storeName }
        }
    }

    private fun mapTmdbDto(dto: TmdbMediaDto, forcedType: MediaType): MediaItem {
        val title = (dto.title ?: dto.name).orEmpty().ifBlank { "Sin título" }
        val date = dto.releaseDate ?: dto.firstAirDate ?: ""
        val prefix = if (forcedType == MediaType.SERIES) "tmdb_tv" else "tmdb_movie"
        val poster = dto.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }.orEmpty()
        val backdrop = dto.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" } ?: poster
        return MediaItem(
            id = "${prefix}_${dto.id}",
            mediaType = forcedType,
            title = title,
            creator = if (forcedType == MediaType.SERIES) "Serie · TMDB" else "Cine · TMDB",
            overview = dto.overview.orEmpty(),
            releaseYear = date.take(4),
            releaseDateLabel = date,
            posterUrl = poster,
            backdropUrl = backdrop,
            trailerUrl = buildYouTubeSearchTrailerUrl(title, forcedType),
            communityRating = dto.voteAverage ?: 0.0,
            genres = dto.genreIds.mapNotNull { tmdbGenreName(it) }.take(4),
            availability = emptyList(),
            progressTotal = if (forcedType == MediaType.SERIES) 10 else 120,
            estimatedMinutes = forcedType.defaultMinutes,
            sourceLabel = "TMDB"
        )
    }

    private fun mapTvMazeShow(show: TvMazeShowDto): MediaItem {
        val cleanOverview = show.summary
            ?.replace(Regex("<[^>]*>"), "")
            ?.replace("&amp;", "&")
            ?.replace("&quot;", "\"")
            ?.trim()
            .orEmpty()
        val channelName = show.webChannel?.name ?: show.network?.name
        val availability = buildList {
            if (!channelName.isNullOrBlank()) {
                add(
                    PlatformAvailability(
                        name = normalizePlatformName(channelName),
                        accessType = AccessType.SUBSCRIPTION,
                        deepLinkUrl = show.officialSite
                    )
                )
            }
        }
        return MediaItem(
            id = "tvmaze_series_${show.id}",
            mediaType = MediaType.SERIES,
            title = show.name.ifBlank { "Serie" },
            creator = channelName ?: "Televisión y Streaming",
            overview = cleanOverview,
            releaseYear = show.premiered?.take(4).orEmpty(),
            releaseDateLabel = show.premiered.orEmpty(),
            posterUrl = show.image?.original ?: show.image?.medium ?: "",
            backdropUrl = show.image?.original ?: show.image?.medium ?: "",
            trailerUrl = buildYouTubeSearchTrailerUrl(show.name, MediaType.SERIES),
            communityRating = show.rating?.average ?: 7.5,
            genres = show.genres.take(4),
            availability = availability,
            progressTotal = 10,
            estimatedMinutes = ((show.averageRuntime ?: show.runtime ?: 45) * 10).coerceIn(120, 3000),
            sourceLabel = "TVMaze"
        )
    }

    private fun mapCheapSharkDeal(deal: CheapSharkDealDto): MediaItem {
        val storeName = storeNamesMap[deal.storeID] ?: "Steam"
        val score = (deal.metacriticScore?.toDoubleOrNull()?.div(10.0))
            ?: (deal.steamRatingPercent?.toDoubleOrNull()?.div(10.0))
            ?: 7.8
        val priceLabel = deal.salePrice?.let { "$$it" }
        val dealUrl = if (deal.dealID.isNotBlank()) "https://www.cheapshark.com/redirect?dealID=${deal.dealID}" else null
        return MediaItem(
            id = "cs_game_${deal.gameID.ifBlank { deal.title.hashCode().toString() }}",
            mediaType = MediaType.GAME,
            title = deal.title,
            creator = "PC · $storeName",
            overview = "Disponible en $storeName${deal.normalPrice?.let { " (PVP habitual $$it)" }.orEmpty()}${deal.salePrice?.let { " · Oferta actual $$it" }.orEmpty()}.",
            releaseYear = "",
            releaseDateLabel = "Disponible",
            posterUrl = deal.thumb.orEmpty(),
            backdropUrl = deal.thumb.orEmpty(),
            trailerUrl = buildYouTubeSearchTrailerUrl(deal.title, MediaType.GAME),
            communityRating = score.coerceIn(0.0, 10.0),
            genres = listOf("Videojuego", "PC"),
            availability = listOf(
                PlatformAvailability(
                    name = normalizePlatformName(storeName),
                    accessType = AccessType.BUY,
                    priceLabel = priceLabel,
                    deepLinkUrl = dealUrl
                )
            ),
            progressTotal = 20,
            estimatedMinutes = 900,
            sourceLabel = "CheapShark"
        )
    }

    private fun mapFreeToGame(game: FreeToGameDto): MediaItem = MediaItem(
        id = "ftg_game_${game.id}",
        mediaType = MediaType.GAME,
        title = game.title,
        creator = game.developer.ifBlank { game.publisher },
        overview = game.shortDescription,
        releaseYear = game.releaseDate.take(4),
        releaseDateLabel = game.releaseDate,
        posterUrl = game.thumbnail,
        backdropUrl = game.thumbnail,
        trailerUrl = buildYouTubeSearchTrailerUrl(game.title, MediaType.GAME),
        communityRating = 7.9,
        genres = listOfNotNull(game.genre.takeIf { it.isNotBlank() }, game.platform.takeIf { it.isNotBlank() }),
        availability = listOf(
            PlatformAvailability(
                name = if (game.platform.contains("PC", ignoreCase = true)) "Steam" else game.platform.ifBlank { "PC" },
                accessType = AccessType.FREE,
                priceLabel = "Free-to-Play",
                deepLinkUrl = game.gameUrl
            )
        ),
        progressTotal = 15,
        estimatedMinutes = 600,
        sourceLabel = "FreeToGame"
    )

    private suspend fun <T> safeCall(label: String, block: suspend () -> List<T>): List<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Source $label failed: ${e.message}")
        emptyList()
    }

    private suspend fun <T> safeCallNullable(label: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Source $label failed: ${e.message}")
        null
    }

    private fun upgradeItunesArtwork(url: String?): String =
        url?.replace("100x100bb", "600x600bb")
            ?.replace("100x100", "600x600")
            .orEmpty()

    private fun formatPrice(price: Double, currency: String?): String {
        val symbol = when (currency?.uppercase()) {
            "EUR" -> "€"
            "USD" -> "$"
            else -> currency ?: "€"
        }
        return String.format(Locale.US, "%.2f %s", price, symbol)
    }

    private fun normalizePlatformName(raw: String): String = when {
        raw.contains("HBO", ignoreCase = true) -> "Max"
        raw.contains("Amazon", ignoreCase = true) || raw.contains("Prime", ignoreCase = true) -> "Prime Video"
        raw.contains("Apple TV", ignoreCase = true) -> "Apple TV+"
        raw.contains("Disney", ignoreCase = true) -> "Disney+"
        raw.contains("Epic", ignoreCase = true) -> "Epic Games"
        else -> raw
    }

    private fun defaultStoreMap(): Map<String, String> = mapOf(
        "1" to "Steam",
        "2" to "GamersGate",
        "3" to "GreenManGaming",
        "7" to "GOG",
        "8" to "EA App",
        "11" to "Humble Store",
        "15" to "Fanatical",
        "25" to "Epic Games"
    )

    private fun tmdbGenreName(id: Int): String? = when (id) {
        28 -> "Acción"
        12 -> "Aventura"
        16 -> "Animación"
        35 -> "Comedia"
        80 -> "Crimen"
        99 -> "Documental"
        18 -> "Drama"
        10751 -> "Familia"
        14 -> "Fantasía"
        36 -> "Historia"
        27 -> "Terror"
        10402 -> "Música"
        9648 -> "Misterio"
        10749 -> "Romance"
        878, 10765 -> "Ciencia Ficción"
        53 -> "Thriller"
        10752 -> "Bélica"
        10759 -> "Acción y Aventura"
        else -> null
    }

    companion object {
        fun buildYouTubeSearchTrailerUrl(title: String, mediaType: MediaType): String {
            val suffix = when (mediaType) {
                MediaType.MOVIE, MediaType.SERIES -> "official trailer"
                MediaType.GAME -> "official game trailer"
                MediaType.MUSIC -> "official album"
                MediaType.BOOK -> "book trailer review"
            }
            return "https://www.youtube.com/results?search_query=${Uri.encode("$title $suffix")}"
        }
    }
}
