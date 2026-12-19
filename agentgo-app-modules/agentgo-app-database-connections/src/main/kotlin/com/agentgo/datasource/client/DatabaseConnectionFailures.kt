package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException

/** Builds client-facing connection-test messages that do not include secrets. */
object DatabaseConnectionFailures {
    /**
     * Returns a single-line failure message for [engine].
     *
     * @param engine display name such as PostgreSQL
     * @param error driver or HTTP failure
     * @return message safe to store and return to the caller
     */
    fun message(engine: String, error: Throwable): String {
        val detail = error.message
            ?.lineSequence()
            ?.firstOrNull()
            ?.replace(Regex("[\\p{Cntrl}]"), " ")
            ?.trim()
            .orEmpty()
            .take(MAX_DETAIL_LENGTH)
        val safe = if (detail.contains("password", ignoreCase = true)) "" else detail
        return if (safe.isEmpty()) {
            "$engine connection failed."
        } else {
            "$engine connection failed: $safe"
        }
    }

    /**
     * Wraps [error] in a probe failure whose message omits secrets.
     *
     * @param engine display name
     * @param error underlying failure
     * @return exception returned to API clients
     */
    fun failed(engine: String, error: Throwable): DatabaseConnectionProbeFailedException =
        DatabaseConnectionProbeFailedException(message(engine, error), error)

    private const val MAX_DETAIL_LENGTH = 280
}
