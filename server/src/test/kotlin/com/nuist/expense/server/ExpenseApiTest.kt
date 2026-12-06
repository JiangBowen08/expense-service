package com.nuist.expense.server

import com.nuist.expense.common.dto.ExpenseDto
import com.nuist.expense.common.error.ApiErrorCode
import com.nuist.expense.common.error.ErrorResponse
import com.nuist.expense.server.module
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExpenseApiTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun test(block: suspend (HttpClient, FakeExpenseRepository) -> Unit) = testApplication {
        val repository = FakeExpenseRepository()
        application { module(repository) }
        block(client, repository)
    }

    @Test
    fun `empty list returns 200`() = test { client, _ ->
        val response = client.get("/api/expenses")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("[]", response.bodyAsText())
    }

    @Test
    fun `create returns 201 with the stored expense`() = test { client, _ ->
        val response = client.post("/api/expenses") {
            jsonHeader()
            setBody("""{"description":"Lunch","amount":"12.50","category":"Food"}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
        val created = json.decodeFromString<ExpenseDto>(response.bodyAsText())
        assertEquals(1L, created.id)
    }

    @Test
    fun `invalid create returns 400 error contract`() = test { client, _ ->
        val response = client.post("/api/expenses") {
            jsonHeader()
            setBody("""{"description":"","amount":"12.50","category":"Food"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = json.decodeFromString<ErrorResponse>(response.bodyAsText())
        assertEquals(ApiErrorCode.VALIDATION_ERROR, error.error)
        assertEquals("description", error.field)
    }

    @Test
    fun `malformed json returns 400 bad request`() = test { client, _ ->
        val response = client.post("/api/expenses") {
            jsonHeader()
            setBody("{not-json")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `get single and missing id behave correctly`() = test { client, _ ->
        client.post("/api/expenses") {
            jsonHeader()
            setBody("""{"description":"Lunch","amount":"12.50","category":"Food"}""")
        }
        assertEquals(HttpStatusCode.OK, client.get("/api/expenses/1").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/api/expenses/99").status)
    }

    @Test
    fun `non-numeric id returns 400`() = test { client, _ ->
        assertEquals(HttpStatusCode.BadRequest, client.get("/api/expenses/abc").status)
    }

    @Test
    fun `update returns 200 and delete returns 204`() = test { client, _ ->
        client.post("/api/expenses") {
            jsonHeader()
            setBody("""{"description":"Lunch","amount":"12.50","category":"Food"}""")
        }
        val put = client.put("/api/expenses/1") {
            jsonHeader()
            setBody("""{"amount":"15.00"}""")
        }
        assertEquals(HttpStatusCode.OK, put.status)

        val deleted = client.delete("/api/expenses/1")
        assertEquals(HttpStatusCode.NoContent, deleted.status)
    }

    @Test
    fun `summary and health endpoints are reachable`() = test { client, _ ->
        assertEquals(HttpStatusCode.OK, client.get("/api/summary").status)
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }

    private fun io.ktor.client.request.HttpRequestBuilder.jsonHeader() {
        header(HttpHeaders.ContentType, ContentType.Application.Json)
    }
}
