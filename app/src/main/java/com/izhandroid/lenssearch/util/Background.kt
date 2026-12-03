package com.izhandroid.lenssearch.util

import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * One process-wide worker for short background jobs (JPEG encoding, font loading) so
 * sessions don't leak threads.
 */
object Background : Executor {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "lens-search-bg").apply { isDaemon = true }
    }

    override fun execute(command: Runnable) = executor.execute(command)
}
