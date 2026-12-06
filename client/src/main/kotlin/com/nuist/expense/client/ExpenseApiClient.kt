package com.nuist.expense.client

import com.nuist.expense.common.dto.CreateExpenseRequest
import com.nuist.expense.common.dto.ExpenseDto
import com.nuist.expense.common.dto.MonthlyReportDto
import com.nuist.expense.common.dto.UpdateExpenseRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Talks to the expense REST API and translates low-level failures into the
 * client's own exception types so the CLI can degrade gracefully.
 */
class ExpenseApiClient(
    private val httpClient: HttpClient,
    private val baseUrl: String,
) {

    suspend fun listExpenses(category: String?, month: String?): List<ExpenseDto> = execute {
        httpClient.get("$baseUrl/api/expenses") {
            url {
                category?.let { parameters.append("category", it) }
                month?.let { parameters.append("month", it) }
            }
        }.body()
    }

    suspend fun createExpense(request: CreateExpenseRequest): ExpenseDto = execute {
        httpClient.post("$baseUrl/api/expenses") {
            jsonHeader()
            setBody(request)
        }.body()
    }

    suspend fun updateExpense(id: Long, request: UpdateExpenseRequest): ExpenseDto = execute {
        httpClient.put("$baseUrl/api/expenses/$id") {
            jsonHeader()
            setBody(request)
        }.body()
    }

    suspend fun deleteExpense(id: Long): Unit = execute {
        httpClient.delete("$baseUrl/api/expenses/$id")
    }

    suspend fun getSummary(month: String?): MonthlyReportDto = execute {
        httpClient.get("$baseUrl/api/summary") {
            url { month?.let { parameters.append("month", it) } }
        }.body()
    }

    private fun io.ktor.client.request.HttpRequestBuilder.jsonHeader() {
        header(HttpHeaders.ContentType, ContentType.Application.Json)
    }

    fun close() {
        httpClient.close()
    }

    private suspend fun <T> execute(block: suspend () -> T): T = try {
        block()
    } catch (e: ClientRequestException) {
        throw ApiRequestException(e.response.status.value, errorMessage(e))
    } catch (e: ServerResponseException) {
        throw ServiceUnavailableException("server failed with status ${e.response.status.value}", e)
    } catch (e: IOException) {
        throw ServiceUnavailableException("cannot reach the expense service at $baseUrl; is it running?", e)
    }

    private suspend fun errorMessage(e: ClientRequestException): String =
        runCatching { e.response.bodyAsText() }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "request rejected with status ${e.response.status.value}"

    companion object {
        /** Production client using the CIO engine. */
        fun create(baseUrl: String): ExpenseApiClient {
            val client = HttpClient(CIO) {
                expectSuccess = true
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true; encodeDefaults = true })
                }
            }
            return ExpenseApiClient(client, baseUrl)
        }
    }
}
