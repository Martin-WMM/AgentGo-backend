package com.agentgo.datasource

import org.springframework.boot.SpringBootConfiguration

/**
 * Anchor for database-connection `@DataJpaTest` slices.
 *
 * This module has no `@SpringBootApplication`. Spring Boot's JPA slice searches
 * upward from the test package for this marker.
 */
@SpringBootConfiguration
class DatabaseConnectionJpaSliceConfiguration
