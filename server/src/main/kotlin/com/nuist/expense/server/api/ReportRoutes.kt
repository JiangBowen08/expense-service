package com.nuist.expense.server.api

import com.nuist.expense.server.service.ExpenseService
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route

/** Reporting and health endpoints. */
fun Route.reportRoutes(service: ExpenseService) {
    route("/api") {
        get("/summary") {
            val month = call.request.queryParameters["month"]
            call.respond(DtoMapper.toDto(service.report(month)))
        }
    }

    get("/health") {
        call.respond(mapOf("status" to "UP"))
    }
}
