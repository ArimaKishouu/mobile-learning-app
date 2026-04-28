package com.iaveryanov.backendaqa

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.challenge
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.auth.Authentication
import io.ktor.server.engine.EngineMain
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.SqlExpressionBuilder.and
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import org.mindrot.jbcrypt.BCrypt
import org.slf4j.LoggerFactory
import java.time.Instant
import java.time.ZoneOffset
import java.util.Date

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    val jwtIssuer = environment.config.propertyOrNull("jwt.issuer")?.getString() ?: "aqa-learning"
    val jwtAudience = environment.config.propertyOrNull("jwt.audience")?.getString() ?: "aqa-mobile"
    val jwtRealm = environment.config.propertyOrNull("jwt.realm")?.getString() ?: "aqa-api"
    val jwtSecret = environment.config.propertyOrNull("jwt.secret")?.getString() ?: "change-me-in-production"

    val tokenService = TokenService(jwtSecret, jwtIssuer, jwtAudience)

    configureSerialization()
    configureStatusPages()
    configureDatabase()
    configureSecurity(jwtIssuer, jwtAudience, jwtRealm, jwtSecret)
    configureRouting(tokenService)
}

private fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json()
    }
}

private fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Invalid request"))
        }
        exception<Throwable> { call, cause ->
            logger.error("Unhandled server error", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Internal server error"))
        }
    }
}

private fun Application.configureSecurity(
    issuer: String,
    audience: String,
    realm: String,
    secret: String
) {
    install(Authentication) {
        jwt("auth-jwt") {
            this.realm = realm
            verifier(
                JWT.require(Algorithm.HMAC256(secret))
                    .withAudience(audience)
                    .withIssuer(issuer)
                    .build()
            )
            validate { credential ->
                val email = credential.payload.getClaim("email").asString()
                val userId = credential.payload.getClaim("userId").asInt()
                if (email.isNullOrBlank() || userId == null) null else JWTPrincipal(credential.payload)
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Missing or invalid JWT token"))
            }
        }
    }
}

private fun Application.configureDatabase() {
    val jdbcUrl = environment.config.propertyOrNull("database.jdbcUrl")?.getString()
        ?: "jdbc:postgresql://localhost:5432/aqa_learning"
    val dbUser = environment.config.propertyOrNull("database.user")?.getString() ?: "postgres"
    val dbPassword = environment.config.propertyOrNull("database.password")?.getString() ?: "postgres"
    val dbDriver = environment.config.propertyOrNull("database.driverClassName")?.getString()
        ?: if (jdbcUrl.startsWith("jdbc:h2:")) "org.h2.Driver" else "org.postgresql.Driver"
    val maxPoolSize = environment.config.propertyOrNull("database.maxPoolSize")?.getString()?.toIntOrNull() ?: 10

    val hikariConfig = HikariConfig().apply {
        driverClassName = dbDriver
        this.jdbcUrl = jdbcUrl
        username = dbUser
        password = dbPassword
        maximumPoolSize = maxPoolSize
        isAutoCommit = false
        transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        validate()
    }

    val dataSource = HikariDataSource(hikariConfig)
    Database.connect(dataSource)

    transaction {
        SchemaUtils.create(
            UsersTable,
            CoursesTable,
            ModulesTable,
            TasksTable,
            ProgressTable,
            AnalyticsEventsTable,
            SandboxScenariosTable
        )
        seedSandboxScenarios()
    }
}

private val logger = LoggerFactory.getLogger("BackendAqa")

private fun Application.configureRouting(tokenService: TokenService) {
    routing {
        get("/health") {
            call.respond(
                HealthResponse(
                    status = "ok",
                    service = "backend-aqa-learning"
                )
            )
        }

        route("/auth") {
            post("/register") {
                val request = call.receive<RegisterRequest>()
                val email = request.email.trim().lowercase()
                if (!email.isValidEmail()) {
                    throw IllegalArgumentException("Email format is invalid")
                }
                if (!request.password.isStrongPassword()) {
                    throw IllegalArgumentException(
                        "Password must be at least 8 chars and include upper, lower, digit, special symbol"
                    )
                }

                val created = transaction {
                    val existing = UsersTable.selectAll().where { UsersTable.email eq email }.singleOrNull()
                    if (existing != null) {
                        null
                    } else {
                        val userId = UsersTable.insertAndGetId {
                            it[UsersTable.email] = email
                            it[passwordHash] = BCrypt.hashpw(request.password, BCrypt.gensalt())
                            it[overallProgress] = 0
                        }.value
                        userId
                    }
                }

                if (created == null) {
                    call.respond(HttpStatusCode.Conflict, ErrorResponse("User already exists"))
                    return@post
                }

                call.respond(HttpStatusCode.Created, MessageResponse("User registered successfully"))
            }

            post("/login") {
                val request = call.receive<LoginRequest>()
                val email = request.email.trim().lowercase()
                if (!email.isValidEmail()) {
                    throw IllegalArgumentException("Email format is invalid")
                }
                val token = transaction {
                    val user = UsersTable.selectAll().where { UsersTable.email eq email }.singleOrNull()
                    if (user != null && BCrypt.checkpw(request.password, user[UsersTable.passwordHash])) {
                        tokenService.generateToken(user[UsersTable.id].value, email)
                    } else {
                        null
                    }
                }

                if (token == null) {
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
                } else {
                    call.respond(LoginResponse(token))
                }
            }
        }

        authenticate("auth-jwt") {
            get("/auth/me") {
                val email = call.requireAuthorizedEmail()
                call.respond(MessageResponse("Authorized as $email"))
            }

            get("/courses") {
                val courses = transaction {
                    CoursesTable.selectAll().map {
                        CourseResponse(
                            id = it[CoursesTable.id].value,
                            title = it[CoursesTable.title],
                            description = it[CoursesTable.description]
                        )
                    }
                }
                call.respond(courses)
            }

            post("/courses") {
                val request = call.receive<CourseUpsertRequest>()
                request.validate()

                val createdCourse = transaction {
                    val courseId = CoursesTable.insertAndGetId {
                        it[title] = request.title.trim()
                        it[description] = request.description.trim()
                    }.value
                    CourseResponse(courseId, request.title.trim(), request.description.trim())
                }
                call.respond(HttpStatusCode.Created, createdCourse)
            }

            put("/courses/{courseId}") {
                val courseId = call.parameters["courseId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid courseId")
                val request = call.receive<CourseUpsertRequest>()
                request.validate()

                val updatedRows = transaction {
                    CoursesTable.update({ CoursesTable.id eq courseId }) {
                        it[title] = request.title.trim()
                        it[description] = request.description.trim()
                    }
                }

                if (updatedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Course not found"))
                } else {
                    call.respond(MessageResponse("Course updated"))
                }
            }

            delete("/courses/{courseId}") {
                val courseId = call.parameters["courseId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid courseId")

                val deletedRows = transaction {
                    val moduleIds = ModulesTable
                        .selectAll()
                        .where { ModulesTable.courseId eq courseId }
                        .map { it[ModulesTable.id].value }

                    moduleIds.forEach { moduleId ->
                        TasksTable.deleteWhere { TasksTable.moduleId eq moduleId }
                        ProgressTable.deleteWhere { ProgressTable.moduleId eq moduleId }
                    }

                    ProgressTable.deleteWhere { ProgressTable.courseId eq courseId }
                    ModulesTable.deleteWhere { ModulesTable.courseId eq courseId }
                    CoursesTable.deleteWhere { CoursesTable.id eq courseId }
                }

                if (deletedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Course not found"))
                } else {
                    call.respond(MessageResponse("Course deleted"))
                }
            }

            get("/courses/{courseId}/modules") {
                val courseId = call.parameters["courseId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid courseId")

                val modules = transaction {
                    ModulesTable.selectAll().where { ModulesTable.courseId eq courseId }.map {
                        ModuleResponse(
                            id = it[ModulesTable.id].value,
                            title = it[ModulesTable.title],
                            description = it[ModulesTable.description],
                            courseId = it[ModulesTable.courseId].value
                        )
                    }
                }
                call.respond(modules)
            }

            post("/courses/{courseId}/modules") {
                val courseId = call.parameters["courseId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid courseId")
                val request = call.receive<ModuleUpsertRequest>()
                request.validate()

                val createdModule = transaction {
                    val courseExists = CoursesTable.selectAll().where { CoursesTable.id eq courseId }.any()
                    if (!courseExists) {
                        null
                    } else {
                        val moduleId = ModulesTable.insertAndGetId {
                            it[title] = request.title.trim()
                            it[description] = request.description.trim()
                            it[ModulesTable.courseId] = courseId
                        }.value
                        ModuleResponse(moduleId, request.title.trim(), request.description.trim(), courseId)
                    }
                }

                if (createdModule == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Course not found"))
                } else {
                    call.respond(HttpStatusCode.Created, createdModule)
                }
            }

            put("/modules/{moduleId}") {
                val moduleId = call.parameters["moduleId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid moduleId")
                val request = call.receive<ModuleUpsertRequest>()
                request.validate()

                val updatedRows = transaction {
                    ModulesTable.update({ ModulesTable.id eq moduleId }) {
                        it[title] = request.title.trim()
                        it[description] = request.description.trim()
                    }
                }

                if (updatedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Module not found"))
                } else {
                    call.respond(MessageResponse("Module updated"))
                }
            }

            delete("/modules/{moduleId}") {
                val moduleId = call.parameters["moduleId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid moduleId")

                val deletedRows = transaction {
                    TasksTable.deleteWhere { TasksTable.moduleId eq moduleId }
                    ProgressTable.deleteWhere { ProgressTable.moduleId eq moduleId }
                    ModulesTable.deleteWhere { ModulesTable.id eq moduleId }
                }

                if (deletedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Module not found"))
                } else {
                    call.respond(MessageResponse("Module deleted"))
                }
            }

            post("/modules/{moduleId}/tasks") {
                val moduleId = call.parameters["moduleId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid moduleId")
                val request = call.receive<TaskUpsertRequest>()
                request.validate()

                val createdTask = transaction {
                    val moduleExists = ModulesTable.selectAll().where { ModulesTable.id eq moduleId }.any()
                    if (!moduleExists) {
                        null
                    } else {
                        val taskId = TasksTable.insertAndGetId {
                            it[TasksTable.moduleId] = moduleId
                            it[question] = request.question.trim()
                            it[answerOptions] = Json.encodeToString(request.answerOptions)
                            it[correctAnswer] = request.correctAnswer.trim()
                        }.value
                        TaskResponse(
                            id = taskId,
                            moduleId = moduleId,
                            question = request.question.trim(),
                            answerOptions = request.answerOptions,
                            correctAnswer = request.correctAnswer.trim()
                        )
                    }
                }

                if (createdTask == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Module not found"))
                } else {
                    call.respond(HttpStatusCode.Created, createdTask)
                }
            }

            put("/tasks/{taskId}") {
                val taskId = call.parameters["taskId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid taskId")
                val request = call.receive<TaskUpsertRequest>()
                request.validate()

                val updatedRows = transaction {
                    TasksTable.update({ TasksTable.id eq taskId }) {
                        it[question] = request.question.trim()
                        it[answerOptions] = Json.encodeToString(request.answerOptions)
                        it[correctAnswer] = request.correctAnswer.trim()
                    }
                }

                if (updatedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Task not found"))
                } else {
                    call.respond(MessageResponse("Task updated"))
                }
            }

            delete("/tasks/{taskId}") {
                val taskId = call.parameters["taskId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid taskId")

                val deletedRows = transaction {
                    TasksTable.deleteWhere { TasksTable.id eq taskId }
                }

                if (deletedRows == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Task not found"))
                } else {
                    call.respond(MessageResponse("Task deleted"))
                }
            }

            get("/me/progress") {
                val principal = call.principal<JWTPrincipal>()
                val email = principal?.payload?.getClaim("email")?.asString()
                    ?: throw IllegalArgumentException("Invalid JWT")

                val progress = transaction {
                    val user = UsersTable.selectAll().where { UsersTable.email eq email }.singleOrNull()
                        ?: throw IllegalArgumentException("User not found")
                    ProgressTable.selectAll().where { ProgressTable.userId eq user[UsersTable.id] }.map {
                        ProgressResponse(
                            id = it[ProgressTable.id].value,
                            userId = it[ProgressTable.userId].value,
                            courseId = it[ProgressTable.courseId].value,
                            moduleId = it[ProgressTable.moduleId].value,
                            taskId = it[ProgressTable.taskId].value,
                            completionStatus = it[ProgressTable.completionStatus],
                            userAnswer = it[ProgressTable.userAnswer],
                            isCorrect = it[ProgressTable.isCorrect],
                            attemptsCount = it[ProgressTable.attemptsCount]
                        )
                    }
                }
                call.respond(progress)
            }

            post("/users/{userId}/progress") {
                val userId = call.parameters["userId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid userId")
                val request = call.receive<ProgressUpsertRequest>()
                request.validate()

                val saved = transaction {
                    val userExists = UsersTable.selectAll().where { UsersTable.id eq userId }.any()
                    val courseExists = CoursesTable.selectAll().where { CoursesTable.id eq request.courseId }.any()
                    val moduleExists = ModulesTable.selectAll().where {
                        (ModulesTable.id eq request.moduleId) and (ModulesTable.courseId eq request.courseId)
                    }.any()
                    val taskExists = TasksTable.selectAll().where {
                        (TasksTable.id eq request.taskId) and (TasksTable.moduleId eq request.moduleId)
                    }.any()

                    if (!userExists || !courseExists || !moduleExists || !taskExists) {
                        false
                    } else {
                        val existing = ProgressTable.selectAll().where {
                            (ProgressTable.userId eq userId) and
                                (ProgressTable.courseId eq request.courseId) and
                                (ProgressTable.moduleId eq request.moduleId) and
                                (ProgressTable.taskId eq request.taskId)
                        }.singleOrNull()

                        if (existing == null) {
                            ProgressTable.insertAndGetId {
                                it[ProgressTable.userId] = userId
                                it[courseId] = request.courseId
                                it[moduleId] = request.moduleId
                                it[taskId] = request.taskId
                                it[completionStatus] = request.completionStatus
                                it[userAnswer] = request.userAnswer
                                it[isCorrect] = request.isCorrect
                                it[attemptsCount] = request.attemptsCount
                            }
                        } else {
                            ProgressTable.update({ ProgressTable.id eq existing[ProgressTable.id].value }) {
                                it[completionStatus] = request.completionStatus
                                it[userAnswer] = request.userAnswer
                                it[isCorrect] = request.isCorrect
                                it[attemptsCount] = request.attemptsCount
                            }
                        }
                        true
                    }
                }

                if (!saved) {
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid user/course/module/task relation"))
                } else {
                    call.respond(MessageResponse("Progress saved"))
                }
            }

            get("/users/{userId}/progress") {
                val userId = call.parameters["userId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid userId")
                val courseId = call.request.queryParameters["courseId"]?.toIntOrNull()

                val progress = transaction {
                    val query = if (courseId == null) {
                        ProgressTable.selectAll().where { ProgressTable.userId eq userId }
                    } else {
                        ProgressTable.selectAll().where {
                            (ProgressTable.userId eq userId) and (ProgressTable.courseId eq courseId)
                        }
                    }
                    query.map {
                        ProgressResponse(
                            id = it[ProgressTable.id].value,
                            userId = it[ProgressTable.userId].value,
                            courseId = it[ProgressTable.courseId].value,
                            moduleId = it[ProgressTable.moduleId].value,
                            taskId = it[ProgressTable.taskId].value,
                            completionStatus = it[ProgressTable.completionStatus],
                            userAnswer = it[ProgressTable.userAnswer],
                            isCorrect = it[ProgressTable.isCorrect],
                            attemptsCount = it[ProgressTable.attemptsCount]
                        )
                    }
                }
                call.respond(progress)
            }

            post("/tasks/{taskId}/submit") {
                val taskIdFromPath = call.parameters["taskId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid taskId")
                val request = call.receive<TaskSubmitRequest>()
                request.validate()
                if (request.taskId != taskIdFromPath) {
                    throw IllegalArgumentException("Task id mismatch between path and body")
                }

                val result = transaction {
                    val task = TasksTable.selectAll().where { TasksTable.id eq request.taskId }.singleOrNull()
                    val userExists = UsersTable.selectAll().where { UsersTable.id eq request.userId }.any()
                    if (task == null || !userExists) {
                        null
                    } else {
                        val moduleId = task[TasksTable.moduleId].value
                        val module = ModulesTable.selectAll().where { ModulesTable.id eq moduleId }.single()
                        val courseId = module[ModulesTable.courseId].value
                        val actualIsCorrect = request.userAnswer == task[TasksTable.correctAnswer]
                        val verifiedIsCorrect = request.isCorrect && actualIsCorrect

                        val existing = ProgressTable.selectAll().where {
                            (ProgressTable.userId eq request.userId) and
                                (ProgressTable.courseId eq courseId) and
                                (ProgressTable.moduleId eq moduleId) and
                                (ProgressTable.taskId eq request.taskId)
                        }.singleOrNull()

                        if (existing == null) {
                            ProgressTable.insertAndGetId {
                                it[ProgressTable.userId] = request.userId
                                it[ProgressTable.courseId] = courseId
                                it[ProgressTable.moduleId] = moduleId
                                it[ProgressTable.taskId] = request.taskId
                                it[completionStatus] = if (verifiedIsCorrect) "COMPLETED" else "IN_PROGRESS"
                                it[userAnswer] = request.userAnswer
                                it[isCorrect] = verifiedIsCorrect
                                it[attemptsCount] = request.attemptsCount
                            }
                        } else {
                            ProgressTable.update({ ProgressTable.id eq existing[ProgressTable.id].value }) {
                                it[completionStatus] = if (verifiedIsCorrect) "COMPLETED" else "IN_PROGRESS"
                                it[userAnswer] = request.userAnswer
                                it[isCorrect] = verifiedIsCorrect
                                it[attemptsCount] = request.attemptsCount
                            }
                        }

                        TaskSubmitResponse(
                            taskId = request.taskId,
                            userId = request.userId,
                            isCorrect = verifiedIsCorrect,
                            attemptsCount = request.attemptsCount
                        )
                    }
                }

                if (result == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Task or user not found"))
                } else {
                    call.respond(result)
                }
            }

            post("/analytics/events") {
                val request = call.receive<AnalyticsEventCreateRequest>()
                request.validate()

                val created = transaction {
                    val userExists = UsersTable.selectAll().where { UsersTable.id eq request.userId }.any()
                    if (!userExists) {
                        false
                    } else {
                        AnalyticsEventsTable.insertAndGetId {
                            it[userId] = request.userId
                            it[eventType] = request.eventType
                            it[timestamp] = request.timestamp ?: Instant.now().toEpochMilli()
                        }
                        true
                    }
                }

                if (!created) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("User not found"))
                } else {
                    call.respond(HttpStatusCode.Created, MessageResponse("Analytics event saved"))
                }
            }

            get("/users/{userId}/analytics-summary") {
                val userId = call.parameters["userId"]?.toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid userId")

                val summary = transaction {
                    val userExists = UsersTable.selectAll().where { UsersTable.id eq userId }.any()
                    if (!userExists) {
                        null
                    } else {
                        val progressRows = ProgressTable.selectAll().where { ProgressTable.userId eq userId }.toList()

                        val completedModulesCount = progressRows
                            .filter { it[ProgressTable.completionStatus] == "COMPLETED" }
                            .map { it[ProgressTable.moduleId].value }
                            .toSet()
                            .size

                        val attemptedRows = progressRows.filter { it[ProgressTable.attemptsCount] > 0 }
                        val firstAttemptCorrectCount = attemptedRows.count {
                            it[ProgressTable.attemptsCount] == 1 && it[ProgressTable.isCorrect] == true
                        }
                        val firstAttemptAccuracy = if (attemptedRows.isEmpty()) {
                            0.0
                        } else {
                            (firstAttemptCorrectCount.toDouble() / attemptedRows.size.toDouble()) * 100.0
                        }

                        val returnsToHardTopicsCount = progressRows
                            .filter { it[ProgressTable.attemptsCount] > 1 }
                            .map { it[ProgressTable.moduleId].value }
                            .toSet()
                            .size

                        val activityByDays = AnalyticsEventsTable
                            .selectAll()
                            .where { AnalyticsEventsTable.userId eq userId }
                            .toList()
                            .groupBy {
                                Instant.ofEpochMilli(it[AnalyticsEventsTable.timestamp])
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toString()
                            }
                            .mapValues { (_, entries) -> entries.size }
                            .toSortedMap()

                        AnalyticsSummaryResponse(
                            completedModulesCount = completedModulesCount,
                            firstAttemptAccuracy = firstAttemptAccuracy,
                            returnsToHardTopicsCount = returnsToHardTopicsCount,
                            activityByDays = activityByDays
                        )
                    }
                }

                if (summary == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("User not found"))
                } else {
                    call.respond(summary)
                }
            }

            post("/sandbox/validate") {
                val request = call.receive<SandboxValidateRequest>()
                request.validate()

                val scenario = transaction {
                    SandboxScenariosTable.selectAll()
                        .where { SandboxScenariosTable.scenarioId eq request.scenarioId }
                        .singleOrNull()
                }

                if (scenario == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Sandbox scenario not found"))
                    return@post
                }

                val response = validateSandboxInput(
                    scenarioId = scenario[SandboxScenariosTable.scenarioId],
                    correctAnswer = scenario[SandboxScenariosTable.correctAnswer],
                    userInput = request.userInput
                )
                call.respond(response)
            }
        }
    }
}

private class TokenService(
    private val secret: String,
    private val issuer: String,
    private val audience: String
) {
    fun generateToken(userId: Int, email: String): String {
        return JWT.create()
            .withAudience(audience)
            .withIssuer(issuer)
            .withClaim("userId", userId)
            .withClaim("email", email)
            .withExpiresAt(Date.from(Instant.now().plusSeconds(60L * 60L * 24L)))
            .sign(Algorithm.HMAC256(secret))
    }
}

private fun String.isValidEmail(): Boolean = EMAIL_REGEX.matches(this)

private fun String.isStrongPassword(): Boolean {
    if (length < 8) return false
    val hasUpper = any(Char::isUpperCase)
    val hasLower = any(Char::isLowerCase)
    val hasDigit = any(Char::isDigit)
    val hasSpecial = any { !it.isLetterOrDigit() }
    return hasUpper && hasLower && hasDigit && hasSpecial
}

private fun io.ktor.server.application.ApplicationCall.requireAuthorizedEmail(): String {
    val principal = principal<JWTPrincipal>() ?: throw IllegalArgumentException("Unauthorized")
    return principal.payload.getClaim("email").asString() ?: throw IllegalArgumentException("Invalid JWT payload")
}

private fun CourseUpsertRequest.validate() {
    if (title.isBlank()) throw IllegalArgumentException("Course title must not be empty")
    if (description.isBlank()) throw IllegalArgumentException("Course description must not be empty")
}

private fun ModuleUpsertRequest.validate() {
    if (title.isBlank()) throw IllegalArgumentException("Module title must not be empty")
    if (description.isBlank()) throw IllegalArgumentException("Module description must not be empty")
}

private fun TaskUpsertRequest.validate() {
    if (question.isBlank()) throw IllegalArgumentException("Task question must not be empty")
    if (answerOptions.size < 2) throw IllegalArgumentException("Task must contain at least 2 answer options")
    if (answerOptions.any { it.isBlank() }) throw IllegalArgumentException("Task answer options must not be empty")
    if (correctAnswer.isBlank()) throw IllegalArgumentException("Task correct answer must not be empty")
    if (!answerOptions.contains(correctAnswer)) {
        throw IllegalArgumentException("Correct answer must be one of answer options")
    }
}

private fun ProgressUpsertRequest.validate() {
    if (completionStatus.isBlank()) throw IllegalArgumentException("completionStatus must not be empty")
    if (attemptsCount < 0) throw IllegalArgumentException("attemptsCount must be >= 0")
}

private fun TaskSubmitRequest.validate() {
    if (userAnswer.isBlank()) throw IllegalArgumentException("userAnswer must not be empty")
    if (attemptsCount < 1) throw IllegalArgumentException("attemptsCount must be >= 1")
}

private fun SandboxValidateRequest.validate() {
    if (scenarioId.isBlank()) throw IllegalArgumentException("scenarioId must not be empty")
    if (userInput.isBlank()) throw IllegalArgumentException("userInput must not be empty")
}

private fun AnalyticsEventCreateRequest.validate() {
    if (!SUPPORTED_ANALYTICS_EVENTS.contains(eventType)) {
        throw IllegalArgumentException("Unsupported eventType")
    }
    if (timestamp != null && timestamp <= 0L) {
        throw IllegalArgumentException("timestamp must be positive")
    }
}

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")
private val SUPPORTED_ANALYTICS_EVENTS = setOf("app_open", "course_open", "task_started", "task_completed")

private fun seedSandboxScenarios() {
    if (SandboxScenariosTable.selectAll().empty().not()) return

    SandboxScenariosTable.insertAndGetId {
        it[scenarioId] = "LOCATOR_LOGIN_BUTTON"
        it[description] = "Create robust locator for login button by test id"
        it[correctAnswer] = "css=[data-testid='login-button']"
    }
    SandboxScenariosTable.insertAndGetId {
        it[scenarioId] = "WAIT_DASHBOARD_VISIBLE"
        it[description] = "Wait until dashboard header is visible with explicit wait"
        it[correctAnswer] = "wait:WebDriverWait(10).until(visibilityOfElementLocated(By.id(\"dashboard-header\")))"
    }
    SandboxScenariosTable.insertAndGetId {
        it[scenarioId] = "API_GET_COURSES_200"
        it[description] = "Call GET /courses and assert HTTP 200"
        it[correctAnswer] = "api:GET /courses -> 200"
    }
}

private fun validateSandboxInput(
    scenarioId: String,
    correctAnswer: String,
    userInput: String
): SandboxValidateResponse {
    val normalizedInput = userInput.trim().lowercase()
    val normalizedAnswer = correctAnswer.trim().lowercase()

    return when {
        scenarioId.startsWith("LOCATOR_") -> {
            val success = (
                normalizedInput.contains("css") ||
                    normalizedInput.contains("xpath") ||
                    normalizedInput.contains("id(") ||
                    normalizedInput.contains("data-testid")
                ) && normalizedInput.contains("login")

            SandboxValidateResponse(
                success = success,
                hint = if (success) "Locator looks stable." else "Use stable selector like id or data-testid.",
                explanation = if (success) {
                    "Locator matches template rules for stable element targeting."
                } else {
                    "Validation checks template rules only: selector type + login element intent."
                }
            )
        }

        scenarioId.startsWith("WAIT_") -> {
            val success = normalizedInput.contains("wait") &&
                (normalizedInput.contains("visibility") || normalizedInput.contains("visible")) &&
                (normalizedInput.contains("10") || normalizedInput.contains("timeout"))

            SandboxValidateResponse(
                success = success,
                hint = if (success) "Explicit wait is configured correctly." else "Add explicit wait with visibility condition and timeout.",
                explanation = if (success) {
                    "Input satisfies wait-pattern rules (wait + visibility + timeout)."
                } else {
                    "Sandbox does not run code; it compares against wait templates and required keywords."
                }
            )
        }

        scenarioId.startsWith("API_") -> {
            val success = normalizedInput.contains("get") &&
                normalizedInput.contains("/courses") &&
                (normalizedInput.contains("200") || normalizedInput.contains("ok"))

            SandboxValidateResponse(
                success = success,
                hint = if (success) "API check pattern is valid." else "Include method GET, endpoint /courses, and status assertion 200.",
                explanation = if (success) {
                    "Input passes API template validation rules."
                } else {
                    "Validation uses predefined API request/assert templates without code execution."
                }
            )
        }

        else -> {
            val success = normalizedInput == normalizedAnswer
            SandboxValidateResponse(
                success = success,
                hint = if (success) "Exact template match." else "Try matching scenario template more closely.",
                explanation = "Fallback mode compares input to stored template answer."
            )
        }
    }
}

object UsersTable : IntIdTable("users") {
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val overallProgress = integer("overall_progress")
}

object CoursesTable : IntIdTable("courses") {
    val title = varchar("title", 255)
    val description = text("description")
}

object ModulesTable : IntIdTable("modules") {
    val title = varchar("title", 255)
    val description = text("description")
    val courseId = reference("course_id", CoursesTable.id)
}

object TasksTable : IntIdTable("tasks") {
    val moduleId = reference("module_id", ModulesTable.id)
    val question = text("question")
    val answerOptions = text("answer_options")
    val correctAnswer = varchar("correct_answer", 512)
}

object ProgressTable : IntIdTable("progress") {
    val userId = reference("user_id", UsersTable.id)
    val courseId = reference("course_id", CoursesTable.id)
    val moduleId = reference("module_id", ModulesTable.id)
    val taskId = reference("task_id", TasksTable.id)
    val completionStatus = varchar("completion_status", 50).default("NOT_STARTED")
    val userAnswer = text("user_answer").nullable()
    val isCorrect = bool("is_correct").nullable()
    val attemptsCount = integer("attempts_count").default(0)
}

object AnalyticsEventsTable : IntIdTable("analytics_events") {
    val userId = reference("user_id", UsersTable.id)
    val eventType = varchar("event_type", 50)
    val timestamp = long("timestamp")
}

object SandboxScenariosTable : IntIdTable("sandbox_scenarios") {
    val scenarioId = varchar("scenario_id", 100).uniqueIndex()
    val description = text("description")
    val correctAnswer = text("correct_answer")
}

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class LoginResponse(val token: String)

@Serializable
data class MessageResponse(val message: String)

@Serializable
data class ErrorResponse(val error: String)

@Serializable
data class CourseResponse(
    val id: Int,
    val title: String,
    val description: String
)

@Serializable
data class ModuleResponse(
    val id: Int,
    val title: String,
    val description: String,
    val courseId: Int
)

@Serializable
data class TaskResponse(
    val id: Int,
    val moduleId: Int,
    val question: String,
    val answerOptions: List<String>,
    val correctAnswer: String
)

@Serializable
data class ProgressResponse(
    val id: Int,
    val userId: Int,
    val courseId: Int,
    val moduleId: Int,
    val taskId: Int,
    val completionStatus: String,
    val userAnswer: String?,
    val isCorrect: Boolean?,
    val attemptsCount: Int
)

@Serializable
data class CourseUpsertRequest(
    val title: String,
    val description: String
)

@Serializable
data class ModuleUpsertRequest(
    val title: String,
    val description: String
)

@Serializable
data class TaskUpsertRequest(
    val question: String,
    val answerOptions: List<String>,
    val correctAnswer: String
)

@Serializable
data class ProgressUpsertRequest(
    val courseId: Int,
    val moduleId: Int,
    val taskId: Int,
    val completionStatus: String,
    val userAnswer: String? = null,
    val isCorrect: Boolean? = null,
    val attemptsCount: Int = 0
)

@Serializable
data class TaskSubmitRequest(
    val taskId: Int,
    val userId: Int,
    val userAnswer: String,
    val isCorrect: Boolean,
    val attemptsCount: Int
)

@Serializable
data class TaskSubmitResponse(
    val taskId: Int,
    val userId: Int,
    val isCorrect: Boolean,
    val attemptsCount: Int
)

@Serializable
data class AnalyticsEventCreateRequest(
    val userId: Int,
    val eventType: String,
    val timestamp: Long? = null
)

@Serializable
data class AnalyticsSummaryResponse(
    val completedModulesCount: Int,
    val firstAttemptAccuracy: Double,
    val returnsToHardTopicsCount: Int,
    val activityByDays: Map<String, Int>
)

@Serializable
data class SandboxValidateRequest(
    val scenarioId: String,
    val userInput: String
)

@Serializable
data class SandboxValidateResponse(
    val success: Boolean,
    val hint: String,
    val explanation: String
)

@Serializable
data class HealthResponse(
    val status: String,
    val service: String
)
