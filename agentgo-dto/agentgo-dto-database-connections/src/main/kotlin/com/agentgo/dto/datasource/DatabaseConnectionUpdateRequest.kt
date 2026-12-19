package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema

/**
 * Request body used to replace a user-owned database connection.
 *
 * A blank password keeps the stored secret.
 */
@Schema(description = "Request body for replacing a user-owned database connection")
class DatabaseConnectionUpdateRequest : DatabaseConnectionSettings {
    @field:Schema(
        description = "Group name. Unique together with name and the creator. Blank becomes default.",
        example = "default",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
        maxLength = 255,
    )
    var groupName: String = ""

    @field:Schema(
        description = "Human-readable connection name, unique with groupName and the creator",
        example = "analytics-postgres",
        requiredMode = Schema.RequiredMode.REQUIRED,
        maxLength = 255,
    )
    var name: String = ""

    @field:Schema(
        description = "Database engine. Selects the connection implementation.",
        example = "POSTGRESQL",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    override var databaseType: DatabaseType? = null

    @field:Schema(
        description = "Hostname or IPv4 address of the database server",
        example = "127.0.0.1",
        requiredMode = Schema.RequiredMode.REQUIRED,
        maxLength = 255,
    )
    override var host: String = ""

    @field:Schema(
        description = "TCP port. Omit to use the engine default.",
        example = "5432",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    override var port: Int? = null

    @field:Schema(
        description = "Database name. Required for PostgreSQL and MySQL.",
        example = "analytics",
        maxLength = 63,
    )
    override var databaseName: String? = null

    @field:Schema(
        description = "Login name. Optional when the engine allows anonymous access.",
        example = "agentgo",
        maxLength = 255,
    )
    override var username: String? = null

    @field:Schema(
        description = "Replacement password. Blank keeps the stored password.",
        example = "secret",
        maxLength = 4000,
    )
    override var password: String? = null

    @field:Schema(
        description = "Negotiate TLS. Elasticsearch uses https when this is true.",
        example = "false",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    override var useSsl: Boolean? = false

    @field:Schema(
        description = "http or https. Applied to Elasticsearch. Other engines store http.",
        example = "http",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
        maxLength = 8,
    )
    override var scheme: String? = null

    @field:Schema(
        description = "Whether the connection is available for later use",
        example = "true",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    var enabled: Boolean? = true

    @field:Schema(
        description = "Optional free-form description",
        example = "Analytics warehouse",
        maxLength = 2000,
    )
    var description: String? = null
}
