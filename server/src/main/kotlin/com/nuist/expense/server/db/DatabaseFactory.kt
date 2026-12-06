package com.nuist.expense.server.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

/**
 * Creates the database connection and ensures the schema exists.
 *
 * The connection is fully driven by environment variables so the same code runs
 * against the embedded H2 database for local development and PostgreSQL in the
 * container deployment.
 */
object DatabaseFactory {

    fun init() {
        val url = getEnv("DB_URL", "jdbc:h2:file:./data/expensedb;AUTO_SERVER=TRUE")
        val driver = getEnv("DB_DRIVER", "org.h2.Driver")
        val user = getEnv("DB_USER", "sa")
        val password = getEnv("DB_PASSWORD", "")

        Database.connect(url, driver, user, password)
        transaction {
            SchemaUtils.create(ExpensesTable)
        }
    }

    private fun getEnv(name: String, default: String): String =
        System.getenv(name)?.takeIf { it.isNotEmpty() }
            ?: System.getProperty(name)?.takeIf { it.isNotEmpty() }
            ?: default
}
