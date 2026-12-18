package com.burixer85.minevera.scan.data

import com.burixer85.minevera.core.data.local.dao.ProductCacheDao
import com.burixer85.minevera.core.data.local.entity.ProductCacheEntity
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.scan.domain.ProductInfo
import com.burixer85.minevera.scan.domain.ProductLookup
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

class OpenFoodFactsProductLookup @Inject constructor(
    private val client: HttpClient,
    private val cache: ProductCacheDao,
    @Named(USER_AGENT) private val userAgent: String,
) : ProductLookup {

    override suspend fun lookup(barcode: String): ProductInfo? {
        val cached = cache.get(barcode)?.toInfo()
        if (cached?.name != null) return cached
        // Products often reach Open Food Facts before their name does: one without it is asked for again.
        val info = withTimeoutOrNull(TIMEOUT_MS) { fetch(barcode) } ?: return cached
        cache.put(info.toEntity())
        return info
    }

    private suspend fun fetch(barcode: String): ProductInfo? = try {
        val response = client.get("$BASE_URL/$barcode") {
            parameter("fields", FIELDS)
            header(HttpHeaders.UserAgent, userAgent)
        }
        val body = if (response.status.isSuccess() || response.status.value == 404) response.bodyAsText() else null
        body?.let { json.decodeFromString<OffProductResponse>(it) }
            ?.takeIf { it.status == 1 }
            ?.product
            ?.toInfo(barcode)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun OffProduct.toInfo(barcode: String) = ProductInfo(
        barcode = barcode,
        name = (productNameEs?.takeIf { it.isNotBlank() } ?: productName)?.trim()?.takeIf { it.isNotEmpty() },
        brand = brands?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
        packageSize = quantity?.trim()?.takeIf { it.isNotEmpty() },
        imageUrl = imageUrl,
        emoji = categoryEmoji(categoriesTags),
        suggestedLocation = suggestedLocation(categoriesTags),
    )

    private fun ProductCacheEntity.toInfo() = ProductInfo(
        barcode = barcode, name = name, brand = brand, packageSize = packageSize,
        imageUrl = imageUrl, emoji = emoji, suggestedLocation = suggestedLocation,
    )

    private fun ProductInfo.toEntity() = ProductCacheEntity(
        barcode = barcode, name = name, brand = brand, packageSize = packageSize,
        imageUrl = imageUrl, emoji = emoji, suggestedLocation = suggestedLocation,
    )

    companion object {
        const val USER_AGENT = "off_user_agent"
        private const val BASE_URL = "https://world.openfoodfacts.org/api/v2/product"
        private const val FIELDS =
            "product_name,product_name_es,brands,quantity,image_front_small_url,categories_tags"
        private const val TIMEOUT_MS = 5_000L
        private val json = Json { ignoreUnknownKeys = true }
    }
}
