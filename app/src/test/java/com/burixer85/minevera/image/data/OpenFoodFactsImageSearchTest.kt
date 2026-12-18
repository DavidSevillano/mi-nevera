package com.burixer85.minevera.image.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFoodFactsImageSearchTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun TestScope.search(handler: MockRequestHandler) = OpenFoodFactsImageSearch(
        client = HttpClient(
            MockEngine.create {
                dispatcher = StandardTestDispatcher(testScheduler)
                addHandler { request -> requests += request; handler(request) }
            }
        ),
        userAgent = "MiNevera/test",
    )

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun `offers the front photos of products with that name`() = runTest {
        val body = """
            {"count":3,"hits":[
              {"product_name":"Leche entera","image_front_small_url":"https://images.openfoodfacts.org/a.jpg"},
              {"product_name":"Leche entera sin foto"},
              {"product_name":"Leche entera","image_front_small_url":"https://images.openfoodfacts.org/b.jpg"},
              {"product_name":"Repetida","image_front_small_url":"https://images.openfoodfacts.org/a.jpg"}
            ]}
        """.trimIndent()

        val photos = search { respond(body, HttpStatusCode.OK, jsonHeaders) }.search("  leche entera ")

        assertEquals(listOf("https://images.openfoodfacts.org/a.jpg", "https://images.openfoodfacts.org/b.jpg"), photos)
        val url = requests.single().url
        assertEquals("search.openfoodfacts.org", url.host)
        assertEquals("leche entera countries:\"en:spain\"", url.parameters["q"])
        assertEquals("MiNevera/test", requests.single().headers[HttpHeaders.UserAgent])
    }

    @Test
    fun `symbols typed in the search do not break it`() = runTest {
        search { respond("""{"hits":[]}""", HttpStatusCode.OK, jsonHeaders) }.search("Leche: \"La Asturiana\" (1L)")

        assertEquals("Leche La Asturiana 1L countries:\"en:spain\"", requests.first().url.parameters["q"])
    }

    @Test
    fun `a long name with no photos tries again with fewer words`() = runTest {
        val photos = search { request ->
            val body = if (request.url.parameters["q"]!!.startsWith("Cerveza Mahou countries")) {
                """{"hits":[{"image_front_small_url":"https://images.openfoodfacts.org/mahou.jpg"}]}"""
            } else {
                """{"hits":[]}"""
            }
            respond(body, HttpStatusCode.OK, jsonHeaders)
        }.search("Cerveza Mahou cinco estrellas")

        assertEquals(listOf("https://images.openfoodfacts.org/mahou.jpg"), photos)
        assertEquals(
            listOf("Cerveza Mahou cinco estrellas", "Cerveza Mahou cinco", "Cerveza Mahou"),
            requests.map { it.url.parameters["q"]!!.substringBefore(" countries") },
        )
    }

    @Test
    fun `gives up after three tries`() = runTest {
        search { respond("""{"hits":[]}""", HttpStatusCode.OK, jsonHeaders) }.search("uno dos tres cuatro cinco")

        assertEquals(3, requests.size)
    }

    @Test
    fun `no photos when the server fails`() = runTest {
        assertTrue(search { respondError(HttpStatusCode.ServiceUnavailable) }.search("leche").isEmpty())
    }

    @Test
    fun `a blank search asks nothing`() = runTest {
        assertTrue(search { error("no request expected") }.search("  ").isEmpty())
        assertTrue(requests.isEmpty())
    }
}
