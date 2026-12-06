package com.nuist.expense.server

import com.nuist.expense.server.api.configureErrorHandling
import com.nuist.expense.server.api.configureSerialization
import com.nuist.expense.server.api.expenseRoutes
import com.nuist.expense.server.api.reportRoutes
import com.nuist.expense.server.db.DatabaseFactory
import com.nuist.expense.server.db.SqlExpenseRepository
import com.nuist.expense.server.service.ExpenseRepository
import com.nuist.expense.server.service.ExpenseService
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing

/**
 * Application entry point.
 *
 * The database is initialised once before the server starts; the port can be
 * overridden through the PORT environment variable for the container.
 */
fun main() {
    DatabaseFactory.init()
    val port = (System.getenv("PORT") ?: "8080").toInt()
    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module).start(wait = true)
}

/**
 * Wires the application modules together.
 *
 * The repository is injected so tests can supply an in-memory fake without
 * touching the database.
 */
fun Application.module(repository: ExpenseRepository = SqlExpenseRepository()) {
    val service = ExpenseService(repository)
    configureSerialization()
    configureErrorHandling()
    routing {
        expenseRoutes(service)
        reportRoutes(service)
    }
}
