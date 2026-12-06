package com.nuist.expense.client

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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CliEndToEndTest {

    private val expenseJson = """
        [{"id":1,"description":"Lunch","amount":"12.50","category":"Food","date":"2026-12-01","note":"","createdAt":"2026-12-01T09:00:00Z"}]
    """.trimIndent()

    @Test
    fun `successful invocation exits with code zero`() {
        val code = run(arrayOf("list"), factoryWith { respond(expenseJson, HttpStatusCode.OK, jsonHeaders()) })
        assertEquals(0, code)
    }

    @Test
    fun `help exits with code zero`() {
        assertEquals(0, run(arrayOf("help")) { error("should not build a client for help") })
    }

    @Test
    fun `unavailable service exits with code one instead of crashing`() {
        val code = run(arrayOf("list"), factoryWith { respond("", HttpStatusCode.ServiceUnavailable) })
        assertEquals(1, code)
    }

    @Test
    fun `bad usage exits with code one`() {
        assertEquals(1, run(arrayOf("add", "--description", "x")) { error("should not build a client") })
    }

    private fun factoryWith(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): (String) -> ExpenseApiClient = { baseUrl ->
        val engine = MockEngine(handler)
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) { json() }
        }
        ExpenseApiClient(client, baseUrl)
    }

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, "application/json")
}
