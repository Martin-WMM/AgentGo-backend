package com.agentgo.datasource.client

/**
 * Successful connection-test outcome.
 *
 * @property serverVersion engine version when the server reported one
 * @property message safe success message
 */
data class DatabaseConnectionProbe(
    val serverVersion: String?,
    val message: String,
)
