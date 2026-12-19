package com.agentgo.datasource.security

import com.agentgo.datasource.exception.DatabaseConnectionException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder

class AuthenticatedUserIdResolverTest {
    private val resolver = AuthenticatedUserIdResolver()

    @AfterTest
    fun clearSecurityContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `returns the authenticated principal name`() {
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken("ada", "n/a", emptyList())

        assertEquals("ada", resolver.requireUserId())
    }

    @Test
    fun `rejects missing and anonymous authentication`() {
        SecurityContextHolder.clearContext()
        val missing = assertFailsWith<DatabaseConnectionException> { resolver.requireUserId() }
        assertEquals(1002, missing.code)
        assertEquals("AUTH-002", missing.responseType)
        assertEquals(HttpStatus.UNAUTHORIZED, missing.status)

        SecurityContextHolder.getContext().authentication = AnonymousAuthenticationToken(
            "key",
            "anonymousUser",
            listOf(SimpleGrantedAuthority("ROLE_ANONYMOUS")),
        )
        assertEquals("AUTH-002", assertFailsWith<DatabaseConnectionException> { resolver.requireUserId() }.responseType)
    }
}
