import org.gradle.jvm.tasks.Jar

description = "AgentGo user-owned database connection management module"

// Live engine clients open network sockets. Unit tests cover the management API
// around that boundary; the client classes are excluded from the coverage gate.
kover {
    reports {
        filters {
            excludes {
                classes(
                    "com.agentgo.datasource.client.PostgreSqlDatabaseConnectionClient",
                    "com.agentgo.datasource.client.MySqlDatabaseConnectionClient",
                    "com.agentgo.datasource.client.MongoDbDatabaseConnectionClient",
                    "com.agentgo.datasource.client.ElasticsearchDatabaseConnectionClient",
                    "com.agentgo.datasource.config.*",
                )
            }
        }
    }
}

tasks.named<Jar>("jar") {
    enabled = true
}

dependencies {
    api(project(":agentgo-commons"))
    api(project(":agentgo-dto:agentgo-dto-database-connections"))
    api(project(":agentgo-app-modules:agentgo-persistence-starter"))
    implementation(project(":agentgo-app-modules:agentgo-app-events"))
    implementation(platform("org.springframework.boot:spring-boot-dependencies:${rootProject.extra["springBootVersion"]}"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.postgresql:postgresql")
    implementation("com.mysql:mysql-connector-j")
    implementation("org.mongodb:mongodb-driver-sync")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    testImplementation(platform("org.springframework.boot:spring-boot-dependencies:${rootProject.extra["springBootVersion"]}"))
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("org.mockito.kotlin:mockito-kotlin:${rootProject.extra["mockitoKotlinVersion"]}")
    testRuntimeOnly("com.h2database:h2")
}
