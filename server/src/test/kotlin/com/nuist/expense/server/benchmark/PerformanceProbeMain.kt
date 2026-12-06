package com.nuist.expense.server.benchmark

import com.nuist.expense.server.db.DatabaseFactory
import com.nuist.expense.server.module
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.Future

private const val PORT = 8089
private const val BASE = "http://127.0.0.1:$PORT"
private const val WRITE_COUNT = 200
private const val READ_THREADS = 8
private const val READS_PER_THREAD = 50

/**
 * Boots the real server against an in-memory H2 database and drives load through
 * the JDK HTTP client so the measured numbers cover the full HTTP + service + SQL path.
 */
fun main() {
    System.setProperty("DB_URL", "jdbc:h2:mem:bench;DB_CLOSE_DELAY=-1")
    System.setProperty("DB_DRIVER", "org.h2.Driver")
    DatabaseFactory.init()
    val server = embeddedServer(Netty, port = PORT, host = "127.0.0.1") { module() }
    server.start(wait = false)

    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    try {
        Thread.sleep(1500)
        val writeStats = measureWrites(client)
        val readStats = measureReads(client)

        println("Performance probe (in-memory H2, single host)")
        println(writeStats.render(1))
        println(readStats.render(READ_THREADS))
    } finally {
        client.close()
        server.stop(0)
    }
}

private fun measureWrites(client: HttpClient): LatencyStats {
    val samples = mutableListOf<Long>()
    repeat(WRITE_COUNT) { index ->
        val body = """{"description":"Item $index","amount":"10.00","category":"Food","date":"2026-12-01"}"""
        val request = HttpRequest.newBuilder(URI.create("$BASE/api/expenses"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build()
        val start = System.nanoTime()
        client.send(request, BodyHandlers.discarding())
        samples.add((System.nanoTime() - start) / 1_000_000)
    }
    return LatencyStats("Create (POST)", samples)
}

private fun measureReads(client: HttpClient): LatencyStats {
    val pool = Executors.newFixedThreadPool(READ_THREADS)
    val futures = mutableListOf<Future<List<Long>>>()
    repeat(READ_THREADS) {
        futures.add(pool.submit<List<Long>> {
            val result = mutableListOf<Long>()
            repeat(READS_PER_THREAD) {
                val request = HttpRequest.newBuilder(URI.create("$BASE/api/expenses/1")).GET().build()
                val start = System.nanoTime()
                client.send(request, BodyHandlers.discarding())
                result.add((System.nanoTime() - start) / 1_000_000)
            }
            result
        })
    }
    val samples = futures.flatMap { it.get() }
    pool.shutdown()
    return LatencyStats("Read (GET by id)", samples)
}
