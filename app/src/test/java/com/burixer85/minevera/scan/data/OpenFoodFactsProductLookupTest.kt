package com.burixer85.minevera.scan.data

import com.burixer85.minevera.core.data.local.dao.ProductCacheDao
import com.burixer85.minevera.core.data.local.entity.ProductCacheEntity
import com.burixer85.minevera.core.domain.model.StorageLocation
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OpenFoodFactsProductLookupTest {

    private val cache = FakeProductCacheDao()
    private val requests = mutableListOf<HttpRequestData>()

    /** The engine runs on the test scheduler so request delays and the 5 s timeout share virtual time. */
    private fun TestScope.lookup(handler: MockRequestHandler) = OpenFoodFactsProductLookup(
        client = HttpClient(
            MockEngine.create {
                dispatcher = StandardTestDispatcher(testScheduler)
                addHandler { request -> requests += request; handler(request) }
            }
        ),
        cache = cache,
        userAgent = USER_AGENT,
    )

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private val yogurtJson = """
        {"code":"8480000123456","status":1,"product":{
          "product_name":"Greek yogurt","product_name_es":"Yogur griego natural",
          "brands":"Hacendado, Mercadona","quantity":"4 x 125 g",
          "image_front_small_url":"https://images.openfoodfacts.org/y.jpg",
          "categories_tags":["en:dairies","en:yogurts"]}}
    """.trimIndent()

    @Test
    fun `maps found product preferring spanish name`() = runTest {
        val info = lookup { respond(yogurtJson, HttpStatusCode.OK, jsonHeaders) }.lookup("8480000123456")!!

        assertEquals("Yogur griego natural", info.name)
        assertEquals("Hacendado", info.brand)
        assertEquals("4 x 125 g", info.packageSize)
        assertEquals("https://images.openfoodfacts.org/y.jpg", info.imageUrl)
        assertEquals("🥣", info.emoji)
        assertEquals(StorageLocation.FRIDGE, info.suggestedLocation)
    }

    @Test
    fun `returns null when status is 0`() = runTest {
        val notFound = """{"code":"1","status":0,"status_verbose":"product not found"}"""
        assertNull(lookup { respond(notFound, HttpStatusCode.NotFound, jsonHeaders) }.lookup("1"))
    }

    @Test
    fun `returns null on network error and does not cache`() = runTest {
        val subject = lookup { throw IOException("offline") }

        assertNull(subject.lookup("8480000123456"))
        assertTrue(cache.stored.isEmpty())
    }

    @Test
    fun `returns null on server error`() = runTest {
        assertNull(lookup { respondError(HttpStatusCode.ServiceUnavailable) }.lookup("8480000123456"))
    }

    @Test
    fun `returns null when the request exceeds 5 seconds`() = runTest {
        val subject = lookup {
            delay(6_000)
            respond(yogurtJson, HttpStatusCode.OK, jsonHeaders)
        }

        assertNull(subject.lookup("8480000123456"))
    }

    @Test
    fun `serves second lookup from cache without network`() = runTest {
        val subject = lookup { respond(yogurtJson, HttpStatusCode.OK, jsonHeaders) }

        subject.lookup("8480000123456")
        val second = subject.lookup("8480000123456")

        assertEquals("Yogur griego natural", second?.name)
        assertEquals(1, requests.size)
    }

    private val namelessJson = """
        {"code":"8480000123456","status":1,"product":{"brands":"Hacendado","categories_tags":["en:yogurts"]}}
    """.trimIndent()

    @Test
    fun `a product with no name yet is asked again next time`() = runTest {
        var answer = namelessJson
        val subject = lookup { respond(answer, HttpStatusCode.OK, jsonHeaders) }
        assertNull(subject.lookup("8480000123456")!!.name)

        answer = yogurtJson
        val second = subject.lookup("8480000123456")

        assertEquals("Yogur griego natural", second?.name)
        assertEquals(2, requests.size)
    }

    @Test
    fun `a product with no name is still known when offline`() = runTest {
        var offline = false
        val subject = lookup { if (offline) throw IOException("offline") else respond(namelessJson, HttpStatusCode.OK, jsonHeaders) }
        subject.lookup("8480000123456")

        offline = true

        assertEquals("Hacendado", subject.lookup("8480000123456")?.brand)
    }

    @Test
    fun `sends identifying user agent`() = runTest {
        lookup { respond(yogurtJson, HttpStatusCode.OK, jsonHeaders) }.lookup("8480000123456")

        val userAgent = requests.single().headers[HttpHeaders.UserAgent]!!
        assertTrue(userAgent.startsWith("MiNevera/"))
        assertTrue(userAgent.contains("https://github.com/DavidSevillano/mi-nevera"))
    }

    @Test
    fun `frozen category suggests freezer`() = runTest {
        val pizza = """{"code":"2","status":1,"product":{"product_name":"Pizza 4 quesos",
            "categories_tags":["en:frozen-foods","en:pizzas"]}}"""

        val info = lookup { respond(pizza, HttpStatusCode.OK, jsonHeaders) }.lookup("2")!!

        assertEquals(StorageLocation.FREEZER, info.suggestedLocation)
        assertEquals("🍕", info.emoji)
    }

    private class FakeProductCacheDao : ProductCacheDao {
        val stored = mutableMapOf<String, ProductCacheEntity>()
        override suspend fun get(barcode: String) = stored[barcode]
        override suspend fun put(entity: ProductCacheEntity) {
            stored[entity.barcode] = entity
        }
    }

    private companion object {
        const val USER_AGENT = "MiNevera/1.0.0 (https://github.com/DavidSevillano/mi-nevera)"
    }
}
