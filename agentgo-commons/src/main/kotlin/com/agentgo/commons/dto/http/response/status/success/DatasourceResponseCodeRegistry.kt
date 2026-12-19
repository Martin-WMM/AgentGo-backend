package com.agentgo.commons.dto.http.response.status.success

import com.agentgo.commons.dto.http.response.status.ResponseCodeDescription

/** Registry for successful database-connection management response codes. */
object DatasourceResponseCodeRegistry {
    const val LIST_RETRIEVED = 10300
    const val LIST_RETRIEVED_TYPE = "DATASOURCE-LIST-RETRIEVED"
    const val CREATED = 10301
    const val CREATED_TYPE = "DATASOURCE-CREATED"
    const val RETRIEVED = 10302
    const val RETRIEVED_TYPE = "DATASOURCE-RETRIEVED"
    const val UPDATED = 10303
    const val UPDATED_TYPE = "DATASOURCE-UPDATED"
    const val DELETED = 10304
    const val DELETED_TYPE = "DATASOURCE-DELETED"
    const val TESTED = 10305
    const val TESTED_TYPE = "DATASOURCE-TESTED"

    val codeDescriptions = mapOf(
        LIST_RETRIEVED_TYPE to ResponseCodeDescription(
            "User-owned database connections were listed successfully.",
            "DATASOURCE",
            "Database connections listed.",
        ),
        CREATED_TYPE to ResponseCodeDescription(
            "A user-owned database connection was created successfully.",
            "DATASOURCE",
            "Database connection created.",
        ),
        RETRIEVED_TYPE to ResponseCodeDescription(
            "A user-owned database connection was retrieved successfully.",
            "DATASOURCE",
            "Database connection retrieved.",
        ),
        UPDATED_TYPE to ResponseCodeDescription(
            "A user-owned database connection was updated successfully.",
            "DATASOURCE",
            "Database connection updated.",
        ),
        DELETED_TYPE to ResponseCodeDescription(
            "A user-owned database connection was deleted successfully.",
            "DATASOURCE",
            "Database connection deleted.",
        ),
        TESTED_TYPE to ResponseCodeDescription(
            "A database connection test completed successfully.",
            "DATASOURCE",
            "Database connection tested.",
        ),
    )

    val responseTypesByCode = mapOf(
        LIST_RETRIEVED to LIST_RETRIEVED_TYPE,
        CREATED to CREATED_TYPE,
        RETRIEVED to RETRIEVED_TYPE,
        UPDATED to UPDATED_TYPE,
        DELETED to DELETED_TYPE,
        TESTED to TESTED_TYPE,
    )
}
