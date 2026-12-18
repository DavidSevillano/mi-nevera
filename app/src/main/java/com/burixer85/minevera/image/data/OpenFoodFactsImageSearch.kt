package com.burixer85.minevera.image.data

import com.burixer85.minevera.image.domain.ImageSearch
import com.burixer85.minevera.scan.data.OpenFoodFactsProductLookup
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

/** Front photos of the products sold in Spain whose name matches the search, from Open Food Facts. */
class OpenFoodFactsImageSearch @Inject constructor(
    private val client: HttpClient,
    @Named(OpenFoodFactsProductLookup.USER_AGENT) private val userAgent: String,
) : ImageSearch {

    override suspend fun search(query: String): List<String> {
        val words = query.replace(QUERY_SYMBOLS, " ").split(" ").filter(String::isNotBlank)
        if (words.isEmpty()) return emptyList()
        return withTimeoutOrNull(TIMEOUT_MS) { searchShorterUntilFound(words) }.orEmpty()
    }

    // Every word must match, so a long name like "Cerveza Mahou cinco estrellas" may find nothing
    // while "Cerveza Mahou" finds plenty: drop words from the end until something shows up.
    private suspend fun searchShorterUntilFound(words: List<String>): List<String> {
        for (count in (words.size downTo 1).take(MAX_TRIES)) {
            val photos = fetch(words.take(count).joinToString(" "))
            if (photos.isNotEmpty()) return photos
        }
        return emptyList()
    }

    private suspend fun fetch(terms: String): List<String> = try {
        val response = client.get(SEARCH_URL) {
            parameter("q", "$terms $SOLD_IN_SPAIN")
            parameter("langs", "es")
            parameter("page_size", PAGE_SIZE)
            parameter("fields", "image_front_small_url")
            header(HttpHeaders.UserAgent, userAgent)
        }
        if (!response.status.isSuccess()) {
            emptyList()
        } else {
            json.decodeFromString<SearchResponse>(response.bodyAsText()).hits
                .mapNotNull { it.imageUrl?.takeIf(String::isNotBlank) }
                .distinct()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    @Serializable
    private data class SearchResponse(val hits: List<SearchProduct> = emptyList())

    @Serializable
    private data class SearchProduct(@SerialName("image_front_small_url") val imageUrl: String? = null)

    private companion object {
        const val SEARCH_URL = "https://search.openfoodfacts.org/search"
        const val SOLD_IN_SPAIN = "countries:\"en:spain\""
        const val PAGE_SIZE = 24
        const val MAX_TRIES = 3
        const val TIMEOUT_MS = 8_000L
        // Characters with a meaning in the search syntax: typed by the person, they would break the query.
        val QUERY_SYMBOLS = Regex("""[+\-!(){}\[\]^"~*?:\\/&|]""")
        val json = Json { ignoreUnknownKeys = true }
    }
}
