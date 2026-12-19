package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema

/**
 * Request body for testing connection fields before or without saving them.
 *
 * When [id] is set and [password] is blank, the stored password for that
 * connection is used. The saved row status is updated only when the tested
 * fields match the stored connection.
 */
@Schema(description = "Request body for testing a database connection draft")
class DatabaseConnectionTestRequest : DatabaseConnectionSettings {
    @field:Schema(
        description = "Saved connection whose password is borrowed when password is blank",
        example = "1",
        format = "int64",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
    )
    var id: Long? = null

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
        description = "Password. Blank borrows the password of id when id is present.",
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
        description = "http or https. Applied to Elasticsearch.",
        example = "http",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED,
        maxLength = 8,
    )
    override var scheme: String? = null
}
