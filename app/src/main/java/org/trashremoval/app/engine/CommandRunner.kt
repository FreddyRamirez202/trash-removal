package org.trashremoval.app.engine

import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Runs explicit argv commands via ProcessBuilder with a true hard timeout and bounded output capture.
 */
object CommandRunner {
    private const val TIMEOUT_SECONDS = 20L
    private const val MAX_OUTPUT_BYTES = 16 * 1024

    fun run(argv: List<String>): CommandOutput {
        return try {
            val process = ProcessBuilder(argv)
                .redirectErrorStream(true)
                .start()

            val outputRef = AtomicReference("")
            val readerThread = Thread {
                outputRef.set(readBounded(process.inputStream))
            }.apply {
                isDaemon = true
                start()
            }

            val finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                readerThread.join(500)
                return CommandOutput(-1, outputRef.get(), "Timed out after ${TIMEOUT_SECONDS}s")
            }

            readerThread.join(2_000)
            CommandOutput(process.exitValue(), outputRef.get(), "")
        } catch (t: Throwable) {
            CommandOutput(-1, "", t.message ?: t.javaClass.simpleName)
        }
    }

    private fun readBounded(stream: InputStream): String {
        val buf = ByteArray(MAX_OUTPUT_BYTES)
        var total = 0
        runCatching {
            stream.use { input ->
                while (total < MAX_OUTPUT_BYTES) {
                    val read = input.read(buf, total, MAX_OUTPUT_BYTES - total)
                    if (read <= 0) break
                    total += read
                }
            }
        }
        return String(buf, 0, total, Charsets.UTF_8)
    }
}
