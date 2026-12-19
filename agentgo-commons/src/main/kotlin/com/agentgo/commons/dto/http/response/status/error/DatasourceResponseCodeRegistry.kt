package com.agentgo.commons.dto.http.response.status.error

import com.agentgo.commons.dto.http.response.status.ResponseCodeDescription

/** Registry for database-connection management failure codes. */
object DatasourceResponseCodeRegistry {
    const val NOT_FOUND = 10351
    const val NOT_FOUND_TYPE = "DATASOURCE-001"
    const val INVALID = 10352
    const val INVALID_TYPE = "DATASOURCE-002"
    const val DUPLICATE = 10353
    const val DUPLICATE_TYPE = "DATASOURCE-003"
    const val TEST_FAILED = 10354
    const val TEST_FAILED_TYPE = "DATASOURCE-004"

    val codeDescriptions = mapOf(
        NOT_FOUND_TYPE to ResponseCodeDescription(
            "Requested database connection does not exist for the authenticated user.",
            "DATASOURCE",
            "The requested database connection was not found.",
        ),
        INVALID_TYPE to ResponseCodeDescription(
            "Database connection request parameters are invalid.",
            "DATASOURCE",
            "The database connection request is invalid.",
        ),
        DUPLICATE_TYPE to ResponseCodeDescription(
            "A database connection with the same group, name, and creator already exists.",
            "DATASOURCE",
            "A database connection with this group and name already exists.",
        ),
        TEST_FAILED_TYPE to ResponseCodeDescription(
            "The database connection test could not reach the configured server.",
            "DATASOURCE",
            "Unable to connect to the database.",
        ),
    )

    val responseTypesByCode = mapOf(
        NOT_FOUND to NOT_FOUND_TYPE,
        INVALID to INVALID_TYPE,
        DUPLICATE to DUPLICATE_TYPE,
        TEST_FAILED to TEST_FAILED_TYPE,
    )
}
