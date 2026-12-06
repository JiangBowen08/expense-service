package com.nuist.expense.client

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CommandParserTest {

    private val parser = CommandParser()

    @Test
    fun `empty and help produce help command`() {
        assertEquals(Command.Help, parser.parse(emptyArray()))
        assertEquals(Command.Help, parser.parse(arrayOf("help")))
    }

    @Test
    fun `list captures category and month filters`() {
        val command = parser.parse(arrayOf("list", "--category", "Food", "--month", "2026-12"))
        command as Command.ListExpenses
        assertEquals("Food", command.category)
        assertEquals("2026-12", command.month)
    }

    @Test
    fun `add builds a create request from options`() {
        val command = parser.parse(
            arrayOf("add", "--description", "Lunch", "--amount", "12.50", "--category", "Food"),
        )
        command as Command.Add
        assertEquals("Lunch", command.request.description)
        assertEquals("12.50", command.request.amount)
    }

    @Test
    fun `add without required fields reports usage error`() {
        assertThrows(CliUsageException::class.java) { parser.parse(arrayOf("add", "--description", "Lunch")) }
    }

    @Test
    fun `update parses id and changed fields`() {
        val command = parser.parse(arrayOf("update", "5", "--amount", "9.99"))
        command as Command.Update
        assertEquals(5L, command.id)
        assertEquals("9.99", command.request.amount)
    }

    @Test
    fun `update with non-numeric id reports usage error`() {
        assertThrows(CliUsageException::class.java) {
            parser.parse(arrayOf("update", "x", "--amount", "9.99"))
        }
    }

    @Test
    fun `delete and summary parse correctly`() {
        assertEquals(3L, (parser.parse(arrayOf("delete", "3")) as Command.Delete).id)
        assertEquals("2026-11", (parser.parse(arrayOf("summary", "--month", "2026-11")) as Command.Summary).month)
    }

    @Test
    fun `unknown command reports usage error`() {
        assertThrows(CliUsageException::class.java) { parser.parse(arrayOf("explode")) }
    }
}
