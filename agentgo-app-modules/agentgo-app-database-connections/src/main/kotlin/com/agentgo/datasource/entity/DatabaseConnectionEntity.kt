package com.agentgo.datasource.entity

import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener

/**
 * Persistent user-owned database connection.
 *
 * [ownerUserId] always comes from the authenticated principal. [password] is
 * write-only and must not be copied into API responses.
 */
@Entity
@Table(
    name = "tbl_database_connection",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_tbl_database_connection_group_name_name_creator",
            columnNames = ["group_name", "name", "creator"],
        ),
    ],
)
@EntityListeners(AuditingEntityListener::class)
class DatabaseConnectionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "owner_user_id", nullable = false, updatable = false, length = 255)
    var ownerUserId: String = "",

    @Column(name = "group_name", nullable = false, length = 255)
    var groupName: String = "default",

    @Column(name = "name", nullable = false, length = 255)
    var name: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "database_type", nullable = false, length = 32)
    var databaseType: DatabaseType = DatabaseType.POSTGRESQL,

    @Column(name = "host", nullable = false, length = 255)
    var host: String = "",

    @Column(name = "port", nullable = false)
    var port: Int = 5432,

    @Column(name = "database_name", length = 63)
    var databaseName: String? = null,

    @Column(name = "username", length = 255)
    var username: String? = null,

    @Column(name = "password", length = 4000)
    var password: String? = null,

    @Column(name = "use_ssl", nullable = false)
    var useSsl: Boolean = false,

    @Column(name = "url_scheme", nullable = false, length = 8)
    var scheme: String = "http",

    @Column(name = "enabled", nullable = false)
    var enabled: Boolean = true,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    var status: DatabaseConnectionStatus = DatabaseConnectionStatus.UNKNOWN,

    @Column(name = "server_version", length = 255)
    var serverVersion: String? = null,

    @Column(name = "last_tested_at")
    var lastTestedAt: Instant? = null,

    @Column(name = "last_error", length = 2000)
    var lastError: String? = null,

    @Column(name = "description", length = 2000)
    var description: String? = null,

    @CreatedBy
    @Column(name = "creator", nullable = false, updatable = false, length = 255)
    var creator: String? = null,

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant? = null,

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 255)
    var updatedBy: String? = null,
)
