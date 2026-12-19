package com.agentgo.datasource.repository

import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.repository.query.QueryByExampleExecutor

/**
 * Persistence access for [DatabaseConnectionEntity] rows.
 *
 * Query methods require an owner identifier so callers cannot load another
 * user's connection by id alone.
 */
interface DatabaseConnectionRepository :
    JpaRepository<DatabaseConnectionEntity, Long>,
    JpaSpecificationExecutor<DatabaseConnectionEntity>,
    QueryByExampleExecutor<DatabaseConnectionEntity> {
    fun findByIdAndOwnerUserId(id: Long, ownerUserId: String): DatabaseConnectionEntity?

    fun findByOwnerUserIdOrderByUpdatedAtDesc(ownerUserId: String): List<DatabaseConnectionEntity>

    fun findByOwnerUserIdAndStatusOrderByUpdatedAtDesc(
        ownerUserId: String,
        status: DatabaseConnectionStatus,
    ): List<DatabaseConnectionEntity>

    fun findByOwnerUserIdAndDatabaseTypeOrderByUpdatedAtDesc(
        ownerUserId: String,
        databaseType: DatabaseType,
    ): List<DatabaseConnectionEntity>

    fun findByOwnerUserIdAndDatabaseTypeAndStatusOrderByUpdatedAtDesc(
        ownerUserId: String,
        databaseType: DatabaseType,
        status: DatabaseConnectionStatus,
    ): List<DatabaseConnectionEntity>

    fun existsByGroupNameAndNameAndCreator(groupName: String, name: String, creator: String): Boolean

    fun existsByGroupNameAndNameAndCreatorAndIdNot(
        groupName: String,
        name: String,
        creator: String,
        id: Long,
    ): Boolean
}
