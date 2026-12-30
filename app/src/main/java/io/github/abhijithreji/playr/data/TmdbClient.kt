package io.github.abhijithreji.playr.data

import android.util.Log
import io.github.abhijithreji.playr.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.dnsoverhttps.DnsOverHttps
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class TmdbClient {
    suspend fun fetchMetadata(title: LibraryTitle): TitleMetadata? = withContext(Dispatchers.IO) {
        val year = title.videos.firstOrNull()?.parsed?.year
        val results = search(title.displayTitle, title.mediaType)
        val bestMatch = rankAndSelect(results, title.displayTitle, year)
        if (bestMatch != null) return@withContext enrichWithDetails(bestMatch)

        val oppositeType = if (title.mediaType == MediaType.SERIES) MediaType.MOVIE else MediaType.SERIES
        val fallbackResults = search(title.displayTitle, oppositeType)
        rankAndSelect(fallbackResults, title.displayTitle, year)?.let { enrichWithDetails(it) }
    }

    suspend fun enrichWithDetails(metadata: TitleMetadata): TitleMetadata = withContext(Dispatchers.IO) {
        val id = metadata.tmdbId ?: return@withContext metadata
        val type = metadata.mediaType?.takeIf { it == "movie" || it == "tv" } ?: return@withContext metadata
        val apiKey = BuildConfig.TMDB_API_KEY
        val readToken = BuildConfig.TMDB_READ_ACCESS_TOKEN
        if (!hasTmdbAuth(apiKey, readToken)) return@withContext metadata

        runCatching {
            val url = buildDetailsUrl(mediaType = type, tmdbId = id, apiKey = apiKey)
            Log.d(TAG, "Details request: type=$type, id=$id")
            val json = url.openJson(readToken)
            parseDetailsJson(json, metadata)
        }.getOrElse { err ->
            Log.w(TAG, "Details fetch failed for $type/$id: ${err.message}")
            metadata
        }
    }

    private fun rankAndSelect(results: List<TitleMetadata>, query: String, targetYear: Int?): TitleMetadata? {
        if (results.isEmpty()) return null
        val cleanQuery = query.lowercase().trim()
        return results.maxByOrNull { metadata ->
            var score = 0
            val metaTitle = metadata.title.lowercase().trim()
            if (metaTitle == cleanQuery) score += 100
            else if (metaTitle.startsWith(cleanQuery) || cleanQuery.startsWith(metaTitle)) score += 50
            else if (metaTitle.contains(cleanQuery) || cleanQuery.contains(metaTitle)) score += 25

            if (targetYear != null && metadata.year != null) {
                val metaYear = metadata.year.toIntOrNull()
                if (metaYear == targetYear) score += 60
                else if (metaYear != null && Math.abs(metaYear - targetYear) == 1) score += 20
            }
            score
        }
    }

    suspend fun search(queryText: String, mediaType: MediaType): List<TitleMetadata> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TMDB_API_KEY
        val readToken = BuildConfig.TMDB_READ_ACCESS_TOKEN
        if (!hasTmdbAuth(apiKey, readToken)) return@withContext emptyList()
        val endpoint = if (mediaType == MediaType.SERIES) "search/tv" else "search/movie"
        val url = buildSearchUrl(endpoint = endpoint, queryText = queryText, apiKey = apiKey)
        Log.d(TAG, "Auto search request: query='$queryText', mediaType=$mediaType")
        val json = url.openJson(readToken)
        val results = json.optJSONArray("results") ?: return@withContext emptyList()

        val endpointType = if (mediaType == MediaType.SERIES) "tv" else "movie"
        val list = (0 until results.length()).map { index ->
            results.getJSONObject(index).toMetadata(queryText, defaultMediaType = endpointType)
        }
        Log.d(TAG, "Auto search response: query='$queryText', found=${list.size} items")
        list
    }

    suspend fun searchMulti(queryText: String, page: Int = 1): List<TitleMetadata> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TMDB_API_KEY
        val readToken = BuildConfig.TMDB_READ_ACCESS_TOKEN
        if (!hasTmdbAuth(apiKey, readToken)) {
            throw IllegalStateException("TMDB API key or read access token is not configured in local.properties")
        }
        val cleanQuery = queryText.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()

        val url = buildSearchUrl(endpoint = "search/multi", queryText = cleanQuery, page = page, apiKey = apiKey)
        Log.d(TAG, "Manual searchMulti request: query='$cleanQuery', page=$page")

        val json = try {
            url.openJson(readToken)
        } catch (e: Exception) {
            Log.e(TAG, "Manual searchMulti failed for query='$cleanQuery', page=$page: ${e.message}", e)
            throw e
        }
        val results = json.optJSONArray("results") ?: return@withContext emptyList()

        val metadataList = (0 until results.length()).mapNotNull { index ->
            val item = results.getJSONObject(index)
            val type = item.optString("media_type")
            if (type == "person") null else item.toMetadata(cleanQuery)
        }
        Log.d(TAG, "Manual searchMulti response: query='$cleanQuery', page=$page, itemsFound=${metadataList.size}")
        metadataList
    }

    private fun JSONObject.toMetadata(fallbackTitle: String, defaultMediaType: String? = null): TitleMetadata {
        val mediaTitle = optString("title")
            .ifBlank { optString("name") }
            .ifBlank { optString("original_title") }
            .ifBlank { optString("original_name") }
            .ifBlank { fallbackTitle }
        val date = optString("release_date").ifBlank { optString("first_air_date") }
        val posterPath = optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
        val backdropPath = optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
        val genreNames = genreNames(optJSONArray("genre_ids")?.let { ids ->
            (0 until ids.length()).mapNotNull { ids.optInt(it).takeIf { id -> id > 0 } }
        }.orEmpty())
        val rawType = optString("media_type").takeIf { it == "movie" || it == "tv" } ?: defaultMediaType
        val originCode = optJSONArray("origin_country")?.optString(0)?.takeIf { it.isNotBlank() }

        return TitleMetadata(
            title = mediaTitle,
            overview = optString("overview"),
            year = date.takeIf { it.length >= 4 }?.take(4),
            rating = optDouble("vote_average").takeIf { !it.isNaN() && it > 0.0 },
            genres = genreNames,
            posterUrl = posterPath?.let { "$IMAGE_BASE_URL$it" },
            backdropUrl = backdropPath?.let { "$BACKDROP_IMAGE_BASE_URL$it" },
            tmdbId = optInt("id").takeIf { it > 0 },
            mediaType = rawType,
            originCountry = originCode?.let(::countryDisplayName),
            originalLanguage = optString("original_language").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    internal fun parseDetailsJson(json: JSONObject, base: TitleMetadata): TitleMetadata {
        val prodCountry = json.optJSONArray("production_countries")
            ?.optJSONObject(0)
            ?.optString("name")
            ?.takeIf { it.isNotBlank() }
        val originCode = json.optJSONArray("origin_country")
            ?.optString(0)
            ?.takeIf { it.isNotBlank() }
        val country = prodCountry ?: originCode?.let(::countryDisplayName) ?: base.originCountry

        val runtime = json.optInt("runtime").takeIf { it > 0 }
            ?: json.optJSONArray("episode_run_time")?.optInt(0)?.takeIf { it > 0 }
            ?: base.runtimeMinutes
        val seasons = json.optInt("number_of_seasons").takeIf { it > 0 } ?: base.seasonCount
        val episodes = json.optInt("number_of_episodes").takeIf { it > 0 } ?: base.episodeCount
        val tagline = json.optString("tagline").takeIf { it.isNotBlank() && it != "null" } ?: base.tagline
        val status = json.optString("status").takeIf { it.isNotBlank() && it != "null" } ?: base.status
        val origLang = json.optString("original_language").takeIf { it.isNotBlank() && it != "null" } ?: base.originalLanguage
        val detailGenres = json.optJSONArray("genres")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }
            }
        }?.take(4)?.takeIf { it.isNotEmpty() } ?: base.genres

        val creditsObj = json.optJSONObject("credits")
        val combinedPeople = mutableListOf<CastMember>()
        val seenKeys = mutableSetOf<String>()

        fun addMember(name: String, role: String, profilePath: String?) {
            val cleanName = name.trim()
            if (cleanName.isBlank()) return
            val key = "${cleanName.lowercase()}|${role.lowercase()}"
            if (seenKeys.add(key)) {
                combinedPeople.add(
                    CastMember(
                        name = cleanName,
                        role = role.ifBlank { "Cast" },
                        profileUrl = profilePath?.takeIf { it.isNotBlank() && it != "null" }?.let { "$PROFILE_IMAGE_BASE_URL$it" }
                    )
                )
            }
        }

        val crewArray = creditsObj?.optJSONArray("crew")
        if (crewArray != null) {
            for (i in 0 until crewArray.length()) {
                val obj = crewArray.optJSONObject(i) ?: continue
                val job = obj.optString("job")
                if (job == "Director") {
                    addMember(obj.optString("name"), "Director", obj.optString("profile_path"))
                }
            }
        }
        val castArray = creditsObj?.optJSONArray("cast")
        if (castArray != null) {
            for (i in 0 until minOf(castArray.length(), 10)) {
                val obj = castArray.optJSONObject(i) ?: continue
                addMember(obj.optString("name"), obj.optString("character"), obj.optString("profile_path"))
            }
        }
        if (crewArray != null) {
            for (i in 0 until crewArray.length()) {
                if (combinedPeople.size >= 14) break
                val obj = crewArray.optJSONObject(i) ?: continue
                val job = obj.optString("job")
                if (job == "Writer" || job == "Screenplay") {
                    addMember(obj.optString("name"), "Writer", obj.optString("profile_path"))
                }
            }
        }

        return base.copy(
            overview = json.optString("overview").takeIf { it.isNotBlank() } ?: base.overview,
            genres = detailGenres,
            originCountry = country,
            runtimeMinutes = runtime,
            seasonCount = seasons,
            episodeCount = episodes,
            tagline = tagline,
            status = status,
            originalLanguage = origLang,
            cast = combinedPeople.ifEmpty { base.cast }
        )
    }

    private fun countryDisplayName(code: String): String =
        if (code.length == 2) {
            runCatching {
                java.util.Locale.Builder().setRegion(code).build().displayCountry.takeIf { it.isNotBlank() }
            }.getOrNull() ?: code
        } else {
            code
        }

    private fun HttpUrl.openJson(readAccessToken: String): JSONObject {
        val requestBuilder = Request.Builder().url(this).get()
        readAccessToken
            .takeIf { it.isNotBlank() }
            ?.let { requestBuilder.header("Authorization", "Bearer $it") }

        sharedHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            val responseCode = response.code
            if (!response.isSuccessful) {
                val errorMsg = when (responseCode) {
                    429 -> "TMDB rate limit exceeded (HTTP 429). Please try again later."
                    401 -> "Invalid TMDB API key or read access token (HTTP 401)."
                    404 -> "TMDB endpoint not found (HTTP 404)."
                    else -> "TMDB server error ($responseCode)."
                }
                Log.e(TAG, "HTTP error $responseCode: $errorMsg")
                throw IOException(errorMsg)
            }

            val bodyString = response.body?.string() ?: throw IOException("Empty response from TMDB")
            return JSONObject(bodyString)
        }
    }

    private fun genreNames(ids: List<Int>): List<String> =
        ids.mapNotNull { genreMap[it] }.take(4)

    internal companion object {
        const val TAG = "TmdbClient"
        const val BASE_URL = "https://api.themoviedb.org/3"
        const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500"
        const val BACKDROP_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w1280"
        const val PROFILE_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w185"

        internal val sharedHttpClient: OkHttpClient by lazy {
            val bootstrapClient = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            val dns = DnsOverHttps.Builder().client(bootstrapClient)
                .url("https://cloudflare-dns.com/dns-query".toHttpUrl())
                .build()
            bootstrapClient.newBuilder().dns(dns).build()
        }

        internal fun hasTmdbAuth(apiKey: String, readAccessToken: String): Boolean =
            apiKey.isNotBlank() || readAccessToken.isNotBlank()

        internal fun buildDetailsUrl(
            mediaType: String,
            tmdbId: Int,
            apiKey: String = ""
        ): HttpUrl {
            val builder = "$BASE_URL/$mediaType/$tmdbId".toHttpUrl().newBuilder()
                .addQueryParameter("append_to_response", "credits")
            if (apiKey.isNotBlank()) {
                builder.addQueryParameter("api_key", apiKey)
            }
            return builder.build()
        }

        internal fun buildSearchUrl(
            endpoint: String,
            queryText: String,
            page: Int? = null,
            apiKey: String = ""
        ): HttpUrl {
            val builder = "$BASE_URL/$endpoint".toHttpUrl().newBuilder()
                .addQueryParameter("query", queryText)
                .addQueryParameter("include_adult", "false")
            if (page != null) {
                builder.addQueryParameter("page", page.toString())
            }
            if (apiKey.isNotBlank()) {
                builder.addQueryParameter("api_key", apiKey)
            }
            return builder.build()
        }

        val genreMap = mapOf(
            12 to "Adventure",
            14 to "Fantasy",
            16 to "Animation",
            18 to "Drama",
            27 to "Horror",
            28 to "Action",
            35 to "Comedy",
            36 to "History",
            37 to "Western",
            53 to "Thriller",
            80 to "Crime",
            99 to "Documentary",
            878 to "Sci-Fi",
            9648 to "Mystery",
            10402 to "Music",
            10749 to "Romance",
            10751 to "Family",
            10752 to "War",
            10759 to "Action",
            10762 to "Kids",
            10763 to "News",
            10764 to "Reality",
            10765 to "Sci-Fi",
            10766 to "Soap",
            10767 to "Talk",
            10768 to "War"
        )
    }
}
