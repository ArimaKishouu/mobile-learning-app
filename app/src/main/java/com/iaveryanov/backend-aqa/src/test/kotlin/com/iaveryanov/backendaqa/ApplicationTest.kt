package com.iaveryanov.backendaqa

import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun healthEndpointReturnsOk() = testApplication {
        applicationWithTestConfig()

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("backend-aqa-learning"))
    }

    @Test
    fun registerLoginAndAuthorizedRequestShouldWork() = testApplication {
        applicationWithTestConfig()

        val registerResponse = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"mobile@test.com","password":"Strong#Pass1"}""")
        }
        assertEquals(HttpStatusCode.Created, registerResponse.status)

        val loginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"mobile@test.com","password":"Strong#Pass1"}""")
        }
        assertEquals(HttpStatusCode.OK, loginResponse.status)

        val token = Json.decodeFromString<LoginResponse>(loginResponse.bodyAsText()).token
        assertTrue(token.isNotBlank())

        val meResponse = client.get("/auth/me") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, meResponse.status)
    }

    @Test
    fun analyticsSummaryShouldReturnValidPayload() = testApplication {
        applicationWithTestConfig()

        client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"analytics@test.com","password":"Strong#Pass1"}""")
        }
        val loginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"analytics@test.com","password":"Strong#Pass1"}""")
        }
        val token = Json.decodeFromString<LoginResponse>(loginResponse.bodyAsText()).token

        client.post("/analytics/events") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"userId":1,"eventType":"app_open"}""")
        }

        val summaryResponse = client.get("/users/1/analytics-summary") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, summaryResponse.status)

        val summary = Json.decodeFromString<AnalyticsSummaryResponse>(summaryResponse.bodyAsText())
        summary.firstAttemptAccuracy.shouldBeGreaterThan(-1.0)
    }

    private fun io.ktor.server.testing.ApplicationTestBuilder.applicationWithTestConfig() {
        environment {
            config = MapApplicationConfig(
                "database.jdbcUrl=jdbc:h2:mem:test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;",
                "database.user=sa",
                "database.password=",
                "database.driverClassName=org.h2.Driver",
                "jwt.issuer=test-issuer",
                "jwt.audience=test-audience",
                "jwt.realm=test-realm",
                "jwt.secret=test-secret"
            )
        }
        application {
            module()
        }
    }
}
