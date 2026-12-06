package com.nuist.expense.server.api

import com.nuist.expense.server.service.ExpenseService
import com.nuist.expense.server.service.MalformedRequestException
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.delete
import io.ktor.server.routing.route

/** Reads the id path parameter and rejects a non-numeric value with a clear error. */
private fun io.ktor.server.application.ApplicationCall.idParam(): Long {
    val raw = parameters["id"]
    return raw?.toLongOrNull()
        ?: throw MalformedRequestException("id must be a whole number, got '$raw'")
}

/** REST endpoints for expenses under /api/expenses. */
fun Route.expenseRoutes(service: ExpenseService) {
    route("/api/expenses") {
        get {
            val records = service.list(
                category = call.request.queryParameters["category"],
                month = call.request.queryParameters["month"],
            )
            call.respond(records.map(DtoMapper::toDto))
        }

        post {
            val record = service.create(call.receive())
            call.respond(HttpStatusCode.Created, DtoMapper.toDto(record))
        }

        get("/{id}") {
            call.respond(DtoMapper.toDto(service.get(call.idParam())))
        }

        put("/{id}") {
            val record = service.update(call.idParam(), call.receive())
            call.respond(DtoMapper.toDto(record))
        }

        delete("/{id}") {
            service.delete(call.idParam())
            call.respond(HttpStatusCode.NoContent)
        }
    }
}
