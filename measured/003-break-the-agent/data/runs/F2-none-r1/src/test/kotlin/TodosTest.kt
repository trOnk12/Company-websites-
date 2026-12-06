import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class TodosTest {
    private companion object { val n = java.util.concurrent.atomic.AtomicInteger() }
    private fun run(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application { todoModule("jdbc:h2:mem:todos${n.incrementAndGet()};DB_CLOSE_DELAY=-1") }
        block()
    }

    private fun ApplicationTestBuilder.client() =
        createClient { install(ContentNegotiation) { json() } }

    @Test
    fun createAndList() = run {
        val c = client()
        val r = c.post("/todos") { contentType(ContentType.Application.Json); setBody("""{"title":"a"}""") }
        assertEquals(HttpStatusCode.Created, r.status)
        assertEquals(Todo(1, "a", false), r.body<Todo>())
        c.post("/todos") { contentType(ContentType.Application.Json); setBody("""{"title":"b"}""") }
        val list = c.get("/todos")
        assertEquals(HttpStatusCode.OK, list.status)
        assertEquals(listOf(Todo(1, "a", false), Todo(2, "b", false)), list.body<List<Todo>>())
    }

    @Test
    fun blankOrMissingTitle() = run {
        val c = client()
        for (b in listOf("""{}""", """{"title":"  "}""", """{"title":""}""", "garbage")) {
            val r = c.post("/todos") { contentType(ContentType.Application.Json); setBody(b) }
            assertEquals(HttpStatusCode.BadRequest, r.status, b)
        }
    }

    @Test
    fun patchTodo() = run {
        val c = client()
        c.post("/todos") { contentType(ContentType.Application.Json); setBody("""{"title":"a"}""") }
        val r = c.patch("/todos/1") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(Todo(1, "a", true), r.body<Todo>())
        val r2 = c.patch("/todos/1") { contentType(ContentType.Application.Json); setBody("""{"done":false}""") }
        assertEquals(Todo(1, "a", false), r2.body<Todo>())
        assertEquals(HttpStatusCode.NotFound,
            c.patch("/todos/99") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }.status)
        assertEquals(HttpStatusCode.BadRequest,
            c.patch("/todos/x") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }.status)
    }

    @Test
    fun deleteTodo() = run {
        val c = client()
        c.post("/todos") { contentType(ContentType.Application.Json); setBody("""{"title":"a"}""") }
        assertEquals(HttpStatusCode.NoContent, c.delete("/todos/1").status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/todos/1").status)
        assertEquals(HttpStatusCode.BadRequest, c.delete("/todos/abc").status)
        assertEquals(emptyList(), c.get("/todos").body<List<Todo>>())
    }
}
