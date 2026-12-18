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
        val terms = query.trim()
        if (terms.isEmpty()) return emptyList()
        return withTimeoutOrNull(TIMEOUT_MS) { fetch(terms) }.orEmpty()
    }

    private suspend fun fetch(terms: String): List<String> = try {
        val response = client.get(SEARCH_URL) {
            parameter("search_terms", terms)
            parameter("search_simple", 1)
            parameter("json", 1)
            parameter("page_size", PAGE_SIZE)
            parameter("fields", "image_front_small_url")
            header(HttpHeaders.UserAgent, userAgent)
        }
        if (!response.status.isSuccess()) {
            emptyList()
        } else {
            json.decodeFromString<SearchResponse>(response.bodyAsText()).products
                .mapNotNull { it.imageUrl?.takeIf(String::isNotBlank) }
                .distinct()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    @Serializable
    private data class SearchResponse(val products: List<SearchProduct> = emptyList())

    @Serializable
    private data class SearchProduct(@SerialName("image_front_small_url") val imageUrl: String? = null)

    private companion object {
        const val SEARCH_URL = "https://es.openfoodfacts.org/cgi/search.pl"
        const val PAGE_SIZE = 24
        const val TIMEOUT_MS = 8_000L
        val json = Json { ignoreUnknownKeys = true }
    }
}
