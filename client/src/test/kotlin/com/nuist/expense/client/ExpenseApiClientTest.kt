package com.nuist.expense.client

import com.nuist.expense.common.dto.CreateExpenseRequest
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExpenseApiClientTest {

    private val expenseJson = """
        [{"id":1,"description":"Lunch","amount":"12.50","category":"Food","date":"2026-12-01","note":"","createdAt":"2026-12-01T09:00:00Z"}]
    """.trimIndent()

    @Test
    fun `list parses response and requests the expenses path`() = runTest {
        var requestedPath = ""
        val client = mockClient { request ->
            requestedPath = request.url.encodedPath
            respond(expenseJson, HttpStatusCode.OK, jsonHeaders())
        }

        val expenses = client.listExpenses(null, null)

        assertEquals("/api/expenses", requestedPath)
        assertEquals(1, expenses.size)
        assertEquals("Lunch", expenses.single().description)
        client.close()
    }

    @Test
    fun `create posts to expenses and returns stored expense`() = runTest {
        val busJson = """{"id":2,"description":"Bus","amount":"3.00","category":"Transport",""" +
            """"date":"2026-12-06","note":"","createdAt":"2026-12-06T10:00:00Z"}"""
        val client = mockClient {
            respond(busJson, HttpStatusCode.Created, jsonHeaders())
        }

        val created = client.createExpense(CreateExpenseRequest("Bus", "3.00", "Transport"))
        assertEquals(2L, created.id)
        client.close()
    }

    @Test
    fun `server error is translated to unavailable exception`() = runTest {
        val client = mockClient { respond("", HttpStatusCode.ServiceUnavailable) }

        val error = runCatching { client.listExpenses(null, null) }.exceptionOrNull()
        assertEquals(ServiceUnavailableException::class, error?.let { it::class })
        client.close()
    }

    @Test
    fun `client error is translated to request exception with status`() = runTest {
        val client = mockClient {
            respond("""{"error":"VALIDATION_ERROR","message":"bad"}""", HttpStatusCode.BadRequest, jsonHeaders())
        }

        val error = runCatching { client.listExpenses(null, null) }.exceptionOrNull()
        assertEquals(ApiRequestException::class, error?.let { it::class })
        assertEquals(400, (error as ApiRequestException).status)
        client.close()
    }

    private fun mockClient(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): ExpenseApiClient {
        val engine = MockEngine(handler)
        val httpClient = HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        return ExpenseApiClient(httpClient, "http://test")
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, "application/json")
}
