package com.nuist.expense.client

import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

private const val DEFAULT_URL = "http://localhost:8080"

private const val USAGE = """
Expense service command line client.

Usage:
  list [--category <name>] [--month <yyyy-MM>]
  add --description <text> --amount <number> [--category <name>] [--date <yyyy-MM-dd>] [--note <text>]
  update <id> [--description <text>] [--amount <number>] [--category <name>] [--date <yyyy-MM-dd>] [--note <text>]
  delete <id>
  summary [--month <yyyy-MM>]
  help

Environment:
  EXPENSE_API_URL  base URL of the service (default $DEFAULT_URL)
"""

fun main(args: Array<String>) {
    val exitCode = run(args)
    if (exitCode != 0) exitProcess(exitCode)
}

/**
 * Runs one invocation and returns an exit code.
 *
 * The API factory is injected so tests can supply a client backed by a mock engine.
 */
fun run(
    args: Array<String>,
    apiFactory: (String) -> ExpenseApiClient = { ExpenseApiClient.create(it) },
): Int {
    val command = try {
        CommandParser().parse(args)
    } catch (e: CliUsageException) {
        printlnError("Error: ${e.message}")
        println(USAGE.trim())
        return 1
    }

    if (command is Command.Help) {
        println(USAGE.trim())
        return 0
    }

    val baseUrl = System.getenv("EXPENSE_API_URL")?.takeIf { it.isNotBlank() } ?: DEFAULT_URL
    val client = apiFactory(baseUrl)
    return try {
        runBlocking { handle(client, command) }
    } catch (e: ClientException) {
        printlnError("Error: ${e.message}")
        1
    } finally {
        client.close()
    }
}

private suspend fun handle(client: ExpenseApiClient, command: Command): Int = when (command) {
    is Command.ListExpenses -> {
        println(Renderer.renderExpenses(client.listExpenses(command.category, command.month)))
        0
    }
    is Command.Add -> {
        println(Renderer.renderExpense(client.createExpense(command.request), "Created"))
        0
    }
    is Command.Update -> {
        println(Renderer.renderExpense(client.updateExpense(command.id, command.request), "Updated"))
        0
    }
    is Command.Delete -> {
        client.deleteExpense(command.id)
        println("Deleted expense #${command.id}")
        0
    }
    is Command.Summary -> {
        println(Renderer.renderSummary(client.getSummary(command.month)))
        0
    }
    Command.Help -> 0
}

private fun printlnError(message: String) {
    System.err.println(message)
}
