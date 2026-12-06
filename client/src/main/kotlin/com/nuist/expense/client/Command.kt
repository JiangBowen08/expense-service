package com.nuist.expense.client

import com.nuist.expense.common.dto.CreateExpenseRequest
import com.nuist.expense.common.dto.UpdateExpenseRequest

/** A parsed command line instruction. */
sealed class Command {
    data class ListExpenses(val category: String?, val month: String?) : Command()
    data class Add(val request: CreateExpenseRequest) : Command()
    data class Update(val id: Long, val request: UpdateExpenseRequest) : Command()
    data class Delete(val id: Long) : Command()
    data class Summary(val month: String?) : Command()
    data object Help : Command()
}

/** Parses raw arguments into a [Command], throwing [CliUsageException] on bad input. */
class CommandParser {

    fun parse(args: Array<String>): Command {
        if (args.isEmpty()) return Command.Help
        return when (args.first()) {
            "list" -> parseList(args.drop(1))
            "add" -> parseAdd(args.drop(1))
            "update" -> parseUpdate(args.drop(1))
            "delete" -> parseDelete(args.drop(1))
            "summary" -> parseSummary(args.drop(1))
            "help", "--help", "-h" -> Command.Help
            else -> throw CliUsageException("unknown command '${args.first()}'")
        }
    }

    private fun parseList(args: List<String>): Command {
        val options = parseOptions(args)
        return Command.ListExpenses(options["category"], options["month"])
    }

    private fun parseAdd(args: List<String>): Command {
        val options = parseOptions(args)
        val description = options["description"]
            ?: throw CliUsageException("add requires --description")
        val amount = options["amount"] ?: throw CliUsageException("add requires --amount")
        return Command.Add(
            CreateExpenseRequest(
                description = description,
                amount = amount,
                category = options["category"],
                date = options["date"],
                note = options["note"],
            ),
        )
    }

    private fun parseUpdate(args: List<String>): Command {
        if (args.isEmpty()) throw CliUsageException("update requires an id")
        val id = parseId(args.first())
        val options = parseOptions(args.drop(1))
        if (options.isEmpty()) throw CliUsageException("update requires at least one field to change")
        return Command.Update(
            id,
            UpdateExpenseRequest(
                description = options["description"],
                amount = options["amount"],
                category = options["category"],
                date = options["date"],
                note = options["note"],
            ),
        )
    }

    private fun parseDelete(args: List<String>): Command {
        if (args.isEmpty()) throw CliUsageException("delete requires an id")
        return Command.Delete(parseId(args.first()))
    }

    private fun parseSummary(args: List<String>): Command {
        val options = parseOptions(args)
        return Command.Summary(options["month"])
    }

    private fun parseId(raw: String): Long =
        raw.toLongOrNull() ?: throw CliUsageException("id must be a whole number, got '$raw'")

    private fun parseOptions(args: List<String>): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        var index = 0
        while (index < args.size) {
            val key = args[index]
            if (!key.startsWith("--")) {
                throw CliUsageException("unexpected argument '$key'; options must start with --")
            }
            if (index + 1 >= args.size) {
                throw CliUsageException("option $key requires a value")
            }
            result[key.removePrefix("--")] = args[index + 1]
            index += 2
        }
        return result
    }
}
