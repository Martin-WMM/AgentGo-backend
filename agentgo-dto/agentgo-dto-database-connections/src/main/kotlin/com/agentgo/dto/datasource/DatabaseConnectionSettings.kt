package com.agentgo.dto.datasource

/**
 * Connection fields shared by create, update, and draft-test requests.
 *
 * Mutable JavaBean properties let Spring Boot 4 / Jackson 3 deserialize JSON
 * without a Jackson Kotlin module on the HTTP mapper.
 */
interface DatabaseConnectionSettings {
    var databaseType: DatabaseType?
    var host: String
    var port: Int?
    var databaseName: String?
    var username: String?
    var password: String?
    var useSsl: Boolean?
    var scheme: String?
}
