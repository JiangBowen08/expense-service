package com.nuist.expense.server.benchmark

import java.math.BigDecimal
import java.math.RoundingMode

/** Holds the latency samples for one scenario and derives summary statistics. */
class LatencyStats(
    val name: String,
    private val samples: List<Long>,
) {
    val totalMs: Long = samples.sum()
    val averageMs: BigDecimal = if (samples.isEmpty()) BigDecimal.ZERO else
        BigDecimal(totalMs).divide(BigDecimal(samples.size), 2, RoundingMode.HALF_UP)

    fun percentile(quantile: Int): Long {
        if (samples.isEmpty()) return 0
        val ordered = samples.sorted()
        val index = (quantile * ordered.size / 100).coerceAtMost(ordered.size - 1)
        return ordered[index]
    }

    fun throughput(threads: Int): BigDecimal {
        if (totalMs == 0L) return BigDecimal.ZERO
        val seconds = BigDecimal(totalMs).divide(BigDecimal(1000), 3, RoundingMode.HALF_UP)
        return BigDecimal(samples.size).divide(seconds, 1, RoundingMode.HALF_UP)
    }

    fun render(threads: Int): String =
        "%-22s samples=%-4d avg=%6s ms  p50=%4d ms  p95=%4d ms  throughput=%7s req/s (threads=%d)".format(
            name,
            samples.size,
            averageMs.toPlainString(),
            percentile(50),
            percentile(95),
            throughput(threads).toPlainString(),
            threads,
        )
}
