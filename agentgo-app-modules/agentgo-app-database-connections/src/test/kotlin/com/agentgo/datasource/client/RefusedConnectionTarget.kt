package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType

internal fun refusedTarget(databaseType: DatabaseType, databaseName: String?) = DatabaseConnectionTarget(
    databaseType = databaseType,
    host = "127.0.0.1",
    port = 1,
    databaseName = databaseName,
    username = "agentgo",
    password = "s3cret-password",
    useSsl = false,
    scheme = "http",
)
