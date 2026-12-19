package com.agentgo.datasource.repository

import com.agentgo.datasource.config.DatabaseConnectionJpaAuditingConfiguration
import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseType
import jakarta.persistence.EntityManager
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Import
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles

@DataJpaTest
@ActiveProfiles("test")
@Import(DatabaseConnectionJpaAuditingConfiguration::class)
@EntityScan(basePackageClasses = [DatabaseConnectionEntity::class])
@EnableJpaRepositories(basePackageClasses = [DatabaseConnectionRepository::class])
class DatabaseConnectionRepositoryTest @Autowired constructor(
    private val databaseConnectionRepository: DatabaseConnectionRepository,
    private val entityManager: EntityManager,
) {
    @AfterTest
    fun clearSecurityContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `save assigns id audit fields and persists the connection row`() {
        authenticateAs("ada")

        val saved = databaseConnectionRepository.saveAndFlush(connection("ada", "analytics"))
        val id = requireNotNull(saved.id)
        entityManager.clear()
        val reloaded = databaseConnectionRepository.findById(id).orElseThrow()

        assertEquals("ada", saved.creator)
        assertEquals("ada", saved.updatedBy)
        assertNotNull(saved.createdAt)
        assertNotNull(saved.updatedAt)
        assertEquals(DatabaseType.POSTGRESQL, reloaded.databaseType)
        assertEquals("secret", reloaded.password)
        assertEquals(5432, reloaded.port)
    }

    @Test
    fun `findByIdAndOwnerUserId returns only the matching owner row`() {
        authenticateAs("ada")
        val owned = databaseConnectionRepository.saveAndFlush(connection("ada", "owned"))
        databaseConnectionRepository.saveAndFlush(connection("grace", "other"))

        assertEquals(owned.id, databaseConnectionRepository.findByIdAndOwnerUserId(owned.id!!, "ada")?.id)
        assertNull(databaseConnectionRepository.findByIdAndOwnerUserId(owned.id!!, "grace"))
    }

    @Test
    fun `owner queries filter by status and engine and ignore other users`() {
        authenticateAs("ada")
        val postgres = databaseConnectionRepository.saveAndFlush(connection("ada", "postgres"))
        Thread.sleep(30)
        val mysql = databaseConnectionRepository.saveAndFlush(
            connection("ada", "mysql", databaseType = DatabaseType.MYSQL, status = DatabaseConnectionStatus.CONNECTED),
        )
        databaseConnectionRepository.saveAndFlush(connection("grace", "foreign"))

        assertEquals(
            listOf(mysql.id, postgres.id),
            databaseConnectionRepository.findByOwnerUserIdOrderByUpdatedAtDesc("ada").map { it.id },
        )
        assertEquals(
            listOf(mysql.id),
            databaseConnectionRepository.findByOwnerUserIdAndStatusOrderByUpdatedAtDesc(
                "ada",
                DatabaseConnectionStatus.CONNECTED,
            ).map { it.id },
        )
        assertEquals(
            listOf(postgres.id),
            databaseConnectionRepository.findByOwnerUserIdAndDatabaseTypeOrderByUpdatedAtDesc(
                "ada",
                DatabaseType.POSTGRESQL,
            ).map { it.id },
        )
        assertEquals(
            listOf(mysql.id),
            databaseConnectionRepository.findByOwnerUserIdAndDatabaseTypeAndStatusOrderByUpdatedAtDesc(
                "ada",
                DatabaseType.MYSQL,
                DatabaseConnectionStatus.CONNECTED,
            ).map { it.id },
        )
    }

    @Test
    fun `exists checks ignore the current id and another creator`() {
        authenticateAs("ada")
        val current = databaseConnectionRepository.saveAndFlush(connection("ada", "analytics", groupName = "ops"))
        databaseConnectionRepository.saveAndFlush(connection("ada", "archive", groupName = "ops"))
        authenticateAs("grace")
        databaseConnectionRepository.saveAndFlush(connection("grace", "analytics", groupName = "ops"))

        assertTrue(databaseConnectionRepository.existsByGroupNameAndNameAndCreator("ops", "analytics", "ada"))
        assertFalse(databaseConnectionRepository.existsByGroupNameAndNameAndCreator("other", "analytics", "ada"))
        assertFalse(
            databaseConnectionRepository.existsByGroupNameAndNameAndCreatorAndIdNot(
                "ops",
                "analytics",
                "ada",
                current.id!!,
            ),
        )
        assertTrue(
            databaseConnectionRepository.existsByGroupNameAndNameAndCreatorAndIdNot(
                "ops",
                "archive",
                "ada",
                current.id!!,
            ),
        )
    }

    @Test
    fun `delete removes the persisted connection row`() {
        authenticateAs("ada")
        val saved = databaseConnectionRepository.saveAndFlush(connection("ada", "disposable"))
        val id = requireNotNull(saved.id)

        databaseConnectionRepository.delete(saved)
        databaseConnectionRepository.flush()

        assertFalse(databaseConnectionRepository.findById(id).isPresent)
    }

    private fun connection(
        ownerUserId: String,
        name: String,
        groupName: String = "default",
        databaseType: DatabaseType = DatabaseType.POSTGRESQL,
        status: DatabaseConnectionStatus = DatabaseConnectionStatus.UNKNOWN,
    ) = DatabaseConnectionEntity(
        ownerUserId = ownerUserId,
        groupName = groupName,
        name = name,
        databaseType = databaseType,
        host = "db.example.com",
        port = if (databaseType == DatabaseType.MYSQL) 3306 else 5432,
        databaseName = "app",
        username = "agentgo",
        password = "secret",
        status = status,
        description = "warehouse",
    )

    private fun authenticateAs(userId: String) {
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(userId, "n/a", emptyList())
    }
}
