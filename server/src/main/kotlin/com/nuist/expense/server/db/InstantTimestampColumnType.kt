package com.nuist.expense.server.db

import org.jetbrains.exposed.sql.ColumnType
import org.jetbrains.exposed.sql.IDateColumnType
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

/**
 * Persists an [Instant] as a SQL TIMESTAMP(6).
 *
 * The fixed type and six-digit fractional-second precision are accepted by both
 * H2 and PostgreSQL, which avoids dialect-specific DATETIME incompatibilities.
 */
class InstantTimestampColumnType : ColumnType<Instant>(), IDateColumnType {

    override fun sqlType(): String = "TIMESTAMP(6)"

    override fun valueFromDB(value: Any): Instant = when (value) {
        is Instant -> value
        is Timestamp -> value.toInstant()
        is LocalDateTime -> value.toInstant(ZoneOffset.UTC)
        is OffsetDateTime -> value.toInstant()
        is String -> Instant.parse(value)
        else -> error("unexpected value '$value' for instant column")
    }

    override fun notNullValueToDB(value: Instant): Any = Timestamp.from(value)

    override fun nonNullValueToString(value: Instant): String = "'$value'"

    override fun readObject(rs: ResultSet, index: Int): Any? = rs.getTimestamp(index)?.toInstant()

    override val hasTimePart: Boolean = true
}
